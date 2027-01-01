package com.frostfirebloom.manaessencebridge;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Rarity;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;

public final class SnowGlobeItem extends Item implements ICurioItem {
    public SnowGlobeItem() {
        super(new Item.Properties().maxStackSize(1).rarity(Rarity.EPIC).group(ItemGroup.MISC));
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.globe_power").mergeStyle(TextFormatting.AQUA));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.globe_cost").mergeStyle(TextFormatting.GRAY));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.globe_winter").mergeStyle(TextFormatting.AQUA));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.globe_aura",
                SnowGlobeRules.FREEZE_PERCENT).mergeStyle(TextFormatting.BLUE));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.globe_gift",
                SnowGlobeRules.GIFT_PERCENT).mergeStyle(TextFormatting.GOLD));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.globe_christmas").mergeStyle(TextFormatting.GREEN));
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean canRender(String identifier, int index, LivingEntity wearer, ItemStack stack) {
        return wearer instanceof PlayerEntity && !wearer.isInvisible() && !wearer.isSpectator();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void render(String identifier, int index, MatrixStack matrices, IRenderTypeBuffer buffers, int light,
                       LivingEntity wearer, float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch, ItemStack stack) {
        Minecraft client = Minecraft.getInstance();
        EntityRenderer<? super LivingEntity> renderer = client.getRenderManager().getRenderer(wearer);
        if (!(renderer instanceof LivingRenderer)) {
            return;
        }
        EntityModel<?> parent = ((LivingRenderer<?, ?>) renderer).getEntityModel();
        if (!(parent instanceof BipedModel) || !((BipedModel<?>) parent).bipedBody.showModel) {
            return;
        }

        matrices.push();
        ((BipedModel<?>) parent).bipedBody.translateRotate(matrices);
        boolean armored = !wearer.getItemStackFromSlot(EquipmentSlotType.CHEST).isEmpty();
        matrices.translate(0, 0.27, armored ? -0.21 : -0.16);
        matrices.rotate(Vector3f.ZP.rotationDegrees(180));
        matrices.scale(0.21F, 0.21F, 0.5F);
        client.getItemRenderer().renderItem(stack, ItemCameraTransforms.TransformType.NONE, light,
                OverlayTexture.NO_OVERLAY, matrices, buffers);
        matrices.pop();
    }
}
