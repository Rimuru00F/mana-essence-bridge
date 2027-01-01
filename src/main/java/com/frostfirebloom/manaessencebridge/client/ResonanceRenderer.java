package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.EssenceTier;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.HandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;
import vazkii.botania.api.mana.IManaPool;

import java.lang.ref.WeakReference;

public final class ResonanceRenderer extends ItemStackTileEntityRenderer {
    private static final ResourceLocation OUTER = part("outer");
    private static final ResourceLocation INNER = part("inner");
    private static final ResourceLocation CORE = part("core");
    private static final ResourceLocation SHARDS = part("shards");
    private static final int IDLE = 0x35ECFF;
    private static final int DURATION = 30;
    private static WeakReference<ClientWorld> releaseWorld = new WeakReference<>(null);
    private static long releaseTick;
    private static EssenceTier releasedTier;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/resonance_crystal_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(OUTER);
        ModelLoader.addSpecialModel(INNER);
        ModelLoader.addSpecialModel(CORE);
        ModelLoader.addSpecialModel(SHARDS);
    }

    static void onRelease(ClientWorld world, EssenceTier removed) {
        releaseWorld = new WeakReference<>(world);
        releaseTick = world.getGameTime();
        releasedTier = removed;
    }

    private static int color(EssenceTier tier) {
        // Keep a little light in shadowed facets, even for pure red and blue tiers.
        int r = Math.round(27 + 228 * tier.particleRed());
        int g = Math.round(27 + 228 * tier.particleGreen());
        int b = Math.round(27 + 228 * tier.particleBlue());
        return r << 16 | g << 8 | b;
    }

    private static int targetColor(Minecraft mc, double ticks) {
        if (!(mc.objectMouseOver instanceof BlockRayTraceResult)
                || mc.objectMouseOver.getType() != RayTraceResult.Type.BLOCK) return IDLE;
        BlockPos pos = ((BlockRayTraceResult) mc.objectMouseOver).getPos();
        EssenceTier tier = EssenceTier.byLevel(ClientPoolTiers.get(pos));
        TileEntity tile = mc.world.getTileEntity(pos);
        if (tier == null || !(tile instanceof IManaPool)) return IDLE;
        if (((IManaPool) tile).getCurrentMana() >= tier.getManaCost()) return color(tier);
        // A pulse in brightness also distinguishes an error on red Supremium.
        double pulse = .5 - .5 * Math.cos(ticks * Math.PI / 8);
        int red = (int) (108 + 147 * pulse);
        int highlight = (int) (18 + 54 * pulse);
        return red << 16 | highlight << 8 | highlight;
    }

    @Override
    public void func_239207_a_(ItemStack stack, TransformType view, MatrixStack matrix,
                               IRenderTypeBuffer buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.world == null ? Util.milliTime() / 50.0
                : mc.world.getGameTime() + (double) mc.getRenderPartialTicks();
        boolean held = mc.world != null && mc.player != null && view == (mc.player.getPrimaryHand() == HandSide.RIGHT
                ? TransformType.FIRST_PERSON_RIGHT_HAND : TransformType.FIRST_PERSON_LEFT_HAND);
        double age = held && mc.world == releaseWorld.get() ? ticks - releaseTick : -1;
        boolean releasing = age >= 0 && age < DURATION;
        float spread = releasing ? (float) Math.sin(Math.PI * age / DURATION) : 0;
        int rgb = releasing ? color(releasedTier) : held ? targetColor(mc, ticks) : IDLE;
        float angle = (float) ((ticks % 160) * 2.25);
        matrix.push();
        matrix.translate(.5, .5, .5);
        ring(OUTER, 1, angle, spread, matrix, buffers, light, overlay);
        ring(INNER, -1, angle, spread, matrix, buffers, light, overlay);
        matrix.push();
        matrix.rotate(Vector3f.YP.rotationDegrees(-angle * 2));
        matrix.translate(-.5, -.5, -.5);
        draw(SHARDS, matrix, buffers, 0xF000F0, overlay, rgb);
        matrix.pop();
        matrix.rotate(Vector3f.YP.rotationDegrees(angle));
        matrix.translate(-.5, -.5 + .024 * Math.sin(Math.toRadians(2 * angle)), -.5);
        draw(CORE, matrix, buffers, 0xF000F0, overlay, rgb);
        matrix.pop();
    }

    private static void ring(ResourceLocation part, int sign, float angle, float spread, MatrixStack matrix,
                             IRenderTypeBuffer buffers, int light, int overlay) {
        matrix.push();
        matrix.translate(0, sign * spread * .13, 0);
        matrix.rotate(Vector3f.ZP.rotationDegrees(sign * 34));
        matrix.rotate(Vector3f.XP.rotationDegrees(49 + spread * 23));
        matrix.rotate(Vector3f.ZP.rotationDegrees(sign * angle));
        matrix.translate(-.5, -.5, -.5);
        draw(part, matrix, buffers, light, overlay, 0xFFFFFF);
        matrix.pop();
    }

    private static void draw(ResourceLocation part, MatrixStack matrix, IRenderTypeBuffer buffers,
                             int light, int overlay, int rgb) {
        Minecraft mc = Minecraft.getInstance();
        RenderType layer = RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE);
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(matrix.getLast(),
                buffers.getBuffer(layer), null, mc.getModelManager().getModel(part),
                (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F,
                light, overlay, EmptyModelData.INSTANCE);
    }
}
