package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.EssenceTier;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.client.model.data.EmptyModelData;
import vazkii.botania.api.mana.IManaPool;

import java.lang.ref.WeakReference;

public final class ResonanceRenderer extends BlockEntityWithoutLevelRenderer {
    public ResonanceRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static final ResourceLocation OUTER = part("outer");
    private static final ResourceLocation INNER = part("inner");
    private static final ResourceLocation CORE = part("core");
    private static final ResourceLocation SHARDS = part("shards");
    private static final int IDLE = 0x35ECFF;
    private static final int DURATION = 30;
    private static WeakReference<ClientLevel> releaseWorld = new WeakReference<>(null);
    private static long releaseTick;
    private static EssenceTier releasedTier;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/resonance_crystal_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ForgeModelBakery.addSpecialModel(OUTER);
        ForgeModelBakery.addSpecialModel(INNER);
        ForgeModelBakery.addSpecialModel(CORE);
        ForgeModelBakery.addSpecialModel(SHARDS);
    }

    static void onRelease(ClientLevel world, EssenceTier removed) {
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
        if (!(mc.hitResult instanceof BlockHitResult)
                || mc.hitResult.getType() != HitResult.Type.BLOCK) return IDLE;
        BlockPos pos = ((BlockHitResult) mc.hitResult).getBlockPos();
        EssenceTier tier = EssenceTier.byLevel(ClientPoolTiers.get(pos));
        BlockEntity tile = mc.level.getBlockEntity(pos);
        if (tier == null || !(tile instanceof IManaPool)) return IDLE;
        if (((IManaPool) tile).getCurrentMana() >= tier.getManaCost()) return color(tier);
        // A pulse in brightness also distinguishes an error on red Supremium.
        double pulse = .5 - .5 * Math.cos(ticks * Math.PI / 8);
        int red = (int) (108 + 147 * pulse);
        int highlight = (int) (18 + 54 * pulse);
        return red << 16 | highlight << 8 | highlight;
    }

    @Override
    public void renderByItem(ItemStack stack, TransformType view, PoseStack matrix,
                               MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.level == null ? Util.getMillis() / 50.0
                : mc.level.getGameTime() + (double) mc.getFrameTime();
        boolean held = mc.level != null && mc.player != null && view == (mc.player.getMainArm() == HumanoidArm.RIGHT
                ? TransformType.FIRST_PERSON_RIGHT_HAND : TransformType.FIRST_PERSON_LEFT_HAND);
        double age = held && mc.level == releaseWorld.get() ? ticks - releaseTick : -1;
        boolean releasing = age >= 0 && age < DURATION;
        float spread = releasing ? (float) Math.sin(Math.PI * age / DURATION) : 0;
        int rgb = releasing ? color(releasedTier) : held ? targetColor(mc, ticks) : IDLE;
        float angle = (float) ((ticks % 160) * 2.25);
        matrix.pushPose();
        matrix.translate(.5, .5, .5);
        ring(OUTER, 1, angle, spread, matrix, buffers, light, overlay);
        ring(INNER, -1, angle, spread, matrix, buffers, light, overlay);
        matrix.pushPose();
        matrix.mulPose(Vector3f.YP.rotationDegrees(-angle * 2));
        matrix.translate(-.5, -.5, -.5);
        draw(SHARDS, matrix, buffers, 0xF000F0, overlay, rgb);
        matrix.popPose();
        matrix.mulPose(Vector3f.YP.rotationDegrees(angle));
        matrix.translate(-.5, -.5 + .024 * Math.sin(Math.toRadians(2 * angle)), -.5);
        draw(CORE, matrix, buffers, 0xF000F0, overlay, rgb);
        matrix.popPose();
    }

    private static void ring(ResourceLocation part, int sign, float angle, float spread, PoseStack matrix,
                             MultiBufferSource buffers, int light, int overlay) {
        matrix.pushPose();
        matrix.translate(0, sign * spread * .13, 0);
        matrix.mulPose(Vector3f.ZP.rotationDegrees(sign * 34));
        matrix.mulPose(Vector3f.XP.rotationDegrees(49 + spread * 23));
        matrix.mulPose(Vector3f.ZP.rotationDegrees(sign * angle));
        matrix.translate(-.5, -.5, -.5);
        draw(part, matrix, buffers, light, overlay, 0xFFFFFF);
        matrix.popPose();
    }

    private static void draw(ResourceLocation part, PoseStack matrix, MultiBufferSource buffers,
                             int light, int overlay, int rgb) {
        Minecraft mc = Minecraft.getInstance();
        RenderType layer = RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS);
        mc.getBlockRenderer().getModelRenderer().renderModel(matrix.last(),
                buffers.getBuffer(layer), null, mc.getModelManager().getModel(part),
                (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F,
                light, overlay, EmptyModelData.INSTANCE);
    }
}
