package com.frostfirebloom.manaessencebridge.client;

import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.model.geom.PartPose;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Curios renderer; the belt follows the actual torso pose, including swimming. */
@OnlyIn(Dist.CLIENT)
public final class WardeniaBeltRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            ManaEssenceBridge.MODID, "textures/entity/wardenia_belt.png");

    // Four texture pixels per model unit. Matching editable source: branding/wardenia-belt/.
    private static final ModelPart BELT = createModel();

    private WardeniaBeltRenderer() {
    }

    private static ModelPart createModel() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("belt", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-16, 38, -8, 32, 8, 16, new CubeDeformation(1.6F))
                .texOffs(0, 28).addBox(-8, 34, -13, 16, 16, 3), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    public static void render(PoseStack matrices, MultiBufferSource buffers, int light,
                              LivingEntity wearer, ItemStack stack) {
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance()
                .getEntityRenderDispatcher().getRenderer(wearer);
        if (!(renderer instanceof LivingEntityRenderer)) {
            return;
        }
        EntityModel<?> parent = ((LivingEntityRenderer<?, ?>) renderer).getModel();
        if (!(parent instanceof HumanoidModel)) {
            return;
        }
        HumanoidModel<?> biped = (HumanoidModel<?>) parent;
        if (!biped.body.visible) {
            return;
        }

        matrices.pushPose();
        // Curios already supplies the entity render transform. Applying its body part also
        // accounts for crouching and avoids a second, incorrect sneaking translation.
        biped.body.translateAndRotate(matrices);
        if (!wearer.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            matrices.scale(1.18F, 1.0F, 1.34F);
        } else if (!wearer.getItemBySlot(EquipmentSlot.LEGS).isEmpty()) {
            matrices.scale(1.08F, 1.0F, 1.14F);
        }
        matrices.scale(0.25F, 0.25F, 0.25F);
        VertexConsumer vertices = ItemRenderer.getArmorFoilBuffer(buffers,
                RenderType.entityCutoutNoCull(TEXTURE), false, stack.hasFoil());
        BELT.render(matrices, vertices, light, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
        matrices.popPose();
    }
}
