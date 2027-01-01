package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

public final class CondensationLensRenderer extends ItemStackTileEntityRenderer {
    private static final ResourceLocation FRAME = part("frame");
    private static final ResourceLocation CORE = part("core");
    private static final ResourceLocation ORBIT = part("orbit");
    private static final ResourceLocation GLASS = part("glass");

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/condensation_lens_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(FRAME);
        ModelLoader.addSpecialModel(CORE);
        ModelLoader.addSpecialModel(ORBIT);
        ModelLoader.addSpecialModel(GLASS);
    }

    @Override
    public void func_239207_a_(ItemStack stack, TransformType view, MatrixStack matrix,
                               IRenderTypeBuffer buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.world == null ? Util.milliTime() / 50.0
                : mc.world.getGameTime() + (double) mc.getRenderPartialTicks();
        float phase = (float) ((ticks % 120) / 120);
        float pulse = .5F - .5F * (float) Math.cos(phase * 6 * Math.PI);
        matrix.push();
        // Botania renders its installed lens with NONE at the front of the spreader.
        // Reduce the depth around the optical centre without flattening the hand model.
        if (view == TransformType.NONE) {
            matrix.translate(.5, .5, .5);
            matrix.scale(.87F, .87F, .58F);
            matrix.translate(-.5, -.5, -.5);
        }
        draw(FRAME, matrix, buffers, light, overlay, 1);
        matrix.push();
        matrix.translate(.5, .5, .5);
        matrix.rotate(Vector3f.ZP.rotationDegrees(phase * 360));
        matrix.translate(-.5, -.5, -.5);
        draw(ORBIT, matrix, buffers, 0xF000F0, overlay, 1);
        matrix.pop();
        matrix.push();
        matrix.translate(.5, .5, .5);
        float size = .84F + .29F * pulse;
        matrix.scale(size, size, size);
        matrix.translate(-.5, -.5, -.5);
        draw(CORE, matrix, buffers, 0xF000F0, overlay, .66F + .34F * pulse);
        matrix.pop();
        draw(GLASS, matrix, buffers, light, overlay, 1);
        matrix.pop();
    }

    private static void draw(ResourceLocation part, MatrixStack matrix, IRenderTypeBuffer buffers,
                             int light, int overlay, float brightness) {
        Minecraft mc = Minecraft.getInstance();
        RenderType layer = GLASS.equals(part)
                ? RenderType.getEntityTranslucentCull(AtlasTexture.LOCATION_BLOCKS_TEXTURE)
                : RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE);
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(matrix.getLast(),
                buffers.getBuffer(layer), null, mc.getModelManager().getModel(part),
                brightness, brightness, brightness,
                light, overlay, EmptyModelData.INSTANCE);
    }
}
