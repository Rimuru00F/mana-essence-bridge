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
import org.apache.commons.lang3.tuple.ImmutableTriple;
import top.theillusivec4.curios.api.CuriosApi;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Rarity;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.KeybindTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;

public final class SoulLanternItem extends Item implements ICurioItem {
    private static final Rarity LEGENDARY = Rarity.create("MANAESSENCEBRIDGE_LEGENDARY", TextFormatting.GOLD);

    public SoulLanternItem() {
        super(new Item.Properties().maxStackSize(1).rarity(LEGENDARY).group(ItemGroup.MISC)
                .setISTER(() -> () -> new com.frostfirebloom.manaessencebridge.client.SoulLanternRenderer()));
    }

    public static ItemStack equipped(PlayerEntity player) {
        return CuriosApi.getCuriosHelper().findEquippedCurio(ModItems.LOST_SOUL_LANTERN.get(), player)
                .map(ImmutableTriple::getRight).orElse(ItemStack.EMPTY);
    }

    public static int souls(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, Math.min(SoulLanternRules.CAPACITY, stack.getTag().getInt("Souls"))) : 0;
    }

    static void store(ItemStack stack, int souls) {
        stack.getOrCreateTag().putInt("Souls", Math.min(SoulLanternRules.CAPACITY, Math.max(0, souls)));
    }

    @Override
    public boolean canSync(String identifier, int index, LivingEntity wearer, ItemStack stack) {
        return true;
    }

    @Override
    public net.minecraft.nbt.CompoundNBT writeSyncData(ItemStack stack) {
        net.minecraft.nbt.CompoundNBT data = new net.minecraft.nbt.CompoundNBT();
        data.putInt("Souls", souls(stack));
        return data;
    }

    @Override
    public void readSyncData(net.minecraft.nbt.CompoundNBT data, ItemStack stack) {
        store(stack, data.getInt("Souls"));
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.lantern.souls", souls(stack),
                SoulLanternRules.CAPACITY).mergeStyle(TextFormatting.GREEN));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.lantern.guard").mergeStyle(TextFormatting.GRAY));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.lantern.step",
                new KeybindTextComponent("key.manaessencebridge.step"))
                .mergeStyle(TextFormatting.AQUA));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.lantern.storm",
                new KeybindTextComponent("key.manaessencebridge.storm"))
                .mergeStyle(souls(stack) == 100 ? TextFormatting.GOLD : TextFormatting.GRAY));
        tooltip.add(new TranslationTextComponent("tooltip.manaessencebridge.lantern.night").mergeStyle(TextFormatting.DARK_PURPLE));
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
        boolean armored = !wearer.getItemStackFromSlot(EquipmentSlotType.LEGS).isEmpty();
        matrices.translate(armored ? .36 : .32, .79, -.105);
        matrices.rotate(Vector3f.ZP.rotationDegrees(180));
        matrices.rotate(Vector3f.XP.rotationDegrees(14 * limbSwingAmount * (float) Math.sin(limbSwing)));
        matrices.rotate(Vector3f.YP.rotationDegrees(35));
        matrices.scale(.34F, .34F, .34F);
        client.getItemRenderer().renderItem(stack, ItemCameraTransforms.TransformType.NONE, light,
                OverlayTexture.NO_OVERLAY, matrices, buffers);
        matrices.pop();
    }
}
