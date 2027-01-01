package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.CuriosApi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.network.chat.Component;

import net.minecraft.ChatFormatting;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;

public final class SoulLanternItem extends Item implements ICurioItem {
    private static final Rarity LEGENDARY = Rarity.create("MANAESSENCEBRIDGE_LEGENDARY", ChatFormatting.GOLD);

    public SoulLanternItem() {
        super(new Item.Properties().stacksTo(1).rarity(LEGENDARY).tab(CreativeModeTab.TAB_MISC));
    }

    public static ItemStack equipped(Player player) {
        return CuriosApi.getCuriosHelper().findFirstCurio(player, ModItems.LOST_SOUL_LANTERN.get())
                .map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
    }

    public static int souls(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, Math.min(SoulLanternRules.CAPACITY, stack.getTag().getInt("Souls"))) : 0;
    }

    static void store(ItemStack stack, int souls) {
        stack.getOrCreateTag().putInt("Souls", Math.min(SoulLanternRules.CAPACITY, Math.max(0, souls)));
    }

    @Override
    public boolean canSync(top.theillusivec4.curios.api.SlotContext context, ItemStack stack) {
        return true;
    }

    @Override
    public net.minecraft.nbt.CompoundTag writeSyncData(top.theillusivec4.curios.api.SlotContext context, ItemStack stack) {
        net.minecraft.nbt.CompoundTag data = new net.minecraft.nbt.CompoundTag();
        data.putInt("Souls", souls(stack));
        return data;
    }

    @Override
    public void readSyncData(top.theillusivec4.curios.api.SlotContext context, net.minecraft.nbt.CompoundTag data, ItemStack stack) {
        store(stack, data.getInt("Souls"));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.manaessencebridge.lantern.souls", souls(stack),
                SoulLanternRules.CAPACITY).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.manaessencebridge.lantern.guard").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.manaessencebridge.lantern.step",
                Component.keybind("key.manaessencebridge.step"))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.manaessencebridge.lantern.storm",
                Component.keybind("key.manaessencebridge.storm"))
                .withStyle(souls(stack) == 100 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.manaessencebridge.lantern.night").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new com.frostfirebloom.manaessencebridge.client.SoulLanternRenderer();
                return renderer;
            }
        });
    }
}
