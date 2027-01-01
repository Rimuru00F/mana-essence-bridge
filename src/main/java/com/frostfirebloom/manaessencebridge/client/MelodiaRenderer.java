package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.MelodiaBlockEntity;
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
public final class MelodiaRenderer {
    private static final ResourceLocation SKIRT = part("skirt");
    private static final ResourceLocation CROWN = part("crown");
    private static final ResourceLocation HEART = part("heart");
    private static final ResourceLocation RING = part("ring");
    private static final ResourceLocation[] NOTES = {part("note0"), part("note1"), part("note2")};
    private static final int FULL = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/melodia_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(SKIRT);
        ModelLoader.addSpecialModel(CROWN);
        ModelLoader.addSpecialModel(HEART);
        ModelLoader.addSpecialModel(RING);
        for (ResourceLocation note : NOTES) ModelLoader.addSpecialModel(note);
    }

    private static int tint(int pitch, int idle, float strength) {
        if (strength <= 0) return idle;
        // The 25 pitches run from deep blue through turquoise and gold to pink.
        int color = MathHelper.hsvToRGB((1.64F - pitch / 32F) % 1, .81F, 1);
        int r = (int) MathHelper.lerp(strength, idle >> 16, color >> 16);
        int g = (int) MathHelper.lerp(strength, idle >> 8 & 255, color >> 8 & 255);
        int b = (int) MathHelper.lerp(strength, idle & 255, color & 255);
        return r << 16 | g << 8 | b;
    }

    static void render(MelodiaBlockEntity flower, float partial, MatrixStack ms,
                       IRenderTypeBuffer buffers, int light, int overlay) {
        BlockPos pos = flower.getPos();
        float time = flower.getWorld().getGameTime() % 160 + partial + Math.floorMod(pos.hashCode(), 160);
        float wave = MathHelper.sin(time * (float) Math.PI / 80);
        float age = flower.pulseAge(partial);
        float progress = MathHelper.clamp(age / MelodiaBlockEntity.PULSE_TICKS, 0, 1);
        float pulse = Math.min(1, age / 2) * (1 - progress);
        float beat = pulse * (flower.isChord() ? 1.45F : 1);
        float strength = Math.min(1, (1 - progress) * 2);
        ms.push();
        if (flower.isFloating()) {
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vector3d offset = flower.getBlockState().getOffset(flower.getWorld(), pos);
            ms.translate(offset.x, offset.y, offset.z);
        }
        IVertexBuilder vertices = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        draw(SKIRT, ms, vertices, light, overlay, 7.72F, .55F * beat, 0, 1 - .022F * wave + .095F * beat,
                1 + .05F * wave + .18F * beat, 0xFFFFFF);
        draw(CROWN, ms, vertices, light, overlay, 7.93F, 0, 0, 1 + .032F * wave + .24F * beat,
                1 - .024F * wave - .23F * beat, 0xFFFFFF);
        float size = 1 + .06F * wave + .24F * beat;
        draw(HEART, ms, vertices, FULL, overlay, 12.75F, .31F * wave + 1.9F * beat, time * 4.5F,
                size, size, tint(flower.pitch(0), 0xEA86FF, strength));
        float radius = 1 + .105F * beat;
        for (int i = 0; i < NOTES.length; i++) {
            float lift = .92F * MathHelper.sin(time * (float) Math.PI / 40 + i * 2.094395F) + 2.23F * beat;
            draw(NOTES[i], ms, vertices, FULL, overlay, 10.4F, lift, time * 2.25F, radius, radius,
                    tint(flower.pitch(i), 0xFFCA54, strength));
        }
        if (flower.isChord() && pulse > 0) {
            float ring = (.36F + progress) * Math.min(1, Math.min(age, MelodiaBlockEntity.PULSE_TICKS - age) / 2);
            draw(RING, ms, vertices, FULL, overlay, 8, 3.6F * progress, 0, ring, ring, 0xFFFFFF);
        }
        ms.pop();
    }

    private static void draw(ResourceLocation model, MatrixStack ms, IVertexBuilder vertices, int light,
                             int overlay, float pivot, float lift, float yaw, float size, float height, int rgb) {
        ms.push();
        ms.translate(.5, (pivot + lift) / 16, .5);
        if (yaw != 0) ms.rotate(Vector3f.YP.rotationDegrees(yaw));
        ms.scale(size, height, size);
        ms.translate(-.5, -pivot / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), vertices,
                null, mc.getModelManager().getModel(model), (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F,
                (rgb & 255) / 255F, light, overlay, EmptyModelData.INSTANCE);
        ms.pop();
    }
}
