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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

public final class SiphonRenderer extends ItemStackTileEntityRenderer {
    private static final ResourceLocation BODY = part("body");
    private static final ResourceLocation CORE = part("core");
    private static final ResourceLocation CURRENT = part("current");
    private static final ResourceLocation GLASS = part("glass");
    private static final int IDLE = 0x32EFFF;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/essence_siphon_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(BODY);
        ModelLoader.addSpecialModel(CORE);
        ModelLoader.addSpecialModel(CURRENT);
        ModelLoader.addSpecialModel(GLASS);
    }

    private static int color(Minecraft mc, TransformType view) {
        if (view != TransformType.FIRST_PERSON_RIGHT_HAND && view != TransformType.FIRST_PERSON_LEFT_HAND
                || mc.world == null || !(mc.objectMouseOver instanceof BlockRayTraceResult)
                || mc.objectMouseOver.getType() != RayTraceResult.Type.BLOCK) {
            return IDLE;
        }
        BlockPos pos = ((BlockRayTraceResult) mc.objectMouseOver).getPos();
        if (ClientPoolTiers.get(pos) <= 0) return IDLE;
        if (!ClientPoolTiers.isPullEnabled(pos)) return 0xFF383C;
        return mc.world.isBlockPowered(pos) ? 0xFFB32A : 0x42FF69;
    }

    @Override
    public void func_239207_a_(ItemStack stack, TransformType view, MatrixStack matrix,
                               IRenderTypeBuffer buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.world == null ? Util.milliTime() / 50.0
                : mc.world.getGameTime() + (double) mc.getRenderPartialTicks();
        float angle = (float) ((ticks % 120) * 3);
        draw(BODY, matrix, buffers, light, overlay, 0xFFFFFF);
        matrix.push();
        double bob = .25 * Math.sin(Math.toRadians(angle * 2));
        matrix.translate(.5, (10 + bob) / 16, .5);
        matrix.rotate(Vector3f.YP.rotationDegrees(angle));
        matrix.translate(-.5, -10 / 16D, -.5);
        draw(CORE, matrix, buffers, 0xF000F0, overlay, color(mc, view));
        matrix.pop();
        matrix.push();
        matrix.translate(.5, 0, .5);
        matrix.rotate(Vector3f.YP.rotationDegrees(-3 * angle));
        matrix.translate(-.5, 0, -.5);
        draw(CURRENT, matrix, buffers, 0xF000F0, overlay, 0xFFFFFF);
        matrix.pop();
        draw(GLASS, matrix, buffers, light, overlay, 0xFFFFFF);
    }

    private static void draw(ResourceLocation part, MatrixStack matrix, IRenderTypeBuffer buffers,
                             int light, int overlay, int rgb) {
        Minecraft mc = Minecraft.getInstance();
        RenderType layer = GLASS.equals(part)
                ? RenderType.getEntityTranslucentCull(AtlasTexture.LOCATION_BLOCKS_TEXTURE)
                : RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE);
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(matrix.getLast(),
                buffers.getBuffer(layer), null, mc.getModelManager().getModel(part),
                (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F,
                light, overlay, EmptyModelData.INSTANCE);
    }
}
