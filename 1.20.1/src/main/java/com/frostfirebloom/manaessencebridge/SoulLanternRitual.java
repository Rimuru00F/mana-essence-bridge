package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import vazkii.botania.common.block.block_entity.mana.ManaPoolBlockEntity;

import java.time.LocalDate;
import java.util.List;

public final class SoulLanternRitual {
    private static final String CLAIM = ManaEssenceBridge.MODID + ":lantern_year";
    private static final ResourceLocation STEEL = new ResourceLocation("botania", "terrasteel_ingot");

    private static int ingredient(ItemStack stack) {
        if (stack.getItem() == Items.NETHER_STAR) return 0;
        if (EssenceTier.fromItem(stack.getItem()) == EssenceTier.INSANIUM) return 1;
        if (STEEL.equals(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem()))) return 2;
        if (stack.getItem() == Items.JACK_O_LANTERN) return 3;
        if (stack.getItem() == Items.GHAST_TEAR) return 4;
        return -1;
    }

    // Inventory throws do not always carry a thrower in vanilla. Keep offerings
    // from different players from merging while the ritual window is open.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void toss(ItemTossEvent event) {
        Player player = event.getPlayer();
        ItemEntity item = event.getEntity();
        if (!(player instanceof ServerPlayer) || player instanceof FakePlayer
                || !SoulLanternRules.midnight(player.level().getDayTime())
                || ingredient(item.getItem()) < 0 || !SoulLanternRules.halloween(LocalDate.now())) return;
        // Do not change pickup permissions for ordinary trades on Halloween.
        ServerLevel world = ((ServerPlayer) player).serverLevel();
        for (BlockEntity tile : com.frostfirebloom.manaessencebridge.NearbyPools.loaded(world, player.blockPosition(), 9)) {
            if (!(tile instanceof ManaPoolBlockEntity) || tile.isRemoved()) continue;
            BlockPos pos = tile.getBlockPos();
            if (pos.distToCenterSqr(player.getX(), player.getY(), player.getZ()) > 81
                    || !structure(world, pos)) continue;
            item.setThrower(player.getUUID());
            item.getPersistentData().putUUID("manaessencebridge:offering", player.getUUID());
            item.setTarget(player.getUUID());
            return;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer)
                || event.player.tickCount % 5 != 0 || event.player instanceof FakePlayer
                || !event.player.isAlive() || event.player.isSpectator()) return;
        ServerPlayer player = (ServerPlayer) event.player;
        ServerLevel world = player.serverLevel();
        if (!SoulLanternRules.midnight(world.getDayTime())) return;
        LocalDate date = LocalDate.now();
        if (!SoulLanternRules.halloween(date)) return;
        CompoundTag saved = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        for (ItemEntity star : world.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8),
                e -> e.getItem().getItem() == Items.NETHER_STAR && offeredBy(e, player) && player.distanceToSqr(e) <= 64)) {
            BlockPos pos = star.blockPosition();
            BlockEntity tile = world.getBlockEntity(pos);
            if (!(tile instanceof ManaPoolBlockEntity) || !structure(world, pos)) continue;
            if (saved.getInt(CLAIM) >= date.getYear()) { hint(player, "claimed"); return; }
            ManaPoolBlockEntity pool = (ManaPoolBlockEntity) tile;
            InferiumCatalystCapability cap = pool.getCapability(ModCapabilities.INFERIUM_CATALYST_CAPABILITY).orElse(null);
            if (cap == null || cap.getTier() < EssenceTier.SUPREMIUM.getLevel()
                    || !PoolAccess.mayUse(player, cap.getOwner())) { hint(player, "pool"); continue; }
            if (!SoulLanternRules.fullPool(pool.getCurrentMana(), PoolCapacity.maxMana(pool))) {
                hint(player, "mana");
                continue;
            }
            List<ItemEntity> items = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos),
                    e -> offeredBy(e, player) && pos.equals(e.blockPosition()) && ingredient(e.getItem()) >= 0);
            int[] left = SoulLanternRules.offerings();
            int[] counts = new int[left.length];
            for (ItemEntity item : items) counts[ingredient(item.getItem())] += item.getItem().getCount();
            if (!SoulLanternRules.complete(counts)) { hint(player, "offer"); continue; }

            // Nothing is consumed until the entire recipe is present on the server.
            ItemEntity reward = new ItemEntity(world, pos.getX()+.5, pos.getY()+.8, pos.getZ()+.5,
                    new ItemStack(ModItems.LOST_SOUL_LANTERN.get()));
            reward.setTarget(player.getUUID());
            reward.setPickUpDelay(35);
            reward.setDeltaMovement(0, .24, 0);
            if (!world.addFreshEntity(reward) || !reward.isAlive()) return;
            saved.putInt(CLAIM, date.getYear());
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
            for (ItemEntity item : items) {
                ItemStack stack = item.getItem().copy();
                int i = ingredient(stack);
                int take = Math.min(left[i], stack.getCount());
                if (take == 0) continue;
                left[i] -= take;
                stack.shrink(take);
                if (stack.isEmpty()) item.discard();
                else item.setItem(stack);
            }
            pool.receiveMana(-SoulLanternRules.RITUAL_MANA);
            pool.setChanged();
            pool.markDispatchable();
            for (int i = 0; i < 6; i++) LanternSpirit.celebrate(world, pos, i);
            world.sendParticles(ParticleTypes.SOUL, pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 45, .6, .35, .6, .08);
            world.playSound(null, pos, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1, .74F);
            player.displayClientMessage(Component.translatable("message.manaessencebridge.lantern.ritual"), true);
            return;
        }
    }

    private static void hint(ServerPlayer player, String reason) {
        if (player.tickCount % 40 == 0)
            player.displayClientMessage(Component.translatable("message.manaessencebridge.lantern." + reason), true);
    }

    private static boolean offeredBy(ItemEntity item, Player player) {
        return item.isAlive() && item.getOwner() == player
                && item.getPersistentData().hasUUID("manaessencebridge:offering")
                && player.getUUID().equals(item.getPersistentData().getUUID("manaessencebridge:offering"));
    }

    private static boolean structure(Level world, BlockPos pos) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && z == 0) continue;
            BlockPos block = pos.offset(x, 0, z);
            if (!world.hasChunkAt(block) || world.getBlockState(block).getBlock() !=
                    (x * z == 0 ? Blocks.SKELETON_SKULL : Blocks.SOUL_LANTERN)) return false;
        }
        return true;
    }
}
