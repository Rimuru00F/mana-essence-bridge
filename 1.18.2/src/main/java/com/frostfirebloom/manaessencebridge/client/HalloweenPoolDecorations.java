package com.frostfirebloom.manaessencebridge.client;

import net.minecraftforge.client.event.ModelRegistryEvent;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.model.ForgeModelBakery;

import java.time.LocalDate;

import static com.frostfirebloom.manaessencebridge.client.SeasonalPoolRenderer.draw;

/** Client-only October 31 decorations. No entities, light updates or changes to pool data. */
final class HalloweenPoolDecorations {
    private static final int FULL = 0xF000F0;
    private static final ResourceLocation RIM = part("rim");
    private static final ResourceLocation GRINS = part("grins");
    private static final ResourceLocation WISPS = part("wisps");
    private static final ResourceLocation CANDLES = part("candles");
    private static final ResourceLocation FIRE = part("fire");
    private static final ResourceLocation PUMPKINS = part("pumpkins");
    private static final ResourceLocation EYES = part("eyes");
    private static final ResourceLocation BAT = part("bat");
    private static final ResourceLocation LEFT = part("left");
    private static final ResourceLocation RIGHT = part("right");
    private static final ResourceLocation RUNES = part("runes");
    private static final ResourceLocation SPECTER = part("specter");
    private static final ResourceLocation HAT = part("hat");
    private static final ResourceLocation MOON = part("moon");

    private HalloweenPoolDecorations() {}

    static boolean isHalloween(LocalDate day) {
        return com.frostfirebloom.manaessencebridge.SoulLanternRules.halloween(day);
    }

    private static ResourceLocation part(String id) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/halloween_pool_" + id);
    }

    static void registerModels(ModelRegistryEvent event) {
        for (ResourceLocation id : new ResourceLocation[]{RIM, GRINS, WISPS, CANDLES, FIRE, PUMPKINS,
                EYES, BAT, LEFT, RIGHT, RUNES, SPECTER, HAT, MOON}) {
            ForgeModelBakery.addSpecialModel(id);
        }
    }

    static void render(PoseStack ms, VertexConsumer out, int tier, float phase, int light,
                       float fill, boolean full, boolean close, boolean haunted) {
        float angle = phase * 57.29578F;
        float bob = Mth.sin(phase * 3);
        float glow = .4F + .6F * fill;
        float flicker = .94F + .06F * Mth.sin(phase * 8);
        draw(ms, out, RIM, light, 0, 0, 1);
        draw(ms, out, GRINS, FULL, 0, 0, 1, glow * flicker, haunted);
        if ((tier >= 1 && close) || haunted) draw(ms, out, WISPS, FULL, .65F * bob, angle, 1, glow, haunted);
        if (tier >= 2) {
            draw(ms, out, CANDLES, light, 0, 0, 1);
            draw(ms, out, FIRE, FULL, .12F * Mth.sin(phase * 8), 0, 1, glow * flicker);
        }
        if (tier >= 3) {
            draw(ms, out, PUMPKINS, light, 0, 0, 1);
            draw(ms, out, EYES, FULL, 0, 0, 1, glow * flicker, haunted);
        }
        if (tier >= 4 && close) {
            ms.pushPose();
            ms.translate(6.42F * Mth.cos(phase) / 16, (1.8F + .79F * Mth.sin(phase * 4)) / 16,
                    6.42F * Mth.sin(phase) / 16);
            bat(ms, out, light, phase);
            ms.popPose();
        }
        if (tier >= 5 && close && fill > 0) {
            // Botania surface plus a small bias to keep the moving glyphs above the mana.
            draw(ms, out, RUNES, FULL, 1.24F + 6.4F * fill, -angle, 1, glow);
        }
        if (tier >= 6 || full) {
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            ms.pushPose();
            ms.translate(.5, (13 + .54F * bob) / 16, .5);
            ms.mulPose(Vector3f.YP.rotationDegrees(-camera.getYRot()));
            if (tier >= 6) {
                ms.pushPose();
                ms.mulPose(Vector3f.YP.rotationDegrees(24 * Mth.sin(phase * 2)));
                ms.translate(-.5, -13F / 16, -.5);
                draw(ms, out, SPECTER, FULL, 0, 0, 1);
                draw(ms, out, HAT, light, 0, 0, 1);
                ms.popPose();
            }
            if (full) {
                if (tier >= 4) ms.translate(0, 7.86F / 16, 0);
                ms.mulPose(Vector3f.XP.rotationDegrees(camera.getXRot()));
                ms.translate(-.5, -13F / 16, -.5);
                draw(ms, out, MOON, FULL, 0, 0, 1);
            }
            ms.popPose();
        }
    }

    static void bat(PoseStack ms, VertexConsumer out, int light, float phase) {
        draw(ms, out, BAT, light, 0, 0, 1);
        float flap = 37 * Mth.sin(phase * 16);
        wing(ms, out, LEFT, light, 7.38F, -flap);
        wing(ms, out, RIGHT, light, 8.62F, flap);
    }

    private static void wing(PoseStack ms, VertexConsumer out, ResourceLocation id, int light, float x, float flap) {
        ms.pushPose();
        ms.translate(x / 16, 13F / 16, .5);
        ms.mulPose(Vector3f.ZP.rotationDegrees(flap));
        ms.translate(-x / 16, -13F / 16, -.5);
        draw(ms, out, id, light, 0, 0, 1);
        ms.popPose();
    }
}
