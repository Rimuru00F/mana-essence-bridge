package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

/** Articulated copy in the ledger screen. The held item uses a single baked model. */
public final class LedgerRenderer {
    private static final ResourceLocation BODY = part("body");
    private static final ResourceLocation COVER = part("cover");
    private static final ResourceLocation FIRST = part("leaf1");
    private static final ResourceLocation SECOND = part("leaf2");

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/mana_ledger_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(BODY);
        ModelLoader.addSpecialModel(COVER);
        ModelLoader.addSpecialModel(FIRST);
        ModelLoader.addSpecialModel(SECOND);
    }

    private static float ease(float t) {
        t = MathHelper.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    static void render(MatrixStack pose, int x, int y, int size, float age, float sinceSort) {
        float open = ease(age / .36F);
        float first = ease((age - .21F) / .36F);
        float second = ease((age - .4F) / .36F);
        // Leaf on top of the left stack flips back and settles after sorting.
        if (age > .76F && sinceSort < .54F) {
            second = 1 - ease(sinceSort / .27F) + ease((sinceSort - .27F) / .27F);
        }

        Minecraft mc = Minecraft.getInstance();
        IRenderTypeBuffer.Impl buffers = mc.getRenderTypeBuffers().getBufferSource();
        pose.push();
        pose.translate(x, y, 60);
        pose.scale(size, -size, size);
        pose.rotate(Vector3f.XP.rotationDegrees(13));
        pose.rotate(Vector3f.YP.rotationDegrees(-18 + 12 * open));
        pose.translate(-.5 + open * (8 - 3.35) / 16, -.5, -.5);
        RenderSystem.enableDepthTest();
        RenderHelper.setupGuiFlatDiffuseLighting();
        draw(BODY, pose, buffers, 0);
        draw(COVER, pose, buffers, -169 * open);
        draw(FIRST, pose, buffers, -163 * first);
        draw(SECOND, pose, buffers, -157 * second);
        buffers.finish();
        RenderHelper.setupGui3DDiffuseLighting();
        pose.pop();
    }

    private static void draw(ResourceLocation model, MatrixStack pose, IRenderTypeBuffer buffers, float angle) {
        Minecraft mc = Minecraft.getInstance();
        pose.push();
        pose.translate(3.35 / 16, 0, 9.18 / 16);
        pose.rotate(Vector3f.YP.rotationDegrees(angle));
        pose.translate(-3.35 / 16, 0, -9.18 / 16);
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(pose.getLast(),
                buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE)),
                null, mc.getModelManager().getModel(model), 1, 1, 1, 0xF000F0,
                OverlayTexture.NO_OVERLAY, EmptyModelData.INSTANCE);
        pose.pop();
    }
}
