package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ReaperbloomBlockEntity;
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
        ModelLoader.addSpecialModel(SICKLES);
        ModelLoader.addSpecialModel(SEED);
        ModelLoader.addSpecialModel(GRAINS);
    }

    static void render(ReaperbloomBlockEntity flower, float partial, MatrixStack ms, IRenderTypeBuffer buffers,
                       int light, int overlay) {
        BlockPos pos = flower.getPos();
        float time = flower.getWorld().getGameTime() % 80 + partial + Math.floorMod(pos.hashCode(), 80);
        float wave = MathHelper.sin(time * (float) Math.PI / 40);
        float age = flower.harvestAge(partial);
        float progress = age >= 0 && age < HARVEST_TICKS ? age / HARVEST_TICKS : 0;
        float sweep = progress * progress * (3 - 2 * progress);
        float pulse = MathHelper.sin(progress * (float) Math.PI);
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
        draw(SICKLES, ms, vertices, pulse > .65F ? FULL : light, overlay, 9.25F,
                .12F * wave + .38F * pulse, 360 * sweep, 1 + .085F * pulse);
        draw(SEED, ms, vertices, FULL, overlay, 12.24F,
                .19F * wave + .9F * pulse, 0, 1 + .045F * wave + .14F * pulse);
        if (pulse > .01F) {
            draw(GRAINS, ms, vertices, FULL, overlay, 12.5F, 3.6F * progress, 180 * sweep, pulse);
        }
        ms.pop();
    }

    private static void draw(ResourceLocation model, MatrixStack ms, IVertexBuilder vertices, int light,
                             int overlay, float pivot, float lift, float yaw, float size) {
        ms.push();
        ms.translate(.5, (pivot + lift) / 16, .5);
        if (yaw != 0) ms.rotate(Vector3f.YP.rotationDegrees(yaw));
        ms.scale(size, size, size);
        ms.translate(-.5, -pivot / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), vertices,
                null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, EmptyModelData.INSTANCE);
        ms.pop();
    }
}
