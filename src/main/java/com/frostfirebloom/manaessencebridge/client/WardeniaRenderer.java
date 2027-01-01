package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.WardeniaBlockEntity;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

/** The island and the stem use the normal block model. */
public final class WardeniaRenderer {
    private static final ResourceLocation INNER = part("inner");
    private static final ResourceLocation OUTER = part("outer");
    private static final ResourceLocation HEART = part("heart");
    private static final ResourceLocation SIGILS = part("sigils");
    private static final ResourceLocation SHIELD = part("shield");
    private static final int FULL = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/wardenia_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(INNER);
        ModelLoader.addSpecialModel(OUTER);
        ModelLoader.addSpecialModel(HEART);
        ModelLoader.addSpecialModel(SIGILS);
        ModelLoader.addSpecialModel(SHIELD);
    }

    static void render(WardeniaBlockEntity flower, float partial, MatrixStack ms,
                       IRenderTypeBuffer buffers, int light, int overlay) {
        BlockPos pos = flower.getPos();
        float time = flower.getWorld().getGameTime() % 160 + partial + Math.floorMod(pos.hashCode(), 160);
        float wave = MathHelper.sin(time * (float) Math.PI / 80);
        float age = flower.guardAge(partial);
        float power = MathHelper.clamp(Math.min(age / 4, (WardeniaBlockEntity.GUARD_TICKS - age) / 7), 0, 1);
        ms.push();
        if (flower.isFloating()) {
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vector3d offset = flower.getBlockState().getOffset(flower.getWorld(), pos);
            ms.translate(offset.x, offset.y, offset.z);
        }
        IVertexBuilder vertices = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        float height = 1 - .04F * wave - .33F * power;
        draw(OUTER, ms, vertices, light, overlay, 8.05F, 0, 0, 1 + .022F * wave + .13F * power, height);
        draw(INNER, ms, vertices, light, overlay, 8.58F, 0, 0, 1 + .022F * wave + .24F * power, height);
        float size = 1 + .04F * wave + .12F * power;
        draw(HEART, ms, vertices, FULL, overlay, 10.6F, .18F * wave + .64F * power, 0, size, size);
        float radius = 1 + .14F * power;
        draw(SIGILS, ms, vertices, FULL, overlay, 8.47F, .48F * wave + 1.18F * power,
                2.25F * time + 45 * power, radius, radius);
        if (power > 0) {
            float rest = 1 - power;
            float cover = 1 - rest * rest * rest;
            IVertexBuilder veil = buffers.getBuffer(RenderType.getEntityTranslucentCull(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
            draw(SHIELD, ms, veil, FULL, overlay, 3.5F, 0, 0, cover, cover);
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
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), vertices,
                null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, EmptyModelData.INSTANCE);
        ms.pop();
    }
}
