package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.tags.BlockTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.time.LocalDate;
import net.minecraft.util.RandomSource;
import java.util.UUID;

final class SnowGlobePassives {
    private static final String GIFT_DAY = ManaEssenceBridge.MODID + ":globe_gift_day";
    private static final AttributeModifier WINTER_SPEED = new AttributeModifier(
            UUID.fromString("ce6e2daa-90ec-4aa1-8b07-f77a9ec26798"), "Heart of Winter",
            0.30, AttributeModifier.Operation.MULTIPLY_TOTAL);

    private SnowGlobePassives() {}

    // One check per player, regardless of the number of equipped charms.
    static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer)
                || event.player instanceof FakePlayer || event.player.tickCount % 4 != 0) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        boolean wearing = player.isAlive() && !player.isSpectator() && !SnowGlobeEvents.equipped(player).isEmpty();
        updateSpeed(player, wearing && onWinterSurface(player));
        if (!wearing) return;
        if (player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
        if (player.tickCount % 20 != 0) return;
        ServerLevel world = player.serverLevel();
        if (SnowGlobeRules.season(LocalDate.now()) != 0 && !player.isInvisible()) {
            world.sendParticles(ParticleTypes.ITEM_SNOWBALL, player.getX(), player.getY() + 1.3,
                    player.getZ(), 4, 0.45, 0.6, 0.45, 0.01);
        }
        long time = world.getServer().getLevel(Level.OVERWORLD).getDayTime();
        if (time % 24_000 < 1_000) tryGift(player, time);
    }

    private static boolean onWinterSurface(ServerPlayer player) {
        if (!player.onGround()) return false;
        BlockPos feet = BlockPos.containing(player.getX(), player.getBoundingBox().minY, player.getZ());
        if (player.level().getBlockState(feet).getBlock() == Blocks.SNOW) return true;
        BlockState below = player.level().getBlockState(feet.below());
        return below.getBlock() == Blocks.SNOW_BLOCK || below.getBlock() == Blocks.SNOW || below.is(BlockTags.ICE);
    }

    private static void updateSpeed(Player player, boolean active) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(WINTER_SPEED) == active) return;
        if (active) {
            speed.addTransientModifier(WINTER_SPEED);
        } else {
            speed.removeModifier(WINTER_SPEED);
        }
    }

    private static void tryGift(ServerPlayer player, long time) {
        CompoundTag data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        long lastDay = data.contains(GIFT_DAY) ? data.getLong(GIFT_DAY) : -1;
        if (!SnowGlobeRules.canRollGift(time, lastDay)) return;

        // Mark failed rolls too. Re-equipping, relogging and respawning must not reroll a morning.
        data.putLong(GIFT_DAY, time / 24_000);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        RandomSource random = player.getRandom();
        if (random.nextInt(100) >= SnowGlobeRules.GIFT_PERCENT) return;

        ItemStack gift = chooseGift(random);
        player.displayClientMessage(Component.translatable("message.manaessencebridge.globe_gift",
                gift.getDisplayName(), gift.getCount()), true);
        if (!player.getInventory().add(gift)) {
            player.drop(gift, false);
        }
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.55F, 1.8F);
    }

    private static ItemStack chooseGift(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 5) return gift("botania:mana_diamond", 1);
        if (roll < 10) return gift("botania:elementium_ingot", 1);
        if (roll < 35) return gift("botania:manasteel_ingot", 1 + random.nextInt(2));
        if (roll < 65) {
            String tier = random.nextBoolean() ? "inferium" : "prudentium";
            return gift("mysticalagriculture:" + tier + "_essence", 1 + random.nextInt(3));
        }
        String color = DyeColor.byId(random.nextInt(16)).getName();
        return gift("botania:" + color + "_petal", 2 + random.nextInt(3));
    }

    private static ItemStack gift(String id, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        // Mystical Agriculture is optional.
        if (item == null || item == Items.AIR) {
            item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("botania", "manasteel_ingot"));
            count = 1;
        }
        return new ItemStack(item, count);
    }
}
