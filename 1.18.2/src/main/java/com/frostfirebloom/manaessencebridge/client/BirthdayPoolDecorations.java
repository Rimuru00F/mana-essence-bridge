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

import static com.frostfirebloom.manaessencebridge.client.SeasonalPoolRenderer.draw;

/** October 17. All parts are cosmetic, including the candles and miniature cake. */
final class BirthdayPoolDecorations {
    private static final int FULL = 0xF000F0;
    private static final ResourceLocation RIM = part("rim");
    private static final ResourceLocation CONFETTI = part("confetti");
    private static final ResourceLocation CANDLES = part("candles");
    private static final ResourceLocation FIRE = part("fire");
    private static final ResourceLocation PEARLS = part("pearls");
    private static final ResourceLocation SPOOLS = part("spools");
    private static final ResourceLocation PINK = part("balloon0");
    private static final ResourceLocation TEAL = part("balloon1");
    private static final ResourceLocation BURST = part("burst");
    private static final ResourceLocation CAKE = part("cake");
    private static final ResourceLocation TOP_FIRE = part("topfire");
    private static final ResourceLocation DATE = part("date");

    private BirthdayPoolDecorations() {}

    private static ResourceLocation part(String id) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/birthday_pool_" + id);
    }

    static void registerModels(ModelRegistryEvent event) {
        for (ResourceLocation part : new ResourceLocation[]{RIM, CONFETTI, CANDLES, FIRE, PEARLS,
                SPOOLS, PINK, TEAL, BURST, CAKE, TOP_FIRE, DATE}) {
            ForgeModelBakery.addSpecialModel(part);
        }
    }

    static void render(PoseStack ms, VertexConsumer out, int tier, float phase, int light,
                       float fill, boolean full, boolean close) {
        float angle = phase * 57.29578F;
        float bob = Mth.sin(phase * 3);
        float power = .55F + .45F * fill;
        draw(ms, out, RIM, light, 0, 0, 1);
        if (tier >= 1 && close) draw(ms, out, CONFETTI, FULL, .83F * bob, angle, 1);
        if (tier >= 2) {
            draw(ms, out, CANDLES, light, 0, 0, 1);
            float flicker = Mth.sin(phase * 10);
            draw(ms, out, FIRE, FULL, .11F * flicker, 0, 1, power * (.92F + .08F * flicker));
        }
        if (tier >= 3) {
            float twinkle = .78F + .22F * Mth.sin(phase * 6);
            draw(ms, out, PEARLS, FULL, 0, 0, 1, power * twinkle);
        }
        if (tier >= 4) {
            draw(ms, out, SPOOLS, light, 0, 0, 1);
            balloon(ms, out, PINK, light, phase * 2);
            balloon(ms, out, TEAL, light, phase * 2 + 2.2F);
        }
        if (tier >= 5 && close) {
            // A four-second loop. Expand sparks outwards, then dim before restarting.
            float cycle = phase / (float) Math.PI;
            float t = cycle - Mth.floor(cycle);
            if (t < .75F) {
                float remaining = 1 - t / .75F;
                float radius = .38F + .72F * (1 - remaining * remaining * remaining);
                draw(ms, out, BURST, FULL, 2.65F * Mth.sin(t * (float) Math.PI),
                        -angle, radius, .8F + .2F * remaining);
            }
        }
        if (tier >= 6) {
            draw(ms, out, CAKE, light, .56F * bob, angle, 1);
            draw(ms, out, TOP_FIRE, FULL, .56F * bob, angle, 1, power);
        }
        if (full) {
            // Keep both digits readable from above and from either side of the pool.
            Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
            ms.pushPose();
            ms.translate(.5, ((tier >= 6 ? 19 : 13) + .56F * bob) / 16, .5);
            ms.mulPose(Vector3f.YP.rotationDegrees(-camera.getYRot()));
            ms.mulPose(Vector3f.XP.rotationDegrees(camera.getXRot()));
            ms.translate(-.5, -13F / 16, -.5);
            draw(ms, out, DATE, FULL, 0, 0, 1);
            ms.popPose();
        }
    }

    private static void balloon(PoseStack ms, VertexConsumer out, ResourceLocation id, int light, float phase) {
        // Keep the lower end of the moving string inside the spool.
        draw(ms, out, id, light, .40F * Mth.sin(phase), 0, 1);
    }
}
