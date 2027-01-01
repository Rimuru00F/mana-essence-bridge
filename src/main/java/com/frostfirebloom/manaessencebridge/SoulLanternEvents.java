package com.frostfirebloom.manaessencebridge;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.attributes.ModifiableAttributeInstance;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import vazkii.botania.api.mana.ManaItemHandler;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class SoulLanternEvents {
    static final SoulLanternEvents INSTANCE = new SoulLanternEvents();
    private static final String PREFIX = ManaEssenceBridge.MODID + ":lantern_";
    private static final String STEP = PREFIX + "ready";
    private static final String GUARD = PREFIX + "guard";
    private static final String SHADOW = PREFIX + "shadow";
    private static final String PRESS = PREFIX + "press";
    private final Map<MobEntity, Fear> frightened = new WeakHashMap<>();
    private static final class Fear {
        final long until;
        final Vector3d origin;

        Fear(ServerPlayerEntity player) {
            until = player.world.getGameTime() + 100;
            origin = player.getPositionVec();
        }
    }
    private static final AttributeModifier NIGHT = new AttributeModifier(
            UUID.fromString("77c72797-ddb1-44a9-9772-add54fc7b901"), "Child of night", .15, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final AttributeModifier SPEED = new AttributeModifier(
            UUID.fromString("8ac1502e-4dbc-4b59-92b4-c30ab82dbcb7"), "Shadow step", .50, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private final Map<ServerPlayerEntity, EffectInstance> vision = new WeakHashMap<>();

    private static boolean active(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator() && !(player instanceof FakePlayer);
    }

    private static boolean holiday() {
        return SoulLanternRules.halloween(LocalDate.now());
    }

    static boolean hidden(ServerPlayerEntity player) {
        return player.getPersistentData().getLong(SHADOW) > player.world.getGameTime();
    }

    private static boolean hostile(PlayerEntity player, LivingEntity mob) {
        return (mob instanceof IMob || mob instanceof vazkii.botania.common.entity.EntityDoppleganger)
                && !(mob instanceof PlayerEntity) && !player.isOnSameTeam(mob)
                && !(mob instanceof TameableEntity && ((TameableEntity) mob).isTamed());
    }

    static boolean enemy(PlayerEntity player, LivingEntity mob) {
        return mob.isAlive() && hostile(player, mob);
    }

    static boolean attacking(LivingEntity mob, PlayerEntity player) {
        return mob instanceof MobEntity && ((MobEntity) mob).getAttackTarget() == player;
    }

    private static void speed(ServerPlayerEntity player, AttributeModifier mod, boolean wanted) {
        ModifiableAttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(mod) == wanted) return;
        if (wanted) speed.applyNonPersistentModifier(mod);
        else speed.removeModifier(mod);
    }

    private static void status(ServerPlayerEntity player, String key, Object... args) {
        player.sendStatusMessage(new TranslationTextComponent("message.manaessencebridge.lantern." + key, args), true);
    }

    // Player cooldowns survive respawn and cannot be reset by swapping lanterns.
    private static CompoundNBT timers(ServerPlayerEntity player) {
        CompoundNBT root = player.getPersistentData();
        if (!root.contains(PlayerEntity.PERSISTED_NBT_TAG)) root.put(PlayerEntity.PERSISTED_NBT_TAG, new CompoundNBT());
        return root.getCompound(PlayerEntity.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void death(LivingDeathEvent event) {
        Entity killer = event.getSource().getTrueSource();
        if (!(killer instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) killer;
        LivingEntity mob = event.getEntityLiving();
        if (!active(player) || !hostile(player, mob)) return;
        ItemStack stack = SoulLanternItem.equipped(player);
        if (stack.isEmpty()) return;
        boolean boss = !mob.canChangeDimension() || mob.getType() == EntityType.WITHER
                || mob.getType() == EntityType.ENDER_DRAGON;
        boolean elite = mob.getType() == EntityType.RAVAGER || mob.getType() == EntityType.ELDER_GUARDIAN
                || mob.getMaxHealth() >= 80;
        int old = SoulLanternItem.souls(stack);
        int souls = SoulLanternRules.harvest(old, boss, elite, holiday());
        if (souls != old) {
            SoulLanternItem.store(stack, souls);
            status(player, "souls", souls - old, souls);
            player.getServerWorld().spawnParticle(ParticleTypes.SOUL, mob.getPosX(), mob.getPosY()+.55,
                    mob.getPosZ(), 5, .27, .23, .27, .04);
        }
        if (player.getRNG().nextInt(100) < (souls == SoulLanternRules.CAPACITY ? 30 : 15)) player.heal(2);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void guard(LivingDamageEvent event) {
        if (!(event.getEntityLiving() instanceof ServerPlayerEntity) || event.getAmount() <= 0) return;
        ServerPlayerEntity player = (ServerPlayerEntity) event.getEntityLiving();
        if (!active(player)) return;
        ItemStack stack = SoulLanternItem.equipped(player);
        if (stack.isEmpty() || SoulLanternItem.souls(stack) < 5) return;
        long now = player.world.getGameTime();
        CompoundNBT data = timers(player);
        if (data.getLong(GUARD) > now || player.getRNG().nextInt(100) >= 20) return;
        boolean halloween = holiday();
        if (!ManaItemHandler.instance().requestManaExact(stack, player, SoulLanternRules.price(false, halloween), true)) return;
        SoulLanternItem.store(stack, SoulLanternItem.souls(stack) - 5);
        data.putLong(GUARD, now + SoulLanternRules.GUARD_COOLDOWN);
        Entity source = event.getSource().getTrueSource();
        LanternSpirit.summon(player, source instanceof LivingEntity ? (LivingEntity) source : null, halloween ? 5 : 3);
        player.world.playSound(null, player.getPosition(), SoundEvents.ENTITY_VEX_CHARGE, SoundCategory.PLAYERS, .45F, 1.45F);
        status(player, "guard", SoulLanternItem.souls(stack));
    }

    void activate(ServerPlayerEntity player, boolean storm) {
        if (!active(player)) return;
        long now = player.world.getGameTime();
        CompoundNBT state = player.getPersistentData();
        if (state.getLong(PRESS) > now) return;
        state.putLong(PRESS, now + 4);
        ItemStack stack = SoulLanternItem.equipped(player);
        if (stack.isEmpty()) return;
        int souls = SoulLanternItem.souls(stack);
        if (storm) {
            if (souls < SoulLanternRules.CAPACITY) { status(player, "need", 100, souls); return; }
            release(player, stack);
            return;
        }
        CompoundNBT data = timers(player);
        long remaining = data.getLong(STEP) - now;
        if (remaining > 0) { status(player, "wait", (remaining + 19) / 20); return; }
        if (souls < 10) { status(player, "need", 10, souls); return; }
        int price = SoulLanternRules.price(true, holiday());
        if (!ManaItemHandler.instance().requestManaExact(stack, player, price, true)) {
            status(player, "cost", price);
            return;
        }
        SoulLanternItem.store(stack, souls - 10);
        data.putLong(STEP, now + SoulLanternRules.STEP_COOLDOWN);
        state.putLong(SHADOW, now + SoulLanternRules.STEP_TICKS);
        player.addPotionEffect(new EffectInstance(Effects.INVISIBILITY, SoulLanternRules.STEP_TICKS, 0, false, false));
        player.fallDistance = 0;
        speed(player, SPEED, true);
        for (MobEntity mob : player.world.getEntitiesWithinAABB(MobEntity.class, player.getBoundingBox().grow(48),
                m -> attacking(m, player) || m.getRevengeTarget() == player)) forget(mob);
        ServerWorld world = player.getServerWorld();
        world.spawnParticle(ParticleTypes.SOUL_FIRE_FLAME, player.getPosX(), player.getPosY()+1, player.getPosZ(),
                26, .45, .64, .45, .06);
        world.playSound(null, player.getPosition(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, .48F, .71F);
        status(player, "step", souls - 10);
    }

    private void release(ServerPlayerEntity player, ItemStack stack) {
        ServerWorld world = player.getServerWorld();
        List<LivingEntity> enemies = world.getEntitiesWithinAABB(LivingEntity.class, player.getBoundingBox().grow(16),
                e -> enemy(player, e) && player.getDistanceSq(e) <= 256);
        SoulLanternItem.store(stack, 0);
        Fear fear = new Fear(player);
        for (LivingEntity mob : enemies) {
            mob.attackEntityFrom(DamageSource.causeIndirectMagicDamage(player, player), 16);
            if (mob.isAlive() && mob instanceof MobEntity) {
                frightened.put((MobEntity) mob, fear);
                forget((MobEntity) mob);
            }
        }
        player.heal(10);
        world.playSound(null, player.getPosition(), SoundEvents.PARTICLE_SOUL_ESCAPE, SoundCategory.PLAYERS, 1, .52F);
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI / 24;
            double r = 2 + (i % 4) * 3.9;
            world.spawnParticle(ParticleTypes.SOUL, player.getPosX() + r * Math.cos(angle),
                    player.getPosY() + .72, player.getPosZ() + r * Math.sin(angle), 3, .42, .48, .42, .08);
        }
        status(player, "storm", enemies.size());
    }

    private static void forget(MobEntity mob) {
        if (mob.getAttackTarget() != null) mob.setAttackTarget(null);
        if (mob.getRevengeTarget() != null) mob.setRevengeTarget(null);
        mob.getNavigator().clearPath();
    }

    @SubscribeEvent
    public void target(LivingSetAttackTargetEvent event) {
        if (event.getTarget() == null || !(event.getEntityLiving() instanceof MobEntity)
                || event.getEntityLiving().world.isRemote) return;
        MobEntity mob = (MobEntity) event.getEntityLiving();
        if ((event.getTarget() instanceof ServerPlayerEntity && hidden((ServerPlayerEntity) event.getTarget()))
                || afraid(mob)) forget(mob);
    }

    private boolean afraid(MobEntity mob) {
        Fear fear = frightened.get(mob);
        if (fear == null) return false;
        if (fear.until > mob.world.getGameTime()) return true;
        frightened.remove(mob);
        return false;
    }

    @SubscribeEvent
    public void panic(LivingEvent.LivingUpdateEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.world.isRemote || frightened.isEmpty() || !(entity instanceof MobEntity)) return;
        MobEntity mob = (MobEntity) entity;
        if (mob.ticksExisted % 10 != 0 || !afraid(mob)) return;
        forget(mob);
        Vector3d start = frightened.get(mob).origin;
        Vector3d away = new Vector3d(entity.getPosX()-start.x, 0, entity.getPosZ()-start.z).normalize();
        mob.getNavigator().tryMoveToXYZ(mob.getPosX()+away.x*6, mob.getPosY(), mob.getPosZ()+away.z*6, 1.35);
        ((ServerWorld) mob.world).spawnParticle(ParticleTypes.SOUL, mob.getPosX(), mob.getPosY()+mob.getHeight(),
                mob.getPosZ(), 2, .25, .14, .25, .02);
    }

    @SubscribeEvent
    public void attack(LivingAttackEvent event) {
        Entity source = event.getSource().getTrueSource();
        if (event.getEntityLiving().world.isRemote) return;
        if (source instanceof MobEntity && afraid((MobEntity) source)) {
            event.setCanceled(true);
        } else if (event.getEntityLiving() instanceof ServerPlayerEntity && hidden((ServerPlayerEntity) event.getEntityLiving())
                && (event.getSource() == DamageSource.FALL || source instanceof MobEntity)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        Entity source = event.getSource().getTrueSource();
        if (!(source instanceof ServerPlayerEntity) || !event.getEntityLiving().isEntityUndead()) return;
        ServerPlayerEntity player = (ServerPlayerEntity) source;
        if (night(player) && !event.getSource().isMagicDamage()) event.setAmount(event.getAmount() * 1.25F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void wither(PotionEvent.PotionApplicableEvent event) {
        if (event.getPotionEffect().getPotion() == Effects.WITHER && event.getEntityLiving() instanceof ServerPlayerEntity
                && night((ServerPlayerEntity) event.getEntityLiving())) event.setResult(Event.Result.DENY);
    }

    private static boolean night(ServerPlayerEntity player) {
        return active(player) && SoulLanternRules.night(player.world.getDayTime()) && !SoulLanternItem.equipped(player).isEmpty();
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayerEntity)
                || event.player instanceof FakePlayer) return;
        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        if (player.getPersistentData().contains(SHADOW)) {
            if (hidden(player) && active(player)) player.fallDistance = 0;
            else {
                player.getPersistentData().remove(SHADOW);
                speed(player, SPEED, false);
            }
        }
        if (player.ticksExisted % 10 != 0) return;
        boolean wearing = active(player) && !SoulLanternItem.equipped(player).isEmpty();
        boolean dark = wearing && SoulLanternRules.night(player.world.getDayTime());
        speed(player, NIGHT, dark);
        EffectInstance current = player.getActivePotionEffect(Effects.NIGHT_VISION);
        EffectInstance ours = vision.get(player);
        if (dark) {
            if (player.isPotionActive(Effects.WITHER)) player.removePotionEffect(Effects.WITHER);
            if (current == null || current == ours && current.getDuration() < 230) {
                player.addPotionEffect(new EffectInstance(Effects.NIGHT_VISION, 260, 0, false, false, false));
                vision.put(player, player.getActivePotionEffect(Effects.NIGHT_VISION));
            }
        } else if (ours != null) {
            if (current == ours && current.getDuration() <= 260 && !current.doesShowParticles())
                player.removePotionEffect(Effects.NIGHT_VISION);
            vision.remove(player);
        }
        if (wearing && !player.isInvisible() && player.ticksExisted % 30 == 0 && holiday()) {
            player.getServerWorld().spawnParticle(ParticleTypes.SOUL_FIRE_FLAME, player.getPosX(), player.getPosY()+1,
                    player.getPosZ(), 5, .56, .46, .56, .018);
        }
    }
}
