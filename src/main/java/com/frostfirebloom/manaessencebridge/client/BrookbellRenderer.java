package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.BrookbellBlockEntity;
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
public final class BrookbellRenderer {
    private static final ResourceLocation PETALS = part("petals");
    private static final ResourceLocation CUP = part("cup");
    private static final ResourceLocation DROP = part("drop");
    private static final ResourceLocation DEW = part("dew");
    private static final ResourceLocation WAVE = part("wave");
    private static final Random RANDOM = new Random(0);
    private static final int FULL = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/brookbell_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(PETALS);
        ModelLoader.addSpecialModel(CUP);
        ModelLoader.addSpecialModel(DROP);
        ModelLoader.addSpecialModel(DEW);
        ModelLoader.addSpecialModel(WAVE);
    }

    static void render(BrookbellBlockEntity flower, float partial, MatrixStack ms,
                       IRenderTypeBuffer buffers, int light, int overlay) {
        BlockPos pos = flower.getPos();
        float time = flower.getWorld().getGameTime() % 160 + partial + Math.floorMod(pos.hashCode(), 160);
        float wave = MathHelper.sin(time * (float) Math.PI / 80);
        float age = flower.rippleAge(partial);
        float pulse = age < BrookbellBlockEntity.RIPPLE_TICKS
                ? MathHelper.sin(age * (float) Math.PI / BrookbellBlockEntity.RIPPLE_TICKS) : 0;
        float dip = Math.max(0, 1 - Math.abs(age - 3) / 3);
        ms.push();
        if (flower.isFloating()) {
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vector3d offset = flower.getBlockState().getOffset(flower.getWorld(), pos);
            ms.translate(offset.x, offset.y, offset.z);
        }
        IVertexBuilder vertices = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        draw(DROP, ms, vertices, FULL, overlay, 11.4F, .51F * wave - 1.77F * dip + .96F * pulse,
                4.5F * time, 1 + .03F * wave + .23F * dip - .11F * pulse, 1 - .05F * wave - .3F * dip + .13F * pulse);
        draw(DEW, ms, vertices, FULL, overlay, 11.42F, .52F * wave + 1.6F * pulse,
                2.25F * time, 1 + .17F * pulse, 1);
        IVertexBuilder water = buffers.getBuffer(RenderType.getEntityTranslucentCull(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        float turn = 2 * wave + 7 * pulse;
        draw(CUP, ms, water, light, overlay, 7.17F, 0, -turn, 1 + .03F * wave + .2F * pulse,
                1 - .05F * wave - .27F * pulse);
        draw(PETALS, ms, water, light, overlay, 6.93F, 0, turn, 1 + .03F * wave + .09F * pulse,
                1 - .05F * wave - .35F * pulse);
        if (pulse > 0) {
            ripple(ms, water, overlay, age - 2, 0);
            ripple(ms, water, overlay, age - 6, -.42F);
        }
        ms.pop();
    }

    private static void ripple(MatrixStack ms, IVertexBuilder water, int overlay, float age, float offset) {
        if (age <= 0 || age >= 12) return;
        float progress = age / 12;
        float size = .17F + 1.17F * progress;
        float alpha = Math.min(1, Math.min(age, 12 - age) / 2);
        ms.push();
        ms.translate(.5, .5 + (1.84F * progress + offset * size) / 16, .5);
        ms.scale(size, size, size);
        ms.translate(-.5, -.5, -.5);
        IBakedModel model = Minecraft.getInstance().getModelManager().getModel(WAVE);
        for (BakedQuad quad : model.getQuads(null, null, RANDOM, EmptyModelData.INSTANCE)) {
            water.addVertexData(ms.getLast(), quad, 1, 1, 1, alpha, FULL, overlay);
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
