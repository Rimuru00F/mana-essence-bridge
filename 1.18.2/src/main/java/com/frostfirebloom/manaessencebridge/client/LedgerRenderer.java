package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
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
        ForgeModelBakery.addSpecialModel(BODY);
        ForgeModelBakery.addSpecialModel(COVER);
        ForgeModelBakery.addSpecialModel(FIRST);
        ForgeModelBakery.addSpecialModel(SECOND);
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    static void render(PoseStack pose, int x, int y, int size, float age, float sinceSort) {
        float open = ease(age / .36F);
        float first = ease((age - .21F) / .36F);
        float second = ease((age - .4F) / .36F);
        // Leaf on top of the left stack flips back and settles after sorting.
        if (age > .76F && sinceSort < .54F) {
            second = 1 - ease(sinceSort / .27F) + ease((sinceSort - .27F) / .27F);
        }

        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(x, y, 60);
        pose.scale(size, -size, size);
        pose.mulPose(Vector3f.XP.rotationDegrees(13));
        pose.mulPose(Vector3f.YP.rotationDegrees(-18 + 12 * open));
        pose.translate(-.5 + open * (8 - 3.35) / 16, -.5, -.5);
        RenderSystem.enableDepthTest();
        Lighting.setupForFlatItems();
        draw(BODY, pose, buffers, 0);
        draw(COVER, pose, buffers, -169 * open);
        draw(FIRST, pose, buffers, -163 * first);
        draw(SECOND, pose, buffers, -157 * second);
        buffers.endBatch();
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    private static void draw(ResourceLocation model, PoseStack pose, MultiBufferSource buffers, float angle) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(3.35 / 16, 0, 9.18 / 16);
        pose.mulPose(Vector3f.YP.rotationDegrees(angle));
        pose.translate(-3.35 / 16, 0, -9.18 / 16);
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS)),
                null, mc.getModelManager().getModel(model), 1, 1, 1, 0xF000F0,
                OverlayTexture.NO_OVERLAY, EmptyModelData.INSTANCE);
        pose.popPose();
    }
}
