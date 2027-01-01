package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
    private final Map<Mob, Fear> frightened = new WeakHashMap<>();
    private static final class Fear {
        final long until;
        final Vec3 origin;

        Fear(ServerPlayer player) {
            until = player.level().getGameTime() + 100;
            origin = player.position();
        }
    }
    private static final AttributeModifier NIGHT = new AttributeModifier(
            UUID.fromString("77c72797-ddb1-44a9-9772-add54fc7b901"), "Child of night", .15, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final AttributeModifier SPEED = new AttributeModifier(
            UUID.fromString("8ac1502e-4dbc-4b59-92b4-c30ab82dbcb7"), "Shadow step", .50, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private final Map<ServerPlayer, MobEffectInstance> vision = new WeakHashMap<>();

    private static boolean active(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !(player instanceof FakePlayer);
    }

    private static boolean holiday() {
        return SoulLanternRules.halloween(LocalDate.now());
    }

    static boolean hidden(ServerPlayer player) {
        return player.getPersistentData().getLong(SHADOW) > player.level().getGameTime();
    }

    private static boolean hostile(Player player, LivingEntity mob) {
        return (mob instanceof Enemy || mob instanceof vazkii.botania.common.entity.GaiaGuardianEntity)
                && !(mob instanceof Player) && !player.isAlliedTo(mob)
                && !(mob instanceof TamableAnimal && ((TamableAnimal) mob).isTame());
    }

    static boolean enemy(Player player, LivingEntity mob) {
        return mob.isAlive() && hostile(player, mob);
    }

    static boolean attacking(LivingEntity mob, Player player) {
        return mob instanceof Mob && ((Mob) mob).getTarget() == player;
    }

    private static void speed(ServerPlayer player, AttributeModifier mod, boolean wanted) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(mod) == wanted) return;
        if (wanted) speed.addTransientModifier(mod);
        else speed.removeModifier(mod);
    }

    private static void status(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.manaessencebridge.lantern." + key, args), true);
    }

    // Player cooldowns survive respawn and cannot be reset by swapping lanterns.
    private static CompoundTag timers(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void death(LivingDeathEvent event) {
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer)) return;
        ServerPlayer player = (ServerPlayer) killer;
        LivingEntity mob = event.getEntity();
        if (!active(player) || !hostile(player, mob)) return;
        ItemStack stack = SoulLanternItem.equipped(player);
        if (stack.isEmpty()) return;
        boolean boss = !mob.canChangeDimensions() || mob.getType() == EntityType.WITHER
                || mob.getType() == EntityType.ENDER_DRAGON;
        boolean elite = mob.getType() == EntityType.RAVAGER || mob.getType() == EntityType.ELDER_GUARDIAN
                || mob.getMaxHealth() >= 80;
        int old = SoulLanternItem.souls(stack);
        int souls = SoulLanternRules.harvest(old, boss, elite, holiday());
        if (souls != old) {
            SoulLanternItem.store(stack, souls);
            status(player, "souls", souls - old, souls);
            player.serverLevel().sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY()+.55,
                    mob.getZ(), 5, .27, .23, .27, .04);
        }
        if (player.getRandom().nextInt(100) < (souls == SoulLanternRules.CAPACITY ? 30 : 15)) player.heal(2);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void guard(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer) || event.getAmount() <= 0) return;
        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (!active(player)) return;
        ItemStack stack = SoulLanternItem.equipped(player);
        if (stack.isEmpty() || SoulLanternItem.souls(stack) < 5) return;
        long now = player.level().getGameTime();
        CompoundTag data = timers(player);
        if (data.getLong(GUARD) > now || player.getRandom().nextInt(100) >= 20) return;
        boolean halloween = holiday();
        if (!ManaItemHandler.instance().requestManaExact(stack, player, SoulLanternRules.price(false, halloween), true)) return;
        SoulLanternItem.store(stack, SoulLanternItem.souls(stack) - 5);
        data.putLong(GUARD, now + SoulLanternRules.GUARD_COOLDOWN);
        Entity source = event.getSource().getEntity();
        LanternSpirit.summon(player, source instanceof LivingEntity ? (LivingEntity) source : null, halloween ? 5 : 3);
        player.level().playSound(null, player.blockPosition(), SoundEvents.VEX_CHARGE, SoundSource.PLAYERS, .45F, 1.45F);
        status(player, "guard", SoulLanternItem.souls(stack));
    }

    void activate(ServerPlayer player, boolean storm) {
        if (!active(player)) return;
        long now = player.level().getGameTime();
        CompoundTag state = player.getPersistentData();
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
        CompoundTag data = timers(player);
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
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, SoulLanternRules.STEP_TICKS, 0, false, false));
        player.fallDistance = 0;
        speed(player, SPEED, true);
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48),
                m -> attacking(m, player) || m.getLastHurtByMob() == player)) forget(mob);
        ServerLevel world = player.serverLevel();
        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY()+1, player.getZ(),
                26, .45, .64, .45, .06);
        world.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .48F, .71F);
        status(player, "step", souls - 10);
    }

    private void release(ServerPlayer player, ItemStack stack) {
        ServerLevel world = player.serverLevel();
        List<LivingEntity> enemies = world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16),
                e -> enemy(player, e) && player.distanceToSqr(e) <= 256);
        SoulLanternItem.store(stack, 0);
        Fear fear = new Fear(player);
        for (LivingEntity mob : enemies) {
            mob.hurt(player.damageSources().indirectMagic(player, player), 16);
            if (mob.isAlive() && mob instanceof Mob) {
                frightened.put((Mob) mob, fear);
                forget((Mob) mob);
            }
        }
        player.heal(10);
        world.playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1, .52F);
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI / 24;
            double r = 2 + (i % 4) * 3.9;
            world.sendParticles(ParticleTypes.SOUL, player.getX() + r * Math.cos(angle),
                    player.getY() + .72, player.getZ() + r * Math.sin(angle), 3, .42, .48, .42, .08);
        }
        status(player, "storm", enemies.size());
    }

    private static void forget(Mob mob) {
        if (mob.getTarget() != null) mob.setTarget(null);
        if (mob.getLastHurtByMob() != null) mob.setLastHurtByMob(null);
        mob.getNavigation().stop();
    }

    @SubscribeEvent
    public void target(LivingChangeTargetEvent event) {
        if (event.getNewTarget() == null || !(event.getEntity() instanceof Mob)
                || event.getEntity().level().isClientSide) return;
        Mob mob = (Mob) event.getEntity();
        if ((event.getNewTarget() instanceof ServerPlayer && hidden((ServerPlayer) event.getNewTarget()))
                || afraid(mob)) {
            event.setNewTarget(null);
            mob.getNavigation().stop();
        }
    }

    private boolean afraid(Mob mob) {
        Fear fear = frightened.get(mob);
        if (fear == null) return false;
        if (fear.until > mob.level().getGameTime()) return true;
        frightened.remove(mob);
        return false;
    }

    @SubscribeEvent
    public void panic(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || frightened.isEmpty() || !(entity instanceof Mob)) return;
        Mob mob = (Mob) entity;
        if (mob.tickCount % 10 != 0 || !afraid(mob)) return;
        forget(mob);
        Vec3 start = frightened.get(mob).origin;
        Vec3 away = new Vec3(entity.getX()-start.x, 0, entity.getZ()-start.z).normalize();
        mob.getNavigation().moveTo(mob.getX()+away.x*6, mob.getY(), mob.getZ()+away.z*6, 1.35);
        ((ServerLevel) mob.level()).sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY()+mob.getBbHeight(),
                mob.getZ(), 2, .25, .14, .25, .02);
    }

    @SubscribeEvent
    public void attack(LivingAttackEvent event) {
        Entity source = event.getSource().getEntity();
        if (event.getEntity().level().isClientSide) return;
        if (source instanceof Mob && afraid((Mob) source)) {
            event.setCanceled(true);
        } else if (event.getEntity() instanceof ServerPlayer && hidden((ServerPlayer) event.getEntity())
                && (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FALL) || source instanceof Mob)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        Entity source = event.getSource().getEntity();
        if (!(source instanceof ServerPlayer) || !event.getEntity().isInvertedHealAndHarm()) return;
        ServerPlayer player = (ServerPlayer) source;
        if (night(player) && !(event.getSource().is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC))) event.setAmount(event.getAmount() * 1.25F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void wither(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() == MobEffects.WITHER && event.getEntity() instanceof ServerPlayer
                && night((ServerPlayer) event.getEntity())) event.setResult(Event.Result.DENY);
    }

    private static boolean night(ServerPlayer player) {
        return active(player) && SoulLanternRules.night(player.level().getDayTime()) && !SoulLanternItem.equipped(player).isEmpty();
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer)
                || event.player instanceof FakePlayer) return;
        ServerPlayer player = (ServerPlayer) event.player;
        if (player.getPersistentData().contains(SHADOW)) {
            if (hidden(player) && active(player)) player.fallDistance = 0;
            else {
                player.getPersistentData().remove(SHADOW);
                speed(player, SPEED, false);
            }
        }
        if (player.tickCount % 10 != 0) return;
        boolean wearing = active(player) && !SoulLanternItem.equipped(player).isEmpty();
        boolean dark = wearing && SoulLanternRules.night(player.level().getDayTime());
        speed(player, NIGHT, dark);
        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        MobEffectInstance ours = vision.get(player);
        if (dark) {
            if (player.hasEffect(MobEffects.WITHER)) player.removeEffect(MobEffects.WITHER);
            if (current == null || current == ours && current.getDuration() < 230) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false, false));
                vision.put(player, player.getEffect(MobEffects.NIGHT_VISION));
            }
        } else if (ours != null) {
            if (current == ours && current.getDuration() <= 260 && !current.isVisible())
                player.removeEffect(MobEffects.NIGHT_VISION);
            vision.remove(player);
        }
        if (wearing && !player.isInvisible() && player.tickCount % 30 == 0 && holiday()) {
            player.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY()+1,
                    player.getZ(), 5, .56, .46, .56, .018);
        }
    }
}
