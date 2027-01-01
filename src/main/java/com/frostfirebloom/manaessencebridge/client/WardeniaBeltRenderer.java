package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Curios 1.16 renderer; the belt follows the actual torso pose, including swimming. */
@OnlyIn(Dist.CLIENT)
public final class WardeniaBeltRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            ManaEssenceBridge.MODID, "textures/entity/wardenia_belt.png");

    // Four texture pixels per model unit. Matching editable source: branding/wardenia-belt/.
    private static final ModelRenderer BELT = createModel();

    private WardeniaBeltRenderer() {
    }

    private static ModelRenderer createModel() {
        ModelRenderer model = new ModelRenderer(128, 64, 0, 0);
        model.addBox(-16, 38, -8, 32, 8, 16, 1.6F);
        model.setTextureOffset(0, 28).addBox(-8, 34, -13, 16, 16, 3);
        return model;
    }

    public static void render(MatrixStack matrices, IRenderTypeBuffer buffers, int light,
                              LivingEntity wearer, ItemStack stack) {
        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance()
                .getRenderManager().getRenderer(wearer);
        if (!(renderer instanceof LivingRenderer)) {
            return;
        }
        EntityModel<?> parent = ((LivingRenderer<?, ?>) renderer).getEntityModel();
        if (!(parent instanceof BipedModel)) {
            return;
        }
        BipedModel<?> biped = (BipedModel<?>) parent;
        if (!biped.bipedBody.showModel) {
            return;
        }

        matrices.push();
        // Curios already supplies the entity render transform. Applying its body part also
        // accounts for crouching and avoids a second, incorrect sneaking translation.
        biped.bipedBody.translateRotate(matrices);
        if (!wearer.getItemStackFromSlot(EquipmentSlotType.CHEST).isEmpty()) {
            matrices.scale(1.18F, 1.0F, 1.34F);
        } else if (!wearer.getItemStackFromSlot(EquipmentSlotType.LEGS).isEmpty()) {
            matrices.scale(1.08F, 1.0F, 1.14F);
        }
        matrices.scale(0.25F, 0.25F, 0.25F);
        IVertexBuilder vertices = ItemRenderer.getArmorVertexBuilder(buffers,
                RenderType.getEntityCutoutNoCull(TEXTURE), false, stack.hasEffect());
        BELT.render(matrices, vertices, light, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
        matrices.pop();
    }
}
