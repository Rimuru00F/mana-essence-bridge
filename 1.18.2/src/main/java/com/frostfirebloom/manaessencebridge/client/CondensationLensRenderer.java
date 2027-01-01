package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.client.model.data.EmptyModelData;

public final class CondensationLensRenderer extends BlockEntityWithoutLevelRenderer {
    public CondensationLensRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static final ResourceLocation FRAME = part("frame");
    private static final ResourceLocation CORE = part("core");
    private static final ResourceLocation ORBIT = part("orbit");
    private static final ResourceLocation GLASS = part("glass");

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/condensation_lens_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ForgeModelBakery.addSpecialModel(FRAME);
        ForgeModelBakery.addSpecialModel(CORE);
        ForgeModelBakery.addSpecialModel(ORBIT);
        ForgeModelBakery.addSpecialModel(GLASS);
    }

    @Override
    public void renderByItem(ItemStack stack, TransformType view, PoseStack matrix,
                               MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.level == null ? Util.getMillis() / 50.0
                : mc.level.getGameTime() + (double) mc.getFrameTime();
        float phase = (float) ((ticks % 120) / 120);
        float pulse = .5F - .5F * (float) Math.cos(phase * 6 * Math.PI);
        matrix.pushPose();
        // Botania renders its installed lens with NONE at the front of the spreader.
        // Reduce the depth around the optical centre without flattening the hand model.
        if (view == TransformType.NONE) {
            matrix.translate(.5, .5, .5);
            matrix.scale(.87F, .87F, .58F);
            matrix.translate(-.5, -.5, -.5);
        }
        draw(FRAME, matrix, buffers, light, overlay, 1);
        matrix.pushPose();
        matrix.translate(.5, .5, .5);
        matrix.mulPose(Vector3f.ZP.rotationDegrees(phase * 360));
        matrix.translate(-.5, -.5, -.5);
        draw(ORBIT, matrix, buffers, 0xF000F0, overlay, 1);
        matrix.popPose();
        matrix.pushPose();
        matrix.translate(.5, .5, .5);
        float size = .84F + .29F * pulse;
        matrix.scale(size, size, size);
        matrix.translate(-.5, -.5, -.5);
        draw(CORE, matrix, buffers, 0xF000F0, overlay, .66F + .34F * pulse);
        matrix.popPose();
        draw(GLASS, matrix, buffers, light, overlay, 1);
        matrix.popPose();
    }

    private static void draw(ResourceLocation part, PoseStack matrix, MultiBufferSource buffers,
                             int light, int overlay, float brightness) {
        Minecraft mc = Minecraft.getInstance();
        RenderType layer = GLASS.equals(part)
                ? RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)
                : RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS);
        mc.getBlockRenderer().getModelRenderer().renderModel(matrix.last(),
                buffers.getBuffer(layer), null, mc.getModelManager().getModel(part),
                brightness, brightness, brightness,
                light, overlay, EmptyModelData.INSTANCE);
    }
}
