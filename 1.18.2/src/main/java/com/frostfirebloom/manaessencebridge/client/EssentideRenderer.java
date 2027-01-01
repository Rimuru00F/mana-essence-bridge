package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.EssentideBlockEntity;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.mojang.math.Vector3f;
import com.mojang.math.Vector4f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.client.model.data.EmptyModelData;

/** Animated crown. The stem and island still use the normal block model. */
public final class EssentideRenderer {
    private static final ResourceLocation CUP = part("cup");
    private static final ResourceLocation PRISM = part("prism");
    private static final ResourceLocation ORBIT = part("orbit");
    private static final ResourceLocation MOTE = part("mote");
    private static final int FULL = 0xF000F0;
    private static final float ABSORB_TICKS = 18;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/essentide_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ForgeModelBakery.addSpecialModel(CUP);
        ForgeModelBakery.addSpecialModel(PRISM);
        ForgeModelBakery.addSpecialModel(ORBIT);
        ForgeModelBakery.addSpecialModel(MOTE);
    }

    static void render(EssentideBlockEntity flower, boolean moveIsland, float partial, PoseStack ms,
                       MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = flower.getBlockPos();
        float time = flower.getLevel().getGameTime() % 240 + partial + Math.floorMod(pos.hashCode(), 240);
        float age = flower.absorptionAge(partial);
        float progress = age >= 0 && age < ABSORB_TICKS ? age / ABSORB_TICKS : 0;
        float opening = Mth.sin(progress * (float) Math.PI);
        float impact = Math.max(0, 1 - Math.abs(progress - .7F) / .3F);
        float wave = Mth.sin(time * (float) Math.PI / 40);
        float pulse = flower.isDigesting() ? Mth.sin(time * (float) Math.PI / 20) : wave;
        float lift = .44F * wave + .87F * impact;
        float spin = progress * progress * (3 - 2 * progress);
        float size = 1 + (flower.isDigesting() ? .11F : .04F) * pulse + .21F * impact;
        float radius = 1 + .09F * wave - .76F * impact;
        VertexConsumer vertices = buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
        ms.pushPose();
        placeCrown(flower, moveIsland, partial, ms);
        draw(CUP, ms, vertices, impact > .4F ? FULL : light, overlay, 7.5F, 0, 0,
                1 + .03F * wave + .13F * opening, 1 - .15F * opening);
        draw(PRISM, ms, vertices, FULL, overlay, 12.9F, lift, 1.5F * time + 180 * spin, size, size);
        draw(ORBIT, ms, vertices, FULL, overlay, 12.7F, .3F * wave, -4.5F * time - 240 * spin, radius, radius);
        ms.popPose();
        if (progress > 0) {
            // The source stays in world space while the target moves with the Botania island.
            PoseStack local = new PoseStack();
            placeCrown(flower, moveIsland, partial, local);
            Vector4f target = new Vector4f(.5F, (12.9F + lift) / 16, .5F, 1);
            target.transform(local.last().pose());
            Vec3 source = flower.absorptionSource().subtract(pos.getX(), pos.getY(), pos.getZ());
            drawTrail(ms, vertices, overlay, source, target, progress);
        }
    }

    private static void placeCrown(EssentideBlockEntity flower, boolean moveIsland, float partial, PoseStack ms) {
        if (flower.isFloating()) {
            if (moveIsland) ManaFlowerRenderer.moveIsland(ms, flower.getBlockPos(), flower.getLevel(), partial);
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vec3 offset = flower.getBlockState().getOffset(flower.getLevel(), flower.getBlockPos());
            ms.translate(offset.x, offset.y, offset.z);
        }
    }

    private static void drawTrail(PoseStack ms, VertexConsumer vertices, int overlay, Vec3 from,
                                  Vector4f target, float progress) {
        for (int i = 0; i < 6; i++) {
            float t = (progress - i * .056F) / .7F;
            if (t <= 0 || t >= 1) continue;
            float arc = Mth.sin(t * (float) Math.PI);
            float angle = 5 * t + i * .6F;
            float size = arc * (1.6F - .16F * i);
            ms.pushPose();
            ms.translate(from.x + (target.x() - from.x) * t + .11 * arc * Mth.cos(angle) - .5,
                    from.y + (target.y() - from.y) * t + .4 * arc - .5,
                    from.z + (target.z() - from.z) * t + .11 * arc * Mth.sin(angle) - .5);
            draw(MOTE, ms, vertices, FULL, overlay, 8, 0, angle * 45, size, size);
            ms.popPose();
        }
    }

    private static void draw(ResourceLocation model, PoseStack ms, VertexConsumer vertices, int light,
                             int overlay, float pivot, float lift, float yaw, float size, float height) {
        ms.pushPose();
        ms.translate(.5, (pivot + lift) / 16, .5);
        if (yaw != 0) ms.mulPose(Vector3f.YP.rotationDegrees(yaw));
        ms.scale(size, height, size);
        ms.translate(-.5, -pivot / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(ms.last(), vertices,
                null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, EmptyModelData.INSTANCE);
        ms.popPose();
    }
}
