package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.MysticarnationBlockEntity;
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
import net.minecraft.util.math.vector.Vector4f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

/** Independently hinged petals and short, overlapping pulses toward growing crops. */
public final class MysticarnationRenderer {
    private static final ResourceLocation OUTER = part("outer");
    private static final ResourceLocation INNER = part("inner");
    private static final ResourceLocation HEART = part("heart");
    private static final ResourceLocation WAVE = part("wave");
    private static final ResourceLocation POLLEN = part("pollen");
    private static final int FULL = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/mysticarnation_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(OUTER);
        ModelLoader.addSpecialModel(INNER);
        ModelLoader.addSpecialModel(HEART);
        ModelLoader.addSpecialModel(WAVE);
        ModelLoader.addSpecialModel(POLLEN);
    }

    private static float bloom(float age) {
        if (age <= 0 || age >= 16) return 0;
        return MathHelper.sin((float) Math.PI * .5F * Math.min(1, age / 5)) * Math.min(1, (16 - age) / 7);
    }

    static void render(MysticarnationBlockEntity flower, boolean moveIsland, float partial, MatrixStack ms,
                       IRenderTypeBuffer buffers, int light, int overlay) {
        float time = flower.getWorld().getGameTime() % 80 + partial + Math.floorMod(flower.getPos().hashCode(), 80);
        float idle = MathHelper.sin(time * (float) Math.PI / 40);
        float outer = 0, inner = 0, pulse = 0;
        boolean active = false;
        for (int i = 0; i < MysticarnationBlockEntity.WAVE_SLOTS; i++) {
            float age = flower.growthAge(i, partial);
            if (age < 0 || age >= MysticarnationBlockEntity.BLOOM_TICKS) continue;
            active = true;
            outer = Math.max(outer, bloom(age));
            inner = Math.max(inner, bloom(age - 2));
            pulse = Math.max(pulse, bloom(age - 1));
        }

        IVertexBuilder vertices = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        float lift = .19F * idle + .55F * pulse;
        float size = 1 + .042F * idle + .13F * pulse;
        ms.push();
        placeCrown(flower, moveIsland, partial, ms);
        petals(ms, vertices, light, overlay, OUTER, 0, 1.42F, 8.19F, 21 * outer + 2.2F * idle);
        petals(ms, vertices, light, overlay, INNER, 30, 1.14F, 8.92F, 32 * inner + 2.2F * idle);
        ms.translate(.5, (10.4F + lift) / 16, .5);
        ms.scale(size, size, size);
        ms.translate(-.5, -10.4 / 16, -.5);
        draw(HEART, ms, vertices, FULL, overlay);
        ms.pop();
        if (!active) return;

        // Transform only the origin. Targets stay fixed even while the island moves.
        MatrixStack local = new MatrixStack();
        placeCrown(flower, moveIsland, partial, local);
        Vector4f origin = new Vector4f(.5F, (10.4F + lift + 2.6F * size) / 16, .5F, 1);
        origin.transform(local.getLast().getMatrix());
        for (int i = 0; i < MysticarnationBlockEntity.WAVE_SLOTS; i++) {
            float age = flower.growthAge(i, partial);
            if (age <= 3 || age >= MysticarnationBlockEntity.BLOOM_TICKS) continue;
            BlockPos target = flower.growthTarget(i).subtract(flower.getPos());
            wave(ms, vertices, overlay, origin, target, age);
        }
    }

    private static void placeCrown(MysticarnationBlockEntity flower, boolean moveIsland, float partial, MatrixStack ms) {
        if (flower.isFloating()) {
            if (moveIsland) ManaFlowerRenderer.moveIsland(ms, flower.getPos(), flower.getWorld(), partial);
            ms.translate(.25, .45, .25);
            ms.scale(.5F, .5F, .5F);
        } else {
            Vector3d offset = flower.getBlockState().getOffset(flower.getWorld(), flower.getPos());
            ms.translate(offset.x, offset.y, offset.z);
        }
    }

    private static void petals(MatrixStack ms, IVertexBuilder vertices, int light, int overlay,
                               ResourceLocation model, float offset, float radius, float height, float opening) {
        ms.push();
        ms.translate(.5, height / 16, .5);
        // The baked inner petal already points 30 degrees away from the outer one.
        for (int i = 0; i < 6; i++) {
            ms.push();
            ms.rotate(Vector3f.YP.rotationDegrees(i * 60 + offset));
            ms.translate(0, 0, radius / 16);
            ms.rotate(Vector3f.XP.rotationDegrees(opening));
            ms.translate(0, 0, -radius / 16);
            if (offset != 0) ms.rotate(Vector3f.YP.rotationDegrees(-offset));
            ms.translate(-.5, -height / 16, -.5);
            draw(model, ms, vertices, light, overlay);
            ms.pop();
        }
        ms.pop();
    }

    private static void wave(MatrixStack ms, IVertexBuilder vertices, int overlay, Vector4f from, BlockPos to, float age) {
        double dx = to.getX() + .5 - from.getX();
        double dy = to.getY() + .42 - from.getY();
        double dz = to.getZ() + .5 - from.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        for (int i = 0; i < 5; i++) {
            float t = (age - 3 - i * .7F) / 12;
            if (t <= 0 || t >= 1) continue;
            float arc = MathHelper.sin(t * (float) Math.PI);
            float scale = (i == 0 ? .9F : 1.65F - i * .24F) * arc;
            ms.push();
            ms.translate(from.getX() + dx * t, from.getY() + dy * t + .46 * arc, from.getZ() + dz * t);
            if (i == 0) {
                double slope = dy + .46 * Math.PI * Math.cos(t * Math.PI);
                ms.rotate(Vector3f.YP.rotation((float) Math.atan2(dx, dz)));
                ms.rotate(Vector3f.XP.rotation((float) Math.atan2(distance, slope)));
            }
            ms.scale(scale, scale, scale);
            ms.translate(-.5, -.5, -.5);
            draw(i == 0 ? WAVE : POLLEN, ms, vertices, FULL, overlay);
            ms.pop();
        }
    }

    private static void draw(ResourceLocation model, MatrixStack ms, IVertexBuilder vertices, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), vertices,
                null, mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, EmptyModelData.INSTANCE);
    }
}
