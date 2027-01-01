package com.frostfirebloom.manaessencebridge;

import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.apache.commons.lang3.tuple.ImmutableTriple;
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

    public static ItemStack equipped(PlayerEntity player) {
        return CuriosApi.getCuriosHelper().findEquippedCurio(ModItems.ALFHEIM_SNOW_GLOBE.get(), player)
                .map(ImmutableTriple::getRight).orElse(ItemStack.EMPTY);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onRitual(PlayerInteractEvent.RightClickBlock event) {
        PlayerEntity player = event.getPlayer();
        if (event.getHand() != Hand.MAIN_HAND || !player.isSneaking() || player.isSpectator()
                || player instanceof FakePlayer || event.getUseItem() == Event.Result.DENY
                || event.getUseBlock() == Event.Result.DENY
                || !DIAMOND.equals(event.getItemStack().getItem().getRegistryName())) {
            return;
        }

        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (world.getBlockState(pos).getBlock() != Blocks.SNOW_BLOCK
                || !LIVINGROCK.equals(world.getBlockState(pos.down()).getBlock().getRegistryName())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(ActionResultType.SUCCESS);
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }

        int season = SnowGlobeRules.season(LocalDate.now());
        if (season == 0) {
            player.sendStatusMessage(new TranslationTextComponent("message.manaessencebridge.globe_dates"), true);
            return;
        }
        CompoundNBT data = player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        if (data.getInt(SEASON) == season) {
            player.sendStatusMessage(new TranslationTextComponent("message.manaessencebridge.globe_claimed"), true);
            return;
        }

        data.putInt(SEASON, season);
        player.getPersistentData().put(PlayerEntity.PERSISTED_NBT_TAG, data);
        if (!player.abilities.isCreativeMode) {
            event.getItemStack().shrink(1);
        }
        ItemStack gift = new ItemStack(ModItems.ALFHEIM_SNOW_GLOBE.get());
        if (!player.inventory.addItemStackToInventory(gift)) {
            player.dropItem(gift, false);
        }
        celebrate((ServerWorld) world, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5);
    }

    @SubscribeEvent
    public void onAttack(LivingAttackEvent event) {
        LivingEntity target = event.getEntityLiving();
        if (target.world.isRemote || event.getSource().canHarmInCreative()) {
            return;
        }
        Entity attacker = event.getSource().getImmediateSource();
        if ((target instanceof ServerPlayerEntity
                && target.getPersistentData().getLong(PROTECTED) > target.world.getGameTime())
                || (attacker instanceof LivingEntity && isFrozen((LivingEntity) attacker))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onSlowness(PotionEvent.PotionApplicableEvent event) {
        LivingEntity target = event.getEntityLiving();
        if (target instanceof ServerPlayerEntity && event.getPotionEffect().getPotion() == Effects.SLOWNESS
                && !target.isSpectator() && !equipped((PlayerEntity) target).isEmpty()) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDamage(LivingDamageEvent event) {
        if (!(event.getEntityLiving() instanceof ServerPlayerEntity) || event.getAmount() <= 0) {
            return;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) event.getEntityLiving();
        Entity attacker = event.getSource().getTrueSource();
        if (!(attacker instanceof LivingEntity) || !(attacker instanceof IMob) || !attacker.isAlive()
                || !attacker.canChangeDimension() || attacker.world != player.world
                || player.isSpectator() || equipped(player).isEmpty()) {
            return;
        }
        LivingEntity mob = (LivingEntity) attacker;
        boolean freeze = player.getRNG().nextInt(100) < SnowGlobeRules.FREEZE_PERCENT;
        // Potion timers pause during the two frozen seconds. Keep total hindrance at three seconds.
        mob.addPotionEffect(new EffectInstance(Effects.SLOWNESS, freeze ? 20 : 60, 2));
        if (freeze) {
            frozenUntil.put(mob, mob.world.getGameTime() + 40);
            mob.setMotion(0, 0, 0);
        }
        player.getServerWorld().spawnParticle(ParticleTypes.ITEM_SNOWBALL, mob.getPosX(),
                mob.getPosY() + mob.getHeight() / 2, mob.getPosZ(), freeze ? 24 : 8, 0.35, 0.5, 0.35, 0.04);
    }

    private boolean isFrozen(LivingEntity mob) {
        Long until = frozenUntil.get(mob);
        return until != null && until > mob.world.getGameTime() && mob.isAlive();
    }

    @SubscribeEvent
    public void onFrozenTick(LivingEvent.LivingUpdateEvent event) {
        LivingEntity mob = event.getEntityLiving();
        if (mob.world.isRemote || frozenUntil.isEmpty() || !(mob instanceof IMob)) {
            return;
        }
        Long until = frozenUntil.get(mob);
        if (until == null) return;
        if (until <= mob.world.getGameTime() || !mob.isAlive()) {
            frozenUntil.remove(mob);
            return;
        }
        if (mob.ticksExisted % 5 == 0) {
            ((ServerWorld) mob.world).spawnParticle(ParticleTypes.ITEM_SNOWBALL, mob.getPosX(),
                    mob.getPosY() + mob.getHeight() / 2, mob.getPosZ(), 5, 0.3, 0.5, 0.3, 0.01);
        }
        // The normal living tick also counts down damage immunity. Keep the target hittable.
        if (mob.hurtResistantTime > 0) mob.hurtResistantTime--;
        if (mob.hurtTime > 0) mob.hurtTime--;
        mob.setMotion(0, 0, 0);
        event.setCanceled(true);
    }

    // Vanilla has already tried both hands for a totem when Forge fires LivingDeathEvent.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof ServerPlayerEntity) || event.getSource().canHarmInCreative()) {
            return;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) event.getEntityLiving();
        if (player.isSpectator() || player instanceof FakePlayer) {
            return;
        }
        ServerWorld world = player.getServerWorld();
        long now = world.getGameTime();
        CompoundNBT data = player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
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
        player.getPersistentData().put(PlayerEntity.PERSISTED_NBT_TAG, data);
        player.getPersistentData().putLong(PROTECTED, now + 60);
        player.setHealth(player.getMaxHealth() * 0.5F);
        player.extinguish();
        player.fallDistance = 0;
        for (LivingEntity mob : world.getEntitiesWithinAABB(LivingEntity.class, player.getBoundingBox().grow(5),
                e -> e instanceof IMob && e.isAlive() && e.canChangeDimension() && player.getDistanceSq(e) <= 25)) {
            mob.addPotionEffect(new EffectInstance(Effects.SLOWNESS, 100, 6));
        }
        celebrate(world, player.getPosX(), player.getPosY() + 1, player.getPosZ());
        player.sendStatusMessage(new TranslationTextComponent("message.manaessencebridge.globe_rescue",
                rescue.minutes), true);
    }

    private static void celebrate(ServerWorld world, double x, double y, double z) {
        world.spawnParticle(ParticleTypes.ITEM_SNOWBALL, x, y, z, 40, 0.5, 0.5, 0.5, 0.08);
        world.playSound(null, x, y, z, SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 0.8F, 1.6F);
    }
}
