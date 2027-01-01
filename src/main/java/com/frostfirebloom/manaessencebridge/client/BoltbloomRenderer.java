package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.BoltbloomBlockEntity;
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

/** Animated crown. The stem and island still use the normal block model. */
public final class BoltbloomRenderer {
    private static final ResourceLocation OUTER = part("outer");
    private static final ResourceLocation INNER = part("inner");
    private static final ResourceLocation HEART = part("heart");
    private static final ResourceLocation FLASH = part("flash");
    private static final ResourceLocation SPARKS = part("sparks");
    private static final ResourceLocation ARCS = part("arcs");
    private static final int FULL = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/boltbloom_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(OUTER);
        ModelLoader.addSpecialModel(INNER);
        ModelLoader.addSpecialModel(HEART);
        ModelLoader.addSpecialModel(FLASH);
        ModelLoader.addSpecialModel(SPARKS);
        ModelLoader.addSpecialModel(ARCS);
    }

    static void render(BoltbloomBlockEntity flower, float partial, MatrixStack ms, IRenderTypeBuffer buffers,
                       int light, int overlay) {
        BlockPos pos = flower.getPos();
        float time = (flower.getWorld().getGameTime() % 24000L) + partial + Math.floorMod(pos.hashCode(), 800);
        float age = flower.absorptionAge(partial);
        boolean storm = flower.isStormVisible();
        float flash = age >= 0 && age < 24 ? 1 - age / 24 : 0;
        flash *= flash;
        float wave = MathHelper.sin(time * (float) Math.PI / 40);
        float pulse = storm ? MathHelper.sin(time * (float) Math.PI / 5) : wave;
        float lift = .07F * pulse + (storm ? .12F : 0) - .38F * flash;
        ms.push();
        if (flower.isFloating()) {
            // Same centre-based scale and vertical offset as Botania's floating_flower loader.
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vector3d offset = flower.getBlockState().getOffset(flower.getWorld(), pos);
            ms.translate(offset.x, offset.y, offset.z);
        }
        IVertexBuilder vertices = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        int petalLight = flash > .5F ? FULL : light;
        draw(OUTER, ms, vertices, petalLight, overlay, 8.6F, 0, wave * 4, 1, 1 + lift);
        draw(INNER, ms, vertices, petalLight, overlay, 8.6F, 0, 0, 1, 1 + lift);
        float size = 1 + .07F * pulse + .6F * flash;
        draw(flash > .35F ? FLASH : HEART, ms, vertices, FULL, overlay, 12.4F,
                .36F * pulse + .72F * flash, -1.5F * time, size, size);
        float radius = 1 - .89F * flash;
        draw(SPARKS, ms, vertices, FULL, overlay, 12.4F, .3F * wave, 4.5F * time + 180 * flash, radius, radius);
        if (flash > .29F || (storm && ((int) time % 10 < 4 || (int) time % 10 == 6))) {
            draw(ARCS, ms, vertices, FULL, overlay, 13.55F, 4.92F * lift, 0, 1, 1);
        }
        ms.pop();
    }

    private static void draw(ResourceLocation model, MatrixStack ms, IVertexBuilder vertices, int light,
                             int overlay, float pivot, float lift, float yaw, float width, float height) {
        ms.push();
        ms.translate(.5, (pivot + lift) / 16, .5);
        if (yaw != 0) ms.rotate(Vector3f.YP.rotationDegrees(yaw));
        ms.scale(width, height, width);
        ms.translate(-.5, -pivot / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), vertices,
                null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, EmptyModelData.INSTANCE);
        ms.pop();
    }
}
