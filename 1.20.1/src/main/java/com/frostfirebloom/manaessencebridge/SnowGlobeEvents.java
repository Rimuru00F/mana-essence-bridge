package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.CuriosApi;
import vazkii.botania.api.mana.ManaItemHandler;

import java.time.LocalDate;
import java.util.Map;
import java.util.WeakHashMap;

public final class SnowGlobeEvents {
    private static final ResourceLocation DIAMOND = new ResourceLocation("botania", "mana_diamond");
    private static final ResourceLocation LIVINGROCK = new ResourceLocation("botania", "livingrock");
    private static final String SEASON = ManaEssenceBridge.MODID + ":globe_season";
    private static final String READY = ManaEssenceBridge.MODID + ":globe_ready";
    private static final String PROTECTED = ManaEssenceBridge.MODID + ":globe_protected";
    // Never persist a frozen mob's AI state, including when a chunk unloads.
    private final Map<LivingEntity, Long> frozenUntil = new WeakHashMap<>();

    public static ItemStack equipped(Player player) {
        return CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(inv -> inv.findFirstCurio(ModItems.ALFHEIM_SNOW_GLOBE.get()))
                .map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onRitual(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()
                || player instanceof FakePlayer || event.getUseItem() == Event.Result.DENY
                || event.getUseBlock() == Event.Result.DENY
                || !DIAMOND.equals(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem()))) {
            return;
        }

        Level world = event.getLevel();
        BlockPos pos = event.getPos();
        if (world.getBlockState(pos).getBlock() != Blocks.SNOW_BLOCK
                || !LIVINGROCK.equals(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(world.getBlockState(pos.below()).getBlock()))) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(player instanceof ServerPlayer)) {
            return;
        }

        int season = SnowGlobeRules.season(LocalDate.now());
        if (season == 0) {
            player.displayClientMessage(Component.translatable("message.manaessencebridge.globe_dates"), true);
            return;
        }
        CompoundTag data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (data.getInt(SEASON) == season) {
            player.displayClientMessage(Component.translatable("message.manaessencebridge.globe_claimed"), true);
            return;
        }

        data.putInt(SEASON, season);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        if (!player.getAbilities().instabuild) {
            event.getItemStack().shrink(1);
        }
        ItemStack gift = new ItemStack(ModItems.ALFHEIM_SNOW_GLOBE.get());
        if (!player.getInventory().add(gift)) {
            player.drop(gift, false);
        }
        celebrate((ServerLevel) world, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5);
    }

    @SubscribeEvent
    public void onAttack(LivingAttackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        Entity attacker = event.getSource().getDirectEntity();
        if ((target instanceof ServerPlayer
                && target.getPersistentData().getLong(PROTECTED) > target.level().getGameTime())
                || (attacker instanceof LivingEntity && isFrozen((LivingEntity) attacker))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onSlowness(MobEffectEvent.Applicable event) {
        LivingEntity target = event.getEntity();
        if (target instanceof ServerPlayer && event.getEffectInstance().getEffect() == MobEffects.MOVEMENT_SLOWDOWN
                && !target.isSpectator() && !equipped((Player) target).isEmpty()) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer) || event.getAmount() <= 0) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity) || !(attacker instanceof Enemy) || !attacker.isAlive()
                || !attacker.canChangeDimensions() || attacker.level() != player.level()
                || player.isSpectator() || equipped(player).isEmpty()) {
            return;
        }
        LivingEntity mob = (LivingEntity) attacker;
        boolean freeze = player.getRandom().nextInt(100) < SnowGlobeRules.FREEZE_PERCENT;
        // Potion timers pause during the two frozen seconds. Keep total hindrance at three seconds.
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, freeze ? 20 : 60, 2));
        if (freeze) {
            frozenUntil.put(mob, mob.level().getGameTime() + 40);
            mob.setDeltaMovement(0, 0, 0);
        }
        player.serverLevel().sendParticles(ParticleTypes.ITEM_SNOWBALL, mob.getX(),
                mob.getY() + mob.getBbHeight() / 2, mob.getZ(), freeze ? 24 : 8, 0.35, 0.5, 0.35, 0.04);
    }

    private boolean isFrozen(LivingEntity mob) {
        Long until = frozenUntil.get(mob);
        return until != null && until > mob.level().getGameTime() && mob.isAlive();
    }

    @SubscribeEvent
    public void onFrozenTick(LivingEvent.LivingTickEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide || frozenUntil.isEmpty() || !(mob instanceof Enemy)) {
            return;
        }
        Long until = frozenUntil.get(mob);
        if (until == null) return;
        if (until <= mob.level().getGameTime() || !mob.isAlive()) {
            frozenUntil.remove(mob);
            return;
        }
        if (mob.tickCount % 5 == 0) {
            ((ServerLevel) mob.level()).sendParticles(ParticleTypes.ITEM_SNOWBALL, mob.getX(),
                    mob.getY() + mob.getBbHeight() / 2, mob.getZ(), 5, 0.3, 0.5, 0.3, 0.01);
        }
        // The normal living tick also counts down damage immunity. Keep the target hittable.
        if (mob.invulnerableTime > 0) mob.invulnerableTime--;
        if (mob.hurtTime > 0) mob.hurtTime--;
        mob.setDeltaMovement(0, 0, 0);
        event.setCanceled(true);
    }

    // Vanilla has already tried both hands for a totem when Forge fires LivingDeathEvent.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer) || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (player.isSpectator() || player instanceof FakePlayer) {
            return;
        }
        ServerLevel world = player.serverLevel();
        long now = world.getGameTime();
        CompoundTag data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (now < data.getLong(READY)) {
            return;
        }
        ItemStack globe = equipped(player);
        SnowGlobeRules.Rescue rescue = SnowGlobeRules.rescue(LocalDate.now());
        if (globe.isEmpty() || !ManaItemHandler.instance().requestManaExact(globe, player, rescue.mana, true)) {
            return;
        }

        event.setCanceled(true);
        data.putLong(READY, now + rescue.minutes * 60L * 20L);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        player.getPersistentData().putLong(PROTECTED, now + 60);
        player.setHealth(player.getMaxHealth() * 0.5F);
        player.clearFire();
        player.fallDistance = 0;
        for (LivingEntity mob : world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5),
                e -> e instanceof Enemy && e.isAlive() && e.canChangeDimensions() && player.distanceToSqr(e) <= 25)) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6));
        }
        celebrate(world, player.getX(), player.getY() + 1, player.getZ());
        player.displayClientMessage(Component.translatable("message.manaessencebridge.globe_rescue",
                rescue.minutes), true);
    }

    private static void celebrate(ServerLevel world, double x, double y, double z) {
        world.sendParticles(ParticleTypes.ITEM_SNOWBALL, x, y, z, 40, 0.5, 0.5, 0.5, 0.08);
        world.playSound(null, x, y, z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8F, 1.6F);
    }
}
