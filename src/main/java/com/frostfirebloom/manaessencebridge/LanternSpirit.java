package com.frostfirebloom.manaessencebridge;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Comparator;

/** Short-lived server-controlled followers. Never written to a chunk or left behind after logout. */
public final class LanternSpirit extends Entity {
    static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, ManaEssenceBridge.MODID);
    public static final RegistryObject<EntityType<LanternSpirit>> TYPE = TYPES.register("lantern_spirit",
            () -> EntityType.Builder.<LanternSpirit>create(LanternSpirit::new, EntityClassification.MISC)
                    .size(.38F, .42F).trackingRange(5).updateInterval(2).immuneToFire()
                    .disableSerialization().disableSummoning().build(ManaEssenceBridge.MODID + ":lantern_spirit"));

    private ServerPlayerEntity owner;
    private LivingEntity target;
    private Vector3d altar;
    private double phase;
    private int slot;
    private Vector3d next;
    private int steps;

    private LanternSpirit(EntityType<? extends LanternSpirit> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }

    static void celebrate(ServerWorld world, BlockPos pos, int i) {
        LanternSpirit spirit = new LanternSpirit(TYPE.get(), world);
        spirit.altar = new Vector3d(pos.getX()+.5, pos.getY()+.65, pos.getZ()+.5);
        spirit.phase = i * Math.PI / 3;
        spirit.moveTo(spirit.spiral());
        world.addEntity(spirit);
    }

    static void summon(ServerPlayerEntity player, LivingEntity attacker, int count) {
        for (int i = 0; i < count; i++) {
            LanternSpirit spirit = new LanternSpirit(TYPE.get(), player.world);
            spirit.owner = player;
            spirit.target = attacker;
            spirit.phase = i * Math.PI * 2 / count;
            spirit.slot = i;
            spirit.moveTo(spirit.orbit());
            player.world.addEntity(spirit);
        }
    }

    private Vector3d spiral() {
        double angle = phase + ticksExisted * .17;
        double radius = 1.48 * (1 - ticksExisted / 60.0);
        return altar.add(radius * Math.cos(angle), ticksExisted * .036, radius * Math.sin(angle));
    }

    private Vector3d orbit() {
        double angle = phase + ticksExisted * .09;
        return owner.getPositionVec().add(1.18 * Math.cos(angle), 1.21 + .26 * Math.sin(angle * 2), 1.18 * Math.sin(angle));
    }

    private void moveTo(Vector3d pos) {
        setPosition(pos.x, pos.y, pos.z);
    }

    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int count, boolean teleport) {
        next = new Vector3d(x,y,z);
        steps = Math.max(1, count);
    }

    @Override
    public void tick() {
        super.tick();
        if (world.isRemote) {
            if (steps > 0) moveTo(getPositionVec().add(next.subtract(getPositionVec()).scale(1.0 / steps--)));
            if (ticksExisted % 4 == 0) world.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    getPosX(), getPosY(), getPosZ(), 0, .012, 0);
            return;
        }
        if (altar != null) {
            if (ticksExisted >= 55) remove();
            else moveTo(spiral());
            return;
        }
        if (ticksExisted >= SoulLanternRules.GUARD_TICKS || owner == null || !owner.isAlive()
                || owner.world != world || owner.isSpectator() || !owner.isAddedToWorld()
                || SoulLanternItem.equipped(owner).isEmpty()) {
            remove();
            return;
        }
        if (ticksExisted % 8 == slot) {
            LivingEntity recent = owner.getLastAttackedEntity();
            if (owner.ticksExisted - owner.getLastAttackedEntityTime() < 60 && valid(recent)) target = recent;
            else if (!valid(target)) {
                target = world.getEntitiesWithinAABB(LivingEntity.class, owner.getBoundingBox().grow(10),
                        e -> valid(e) && SoulLanternEvents.attacking(e, owner))
                        .stream().min(Comparator.comparingDouble(e -> getDistanceSq(e))).orElse(null);
            }
        }
        boolean hunting = valid(target) && !SoulLanternEvents.hidden(owner);
        Vector3d destination = hunting ? target.getPositionVec().add(.7 * Math.cos(phase),
                target.getHeight() * .55, .7 * Math.sin(phase)) : orbit();
        Vector3d delta = destination.subtract(getPositionVec());
        moveTo(delta.length() > 18 ? orbit() : getPositionVec().add(delta.scale(Math.min(.38, .52 / Math.max(.01, delta.length())))));
        if (hunting && (ticksExisted + slot * 11) % 32 == 0 && delta.length() < 1.6) {
            target.attackEntityFrom(net.minecraft.util.DamageSource.causeIndirectMagicDamage(this, owner), 4);
        }
    }

    private boolean valid(LivingEntity entity) {
        return entity != null && entity.world == world && SoulLanternEvents.enemy(owner, entity)
                && owner.getDistanceSq(entity) <= 144;
    }

    @Override protected void registerData() {}
    @Override protected void readAdditional(CompoundNBT tag) {}
    @Override protected void writeAdditional(CompoundNBT tag) {}
    @Override public IPacket<?> createSpawnPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
