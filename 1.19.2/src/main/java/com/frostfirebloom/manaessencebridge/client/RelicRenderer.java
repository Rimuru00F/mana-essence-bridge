package com.frostfirebloom.manaessencebridge.client;

import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;

import com.frostfirebloom.manaessencebridge.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public final class RelicRenderer implements ICurioRenderer {
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(ModItems.WARDENIA_BELT.get(), RelicRenderer::new);
            CuriosRendererRegistry.register(ModItems.ALFHEIM_SNOW_GLOBE.get(), RelicRenderer::new);
            CuriosRendererRegistry.register(ModItems.LOST_SOUL_LANTERN.get(), RelicRenderer::new);
        });
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partial, float age, float yaw, float pitch) {
        LivingEntity wearer = slot.entity();
        if (!(wearer instanceof Player) || wearer.isInvisible() || wearer.isSpectator()) return;
        if (stack.is(ModItems.WARDENIA_BELT.get())) {
            WardeniaBeltRenderer.render(pose, buffers, light, wearer, stack);
            return;
        }
        if (!(parent.getModel() instanceof HumanoidModel<?> model) || !model.body.visible) return;
        pose.pushPose();
        model.body.translateAndRotate(pose);
        if (stack.is(ModItems.LOST_SOUL_LANTERN.get())) {
            boolean armored = !wearer.getItemBySlot(EquipmentSlot.LEGS).isEmpty();
            pose.translate(armored ? .36 : .32, .79, -.105);
            pose.mulPose(Vector3f.ZP.rotationDegrees(180));
            pose.mulPose(Vector3f.XP.rotationDegrees(14 * limbSwingAmount * (float) Math.sin(limbSwing)));
            pose.mulPose(Vector3f.YP.rotationDegrees(35));
            pose.scale(.34F, .34F, .34F);
        } else {
            boolean armored = !wearer.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
            pose.translate(0, .27, armored ? -.21 : -.16);
            pose.mulPose(Vector3f.ZP.rotationDegrees(180));
            pose.scale(.21F, .21F, .5F);
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, TransformType.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, 0);
        pose.popPose();
    }
}
