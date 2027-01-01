package com.frostfirebloom.manaessencebridge;

import net.minecraft.block.Blocks;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import vazkii.botania.common.block.tile.mana.TilePool;

import java.time.LocalDate;
import java.util.List;

public final class SoulLanternRitual {
    private static final String CLAIM = ManaEssenceBridge.MODID + ":lantern_year";
    private static final ResourceLocation STEEL = new ResourceLocation("botania", "terrasteel_ingot");

    private static int ingredient(ItemStack stack) {
        if (stack.getItem() == Items.NETHER_STAR) return 0;
        if (EssenceTier.fromItem(stack.getItem()) == EssenceTier.INSANIUM) return 1;
        if (STEEL.equals(stack.getItem().getRegistryName())) return 2;
        if (stack.getItem() == Items.JACK_O_LANTERN) return 3;
        if (stack.getItem() == Items.GHAST_TEAR) return 4;
        return -1;
    }

    // Inventory throws do not always carry a thrower in vanilla. Keep offerings
    // from different players from merging while the ritual window is open.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void toss(ItemTossEvent event) {
        PlayerEntity player = event.getPlayer();
        ItemEntity item = event.getEntityItem();
        if (!(player instanceof ServerPlayerEntity) || player instanceof FakePlayer
                || !SoulLanternRules.midnight(player.world.getDayTime())
                || ingredient(item.getItem()) < 0 || !SoulLanternRules.halloween(LocalDate.now())) return;
        // Do not change pickup permissions for ordinary trades on Halloween.
        ServerWorld world = ((ServerPlayerEntity) player).getServerWorld();
        for (TileEntity tile : world.loadedTileEntityList) {
            if (!(tile instanceof TilePool) || tile.isRemoved()) continue;
            BlockPos pos = tile.getPos();
            if (pos.distanceSq(player.getPosX(), player.getPosY(), player.getPosZ(), true) > 81
                    || !structure(world, pos)) continue;
            item.setThrowerId(player.getUniqueID());
            item.setOwnerId(player.getUniqueID());
            return;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayerEntity)
                || event.player.ticksExisted % 5 != 0 || event.player instanceof FakePlayer
                || !event.player.isAlive() || event.player.isSpectator()) return;
        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        ServerWorld world = player.getServerWorld();
        if (!SoulLanternRules.midnight(world.getDayTime())) return;
        LocalDate date = LocalDate.now();
        if (!SoulLanternRules.halloween(date)) return;
        CompoundNBT saved = player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        for (ItemEntity star : world.getEntitiesWithinAABB(ItemEntity.class, player.getBoundingBox().grow(8),
                e -> e.getItem().getItem() == Items.NETHER_STAR && offeredBy(e, player) && player.getDistanceSq(e) <= 64)) {
            BlockPos pos = star.getPosition();
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof TilePool) || !structure(world, pos)) continue;
            if (saved.getInt(CLAIM) >= date.getYear()) { hint(player, "claimed"); return; }
            TilePool pool = (TilePool) tile;
            InferiumCatalystCapability cap = pool.getCapability(ModCapabilities.INFERIUM_CATALYST_CAPABILITY).orElse(null);
            if (cap == null || cap.getTier() < EssenceTier.SUPREMIUM.getLevel()
                    || !PoolAccess.mayUse(player, cap.getOwner())) { hint(player, "pool"); continue; }
            if (!SoulLanternRules.fullPool(pool.getCurrentMana(), PoolCapacity.maxMana(pool))) {
                hint(player, "mana");
                continue;
            }
            List<ItemEntity> items = world.getEntitiesWithinAABB(ItemEntity.class, new AxisAlignedBB(pos),
                    e -> offeredBy(e, player) && pos.equals(e.getPosition()) && ingredient(e.getItem()) >= 0);
            int[] left = SoulLanternRules.offerings();
            int[] counts = new int[left.length];
            for (ItemEntity item : items) counts[ingredient(item.getItem())] += item.getItem().getCount();
            if (!SoulLanternRules.complete(counts)) { hint(player, "offer"); continue; }

            // Nothing is consumed until the entire recipe is present on the server.
            ItemEntity reward = new ItemEntity(world, pos.getX()+.5, pos.getY()+.8, pos.getZ()+.5,
                    new ItemStack(ModItems.LOST_SOUL_LANTERN.get()));
            reward.setOwnerId(player.getUniqueID());
            reward.setPickupDelay(35);
            reward.setMotion(0, .24, 0);
            if (!world.addEntity(reward) || !reward.isAlive()) return;
            saved.putInt(CLAIM, date.getYear());
            player.getPersistentData().put(PlayerEntity.PERSISTED_NBT_TAG, saved);
            for (ItemEntity item : items) {
                ItemStack stack = item.getItem().copy();
                int i = ingredient(stack);
                int take = Math.min(left[i], stack.getCount());
                if (take == 0) continue;
                left[i] -= take;
                stack.shrink(take);
                if (stack.isEmpty()) item.remove();
                else item.setItem(stack);
            }
            pool.receiveMana(-SoulLanternRules.RITUAL_MANA);
            pool.markDirty();
            pool.markDispatchable();
            for (int i = 0; i < 6; i++) LanternSpirit.celebrate(world, pos, i);
            world.spawnParticle(ParticleTypes.SOUL, pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 45, .6, .35, .6, .08);
            world.playSound(null, pos, SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.PLAYERS, 1, .74F);
            player.sendStatusMessage(new TranslationTextComponent("message.manaessencebridge.lantern.ritual"), true);
            return;
        }
    }

    private static void hint(ServerPlayerEntity player, String reason) {
        if (player.ticksExisted % 40 == 0)
            player.sendStatusMessage(new TranslationTextComponent("message.manaessencebridge.lantern." + reason), true);
    }

    private static boolean offeredBy(ItemEntity item, PlayerEntity player) {
        return item.isAlive() && player.getUniqueID().equals(item.getThrowerId())
                && player.getUniqueID().equals(item.getOwnerId());
    }

    private static boolean structure(World world, BlockPos pos) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && z == 0) continue;
            BlockPos block = pos.add(x, 0, z);
            if (!world.isBlockPresent(block) || world.getBlockState(block).getBlock() !=
                    (x * z == 0 ? Blocks.SKELETON_SKULL : Blocks.SOUL_LANTERN)) return false;
        }
        return true;
    }
}
