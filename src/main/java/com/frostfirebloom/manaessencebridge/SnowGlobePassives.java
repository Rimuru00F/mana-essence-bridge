package com.frostfirebloom.manaessencebridge;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.attributes.ModifiableAttributeInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.Effects;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.time.LocalDate;
import java.util.Random;
import java.util.UUID;

final class SnowGlobePassives {
    private static final String GIFT_DAY = ManaEssenceBridge.MODID + ":globe_gift_day";
    private static final AttributeModifier WINTER_SPEED = new AttributeModifier(
            UUID.fromString("ce6e2daa-90ec-4aa1-8b07-f77a9ec26798"), "Heart of Winter",
            0.30, AttributeModifier.Operation.MULTIPLY_TOTAL);

    private SnowGlobePassives() {}

    // One check per player, regardless of the number of equipped charms.
    static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayerEntity)
                || event.player instanceof FakePlayer || event.player.ticksExisted % 4 != 0) {
            return;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        boolean wearing = player.isAlive() && !player.isSpectator() && !SnowGlobeEvents.equipped(player).isEmpty();
        updateSpeed(player, wearing && onWinterSurface(player));
        if (!wearing) return;
        if (player.isPotionActive(Effects.SLOWNESS)) {
            player.removePotionEffect(Effects.SLOWNESS);
        }
        if (player.ticksExisted % 20 != 0) return;
        ServerWorld world = player.getServerWorld();
        if (SnowGlobeRules.season(LocalDate.now()) != 0 && !player.isInvisible()) {
            world.spawnParticle(ParticleTypes.ITEM_SNOWBALL, player.getPosX(), player.getPosY() + 1.3,
                    player.getPosZ(), 4, 0.45, 0.6, 0.45, 0.01);
        }
        long time = world.getServer().getWorld(World.OVERWORLD).getDayTime();
        if (time % 24_000 < 1_000) tryGift(player, time);
    }

    private static boolean onWinterSurface(ServerPlayerEntity player) {
        if (!player.isOnGround()) return false;
        BlockPos feet = new BlockPos(player.getPosX(), player.getBoundingBox().minY, player.getPosZ());
        if (player.world.getBlockState(feet).getBlock() == Blocks.SNOW) return true;
        BlockState below = player.world.getBlockState(feet.down());
        return below.getBlock() == Blocks.SNOW_BLOCK || below.getBlock() == Blocks.SNOW || below.isIn(BlockTags.ICE);
    }

    private static void updateSpeed(PlayerEntity player, boolean active) {
        ModifiableAttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.hasModifier(WINTER_SPEED) == active) return;
        if (active) {
            speed.applyNonPersistentModifier(WINTER_SPEED);
        } else {
            speed.removeModifier(WINTER_SPEED);
        }
    }

    private static void tryGift(ServerPlayerEntity player, long time) {
        CompoundNBT data = player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        long lastDay = data.contains(GIFT_DAY) ? data.getLong(GIFT_DAY) : -1;
        if (!SnowGlobeRules.canRollGift(time, lastDay)) return;

        // Mark failed rolls too. Re-equipping, relogging and respawning must not reroll a morning.
        data.putLong(GIFT_DAY, time / 24_000);
        player.getPersistentData().put(PlayerEntity.PERSISTED_NBT_TAG, data);
        Random random = player.getRNG();
        if (random.nextInt(100) >= SnowGlobeRules.GIFT_PERCENT) return;

        ItemStack gift = chooseGift(random);
        player.sendStatusMessage(new TranslationTextComponent("message.manaessencebridge.globe_gift",
                gift.getDisplayName(), gift.getCount()), true);
        if (!player.inventory.addItemStackToInventory(gift)) {
            player.dropItem(gift, false);
        }
        player.getServerWorld().playSound(null, player.getPosX(), player.getPosY(), player.getPosZ(),
                SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 0.55F, 1.8F);
    }

    private static ItemStack chooseGift(Random random) {
        int roll = random.nextInt(100);
        if (roll < 5) return gift("botania:mana_diamond", 1);
        if (roll < 10) return gift("botania:elementium_ingot", 1);
        if (roll < 35) return gift("botania:manasteel_ingot", 1 + random.nextInt(2));
        if (roll < 65) {
            String tier = random.nextBoolean() ? "inferium" : "prudentium";
            return gift("mysticalagriculture:" + tier + "_essence", 1 + random.nextInt(3));
        }
        String color = DyeColor.byId(random.nextInt(16)).getString();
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
