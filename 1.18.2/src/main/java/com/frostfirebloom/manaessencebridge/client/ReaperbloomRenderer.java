package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ReaperbloomBlockEntity;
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
public final class ReaperbloomRenderer {
    private static final ResourceLocation SICKLES = part("sickles");
    private static final ResourceLocation SEED = part("seed");
    private static final ResourceLocation GRAINS = part("grains");
    private static final int FULL = 0xF000F0;
    private static final float HARVEST_TICKS = 18;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/reaperbloom_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ForgeModelBakery.addSpecialModel(SICKLES);
        ForgeModelBakery.addSpecialModel(SEED);
        ForgeModelBakery.addSpecialModel(GRAINS);
    }

    static void render(ReaperbloomBlockEntity flower, float partial, PoseStack ms, MultiBufferSource buffers,
                       int light, int overlay) {
        BlockPos pos = flower.getBlockPos();
        float time = flower.getLevel().getGameTime() % 80 + partial + Math.floorMod(pos.hashCode(), 80);
        float wave = Mth.sin(time * (float) Math.PI / 40);
        float age = flower.harvestAge(partial);
        float progress = age >= 0 && age < HARVEST_TICKS ? age / HARVEST_TICKS : 0;
        float sweep = progress * progress * (3 - 2 * progress);
        float pulse = Mth.sin(progress * (float) Math.PI);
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
        draw(SICKLES, ms, vertices, pulse > .65F ? FULL : light, overlay, 9.25F,
                .12F * wave + .38F * pulse, 360 * sweep, 1 + .085F * pulse);
        draw(SEED, ms, vertices, FULL, overlay, 12.24F,
                .19F * wave + .9F * pulse, 0, 1 + .045F * wave + .14F * pulse);
        if (pulse > .01F) {
            draw(GRAINS, ms, vertices, FULL, overlay, 12.5F, 3.6F * progress, 180 * sweep, pulse);
        }
        ms.popPose();
    }

    private static void draw(ResourceLocation model, PoseStack ms, VertexConsumer vertices, int light,
                             int overlay, float pivot, float lift, float yaw, float size) {
        ms.pushPose();
        ms.translate(.5, (pivot + lift) / 16, .5);
        if (yaw != 0) ms.mulPose(Vector3f.YP.rotationDegrees(yaw));
        ms.scale(size, size, size);
        ms.translate(-.5, -pivot / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(ms.last(), vertices,
                null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, EmptyModelData.INSTANCE);
        ms.popPose();
    }
}
