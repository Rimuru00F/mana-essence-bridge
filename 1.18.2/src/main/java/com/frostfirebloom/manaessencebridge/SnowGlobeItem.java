package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;

public final class SnowGlobeItem extends Item implements ICurioItem {
    public SnowGlobeItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).tab(CreativeModeTab.TAB_MISC));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(new TranslatableComponent("tooltip.manaessencebridge.globe_power").withStyle(ChatFormatting.AQUA));
        tooltip.add(new TranslatableComponent("tooltip.manaessencebridge.globe_cost").withStyle(ChatFormatting.GRAY));
        tooltip.add(new TranslatableComponent("tooltip.manaessencebridge.globe_winter").withStyle(ChatFormatting.AQUA));
        tooltip.add(new TranslatableComponent("tooltip.manaessencebridge.globe_aura",
                SnowGlobeRules.FREEZE_PERCENT).withStyle(ChatFormatting.BLUE));
        tooltip.add(new TranslatableComponent("tooltip.manaessencebridge.globe_gift",
                SnowGlobeRules.GIFT_PERCENT).withStyle(ChatFormatting.GOLD));
        tooltip.add(new TranslatableComponent("tooltip.manaessencebridge.globe_christmas").withStyle(ChatFormatting.GREEN));
    }

}
