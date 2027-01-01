package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.BumblebloomBlockEntity;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

import java.util.Random;

/** The island and the stem use the normal block model. */
public final class BumblebloomRenderer {
    private static final ResourceLocation OUTER = part("outer");
    private static final ResourceLocation INNER = part("inner");
    private static final ResourceLocation NECTAR = part("nectar");
    private static final ResourceLocation DRIPS = part("drips");
    private static final ResourceLocation BEE = part("bee");
    private static final ResourceLocation LEFT = part("left");
    private static final ResourceLocation RIGHT = part("right");
    private static final ResourceLocation HALO = part("halo");
    private static final ResourceLocation POLLEN = part("pollen");
    private static final ResourceLocation[] CELLS = new ResourceLocation[7];
    private static final Random RANDOM = new Random(0);
    private static final int FULL = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/bumblebloom_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        for (ResourceLocation model : new ResourceLocation[]{OUTER, INNER, NECTAR, DRIPS, BEE, LEFT, RIGHT, HALO, POLLEN}) {
            ModelLoader.addSpecialModel(model);
        }
        for (int i = 0; i < CELLS.length; i++) {
            CELLS[i] = part("cell" + i);
            ModelLoader.addSpecialModel(CELLS[i]);
        }
    }

    static void render(BumblebloomBlockEntity flower, float partial, MatrixStack ms,
                       IRenderTypeBuffer buffers, int light, int overlay) {
        BlockPos pos = flower.getPos();
        float t = flower.getWorld().getGameTime() % 80 + partial + Math.floorMod(pos.hashCode(), 80);
        float wave = MathHelper.sin(t * (float) Math.PI / 40);
        float age = flower.bloomAge(partial);
        float burst = age < BumblebloomBlockEntity.BLOOM_TICKS
                ? MathHelper.sin(age * (float) Math.PI / BumblebloomBlockEntity.BLOOM_TICKS) : 0;
        float near = Math.max(flower.opening(partial), burst);
        float spread = 1 + .027F * wave + .046F * burst;
        float height = 1 - .04F * wave - .1F * burst;
        float width = spread + .075F * near;
        float outerHeight = height - .42F * near;
        float lift = .78F * MathHelper.sin(t * (float) Math.PI / 10) + .7F * burst;
        ms.push();
        if (flower.isFloating()) {
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vector3d offset = flower.getBlockState().getOffset(flower.getWorld(), pos);
            ms.translate(offset.x, offset.y, offset.z);
        }
        IVertexBuilder vertices = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        draw(OUTER, ms, vertices, light, overlay, 8.64F, 0, 0, width, outerHeight);
        draw(INNER, ms, vertices, light, overlay, 8.85F, 0, 0, spread + .2F * near, height - .58F * near);
        for (int i = 0; i < CELLS.length; i++) {
            float flash = Math.max(0, 1 - Math.abs(age - i * 2 - 3) / 3);
            float shimmer = MathHelper.sin(t * (float) Math.PI / 20 + i);
            float intensity = .81F + .045F * shimmer + .14F * near;
            float rise = .11F * wave + .27F * near + .72F * flash;
            ms.push();
            ms.translate(0, rise / 16, 0);
            paint(CELLS[i], ms, vertices, FULL, overlay, Math.min(1, intensity + flash),
                    Math.min(1, intensity + flash), .78F + .22F * flash);
            ms.pop();
        }
        draw(BEE, ms, vertices, FULL, overlay, 14.6F, lift, 4.5F * t, 1, 1);
        IVertexBuilder glass = buffers.getBuffer(RenderType.getEntityTranslucentCull(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        ms.push();
        ms.translate(.5, (15.27 + lift) / 16, .5);
        ms.rotate(Vector3f.YP.rotationDegrees(4.5F * t));
        ms.translate(0, 0, 6.7 / 16);
        float flap = 18 + 42 * MathHelper.sin(t * (float) Math.PI / 2);
        wing(LEFT, ms, glass, overlay, flap);
        wing(RIGHT, ms, glass, overlay, -flap);
        ms.pop();

        float nectar = flower.nectarLevel(partial);
        if (nectar > .01F) {
            draw(NECTAR, ms, glass, FULL, overlay, 10.18F, 1.54F * (outerHeight - 1), 0, width, nectar);
            if (flower.isFloating()) {
                draw(DRIPS, ms, glass, FULL, overlay, -2.16F, 0, 0, 1, nectar * (1 + .08F * wave));
            }
        }
        if (age > 4 && age < 26) {
            float p = (age - 4) / 22;
            float alpha = Math.min(1, 5 * Math.min(p, 1 - p));
            effect(HALO, ms, glass, overlay, p, alpha, 1, 2.6F);
            effect(POLLEN, ms, glass, overlay, p, alpha, 1.29F, 4.8F);
        }
        ms.pop();
    }

    private static void wing(ResourceLocation model, MatrixStack ms, IVertexBuilder vertices, int overlay, float angle) {
        ms.push();
        ms.rotate(Vector3f.XP.rotationDegrees(angle));
        ms.translate(-.5, -15.27 / 16, -14.7 / 16);
        paint(model, ms, vertices, FULL, overlay, 1, 1, 1);
        ms.pop();
    }

    private static void effect(ResourceLocation part, MatrixStack ms, IVertexBuilder vertices, int overlay,
                               float progress, float alpha, float reach, float lift) {
        float size = .42F + reach * progress;
        ms.push();
        ms.translate(.5, (10.6 + lift * progress) / 16, .5);
        ms.rotate(Vector3f.YP.rotationDegrees(progress * 33));
        ms.scale(size, size, size);
        ms.translate(-.5, -10.6 / 16, -.5);
        IBakedModel model = Minecraft.getInstance().getModelManager().getModel(part);
        for (BakedQuad quad : model.getQuads(null, null, RANDOM, EmptyModelData.INSTANCE)) {
            vertices.addVertexData(ms.getLast(), quad, 1, 1, 1, alpha, FULL, overlay);
        }
        ms.pop();
    }

    private static void draw(ResourceLocation model, MatrixStack ms, IVertexBuilder vertices, int light,
                             int overlay, float pivot, float lift, float yaw, float size, float height) {
        ms.push();
        ms.translate(.5, (pivot + lift) / 16, .5);
        if (yaw != 0) ms.rotate(Vector3f.YP.rotationDegrees(yaw));
        ms.scale(size, height, size);
        ms.translate(-.5, -pivot / 16, -.5);
        paint(model, ms, vertices, light, overlay, 1, 1, 1);
        ms.pop();
    }

    private static void paint(ResourceLocation model, MatrixStack ms, IVertexBuilder vertices, int light,
                              int overlay, float r, float g, float b) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), vertices,
                null, mc.getModelManager().getModel(model), r, g, b, light, overlay, EmptyModelData.INSTANCE);
    }
}
