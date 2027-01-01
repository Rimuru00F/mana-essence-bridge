package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.BoltbloomBlockEntity;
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
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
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
        ForgeModelBakery.addSpecialModel(OUTER);
        ForgeModelBakery.addSpecialModel(INNER);
        ForgeModelBakery.addSpecialModel(HEART);
        ForgeModelBakery.addSpecialModel(FLASH);
        ForgeModelBakery.addSpecialModel(SPARKS);
        ForgeModelBakery.addSpecialModel(ARCS);
    }

    static void render(BoltbloomBlockEntity flower, float partial, PoseStack ms, MultiBufferSource buffers,
                       int light, int overlay) {
        BlockPos pos = flower.getBlockPos();
        float time = (flower.getLevel().getGameTime() % 24000L) + partial + Math.floorMod(pos.hashCode(), 800);
        float age = flower.absorptionAge(partial);
        boolean storm = flower.isStormVisible();
        float flash = age >= 0 && age < 24 ? 1 - age / 24 : 0;
        flash *= flash;
        float wave = Mth.sin(time * (float) Math.PI / 40);
        float pulse = storm ? Mth.sin(time * (float) Math.PI / 5) : wave;
        float lift = .07F * pulse + (storm ? .12F : 0) - .38F * flash;
        ms.pushPose();
        if (flower.isFloating()) {
            // Same centre-based scale and vertical offset as Botania's floating_flower loader.
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vec3 offset = flower.getBlockState().getOffset(flower.getLevel(), pos);
            ms.translate(offset.x, offset.y, offset.z);
        }
        VertexConsumer vertices = buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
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
        ms.popPose();
    }

    private static void draw(ResourceLocation model, PoseStack ms, VertexConsumer vertices, int light,
                             int overlay, float pivot, float lift, float yaw, float width, float height) {
        ms.pushPose();
        ms.translate(.5, (pivot + lift) / 16, .5);
        if (yaw != 0) ms.mulPose(Vector3f.YP.rotationDegrees(yaw));
        ms.scale(width, height, width);
        ms.translate(-.5, -pivot / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(ms.last(), vertices,
                null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, EmptyModelData.INSTANCE);
        ms.popPose();
    }
}
