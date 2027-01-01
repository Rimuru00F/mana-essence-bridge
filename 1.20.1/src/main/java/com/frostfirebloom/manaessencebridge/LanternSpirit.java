package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Comparator;

/** Short-lived server-controlled followers. Never written to a chunk or left behind after logout. */
public final class LanternSpirit extends Entity {
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ManaEssenceBridge.MODID);
    public static final RegistryObject<EntityType<LanternSpirit>> TYPE = TYPES.register("lantern_spirit",
            () -> EntityType.Builder.<LanternSpirit>of(LanternSpirit::new, MobCategory.MISC)
                    .sized(.38F, .42F).clientTrackingRange(5).updateInterval(2).fireImmune()
                    .noSave().noSummon().build(ManaEssenceBridge.MODID + ":lantern_spirit"));

    private ServerPlayer owner;
    private LivingEntity target;
    private Vec3 altar;
    private double phase;
    private int slot;
    private Vec3 next;
    private int steps;

    private LanternSpirit(EntityType<? extends LanternSpirit> type, Level world) {
        super(type, world);
        noPhysics = true;
        setNoGravity(true);
    }

    static void celebrate(ServerLevel world, BlockPos pos, int i) {
        LanternSpirit spirit = new LanternSpirit(TYPE.get(), world);
        spirit.altar = new Vec3(pos.getX()+.5, pos.getY()+.65, pos.getZ()+.5);
        spirit.phase = i * Math.PI / 3;
        spirit.moveSpirit(spirit.spiral());
        world.addFreshEntity(spirit);
    }

    static void summon(ServerPlayer player, LivingEntity attacker, int count) {
        for (int i = 0; i < count; i++) {
            LanternSpirit spirit = new LanternSpirit(TYPE.get(), player.level());
            spirit.owner = player;
            spirit.target = attacker;
            spirit.phase = i * Math.PI * 2 / count;
            spirit.slot = i;
            spirit.moveSpirit(spirit.orbit());
            player.level().addFreshEntity(spirit);
        }
    }

    private Vec3 spiral() {
        double angle = phase + tickCount * .17;
        double radius = 1.48 * (1 - tickCount / 60.0);
        return altar.add(radius * Math.cos(angle), tickCount * .036, radius * Math.sin(angle));
    }

    private Vec3 orbit() {
        double angle = phase + tickCount * .09;
        return owner.position().add(1.18 * Math.cos(angle), 1.21 + .26 * Math.sin(angle * 2), 1.18 * Math.sin(angle));
    }

    private void moveSpirit(Vec3 pos) {
        setPos(pos.x, pos.y, pos.z);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int count, boolean teleport) {
        next = new Vec3(x,y,z);
        steps = Math.max(1, count);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (steps > 0) moveSpirit(position().add(next.subtract(position()).scale(1.0 / steps--)));
            if (tickCount % 4 == 0) level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    getX(), getY(), getZ(), 0, .012, 0);
            return;
        }
        if (altar != null) {
            if (tickCount >= 55) discard();
            else moveSpirit(spiral());
            return;
        }
        if (tickCount >= SoulLanternRules.GUARD_TICKS || owner == null || !owner.isAlive()
                || owner.level() != level() || owner.isSpectator() || !owner.isAddedToWorld()
                || SoulLanternItem.equipped(owner).isEmpty()) {
            discard();
            return;
        }
        if (tickCount % 8 == slot) {
            LivingEntity recent = owner.getLastHurtMob();
            if (owner.tickCount - owner.getLastHurtMobTimestamp() < 60 && valid(recent)) target = recent;
            else if (!valid(target)) {
                target = level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(10),
                        e -> valid(e) && SoulLanternEvents.attacking(e, owner))
                        .stream().min(Comparator.comparingDouble(e -> distanceToSqr(e))).orElse(null);
            }
        }
        boolean hunting = valid(target) && !SoulLanternEvents.hidden(owner);
        Vec3 destination = hunting ? target.position().add(.7 * Math.cos(phase),
                target.getBbHeight() * .55, .7 * Math.sin(phase)) : orbit();
        Vec3 delta = destination.subtract(position());
        moveSpirit(delta.length() > 18 ? orbit() : position().add(delta.scale(Math.min(.38, .52 / Math.max(.01, delta.length())))));
        if (hunting && (tickCount + slot * 11) % 32 == 0 && delta.length() < 1.6) {
            target.hurt(damageSources().indirectMagic(this, owner), 4);
        }
    }

    private boolean valid(LivingEntity entity) {
        return entity != null && entity.level() == level() && SoulLanternEvents.enemy(owner, entity)
                && owner.distanceToSqr(entity) <= 144;
    }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
