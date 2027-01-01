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
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.client.model.data.EmptyModelData;

public final class SiphonRenderer extends BlockEntityWithoutLevelRenderer {
    public SiphonRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static final ResourceLocation BODY = part("body");
    private static final ResourceLocation CORE = part("core");
    private static final ResourceLocation CURRENT = part("current");
    private static final ResourceLocation GLASS = part("glass");
    private static final int IDLE = 0x32EFFF;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/essence_siphon_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ForgeModelBakery.addSpecialModel(BODY);
        ForgeModelBakery.addSpecialModel(CORE);
        ForgeModelBakery.addSpecialModel(CURRENT);
        ForgeModelBakery.addSpecialModel(GLASS);
    }

    private static int color(Minecraft mc, TransformType view) {
        if (view != TransformType.FIRST_PERSON_RIGHT_HAND && view != TransformType.FIRST_PERSON_LEFT_HAND
                || mc.level == null || !(mc.hitResult instanceof BlockHitResult)
                || mc.hitResult.getType() != HitResult.Type.BLOCK) {
            return IDLE;
        }
        BlockPos pos = ((BlockHitResult) mc.hitResult).getBlockPos();
        if (ClientPoolTiers.get(pos) <= 0) return IDLE;
        if (!ClientPoolTiers.isPullEnabled(pos)) return 0xFF383C;
        return mc.level.hasNeighborSignal(pos) ? 0xFFB32A : 0x42FF69;
    }

    @Override
    public void renderByItem(ItemStack stack, TransformType view, PoseStack matrix,
                               MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.level == null ? Util.getMillis() / 50.0
                : mc.level.getGameTime() + (double) mc.getFrameTime();
        float angle = (float) ((ticks % 120) * 3);
        draw(BODY, matrix, buffers, light, overlay, 0xFFFFFF);
        matrix.pushPose();
        double bob = .25 * Math.sin(Math.toRadians(angle * 2));
        matrix.translate(.5, (10 + bob) / 16, .5);
        matrix.mulPose(Vector3f.YP.rotationDegrees(angle));
        matrix.translate(-.5, -10 / 16D, -.5);
        draw(CORE, matrix, buffers, 0xF000F0, overlay, color(mc, view));
        matrix.popPose();
        matrix.pushPose();
        matrix.translate(.5, 0, .5);
        matrix.mulPose(Vector3f.YP.rotationDegrees(-3 * angle));
        matrix.translate(-.5, 0, -.5);
        draw(CURRENT, matrix, buffers, 0xF000F0, overlay, 0xFFFFFF);
        matrix.popPose();
        draw(GLASS, matrix, buffers, light, overlay, 0xFFFFFF);
    }

    private static void draw(ResourceLocation part, PoseStack matrix, MultiBufferSource buffers,
                             int light, int overlay, int rgb) {
        Minecraft mc = Minecraft.getInstance();
        RenderType layer = GLASS.equals(part)
                ? RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)
                : RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS);
        mc.getBlockRenderer().getModelRenderer().renderModel(matrix.last(),
                buffers.getBuffer(layer), null, mc.getModelManager().getModel(part),
                (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F,
                light, overlay, EmptyModelData.INSTANCE);
    }
}
