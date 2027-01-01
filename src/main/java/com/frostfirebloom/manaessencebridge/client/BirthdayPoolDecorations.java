package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.model.ModelLoader;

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

    static void registerModels() {
        for (ResourceLocation part : new ResourceLocation[]{RIM, CONFETTI, CANDLES, FIRE, PEARLS,
                SPOOLS, PINK, TEAL, BURST, CAKE, TOP_FIRE, DATE}) {
            ModelLoader.addSpecialModel(part);
        }
    }

    static void render(MatrixStack ms, IVertexBuilder out, int tier, float phase, int light,
                       float fill, boolean full, boolean close) {
        float angle = phase * 57.29578F;
        float bob = MathHelper.sin(phase * 3);
        float power = .55F + .45F * fill;
        draw(ms, out, RIM, light, 0, 0, 1);
        if (tier >= 1 && close) draw(ms, out, CONFETTI, FULL, .83F * bob, angle, 1);
        if (tier >= 2) {
            draw(ms, out, CANDLES, light, 0, 0, 1);
            float flicker = MathHelper.sin(phase * 10);
            draw(ms, out, FIRE, FULL, .11F * flicker, 0, 1, power * (.92F + .08F * flicker));
        }
        if (tier >= 3) {
            float twinkle = .78F + .22F * MathHelper.sin(phase * 6);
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
            float t = cycle - MathHelper.floor(cycle);
            if (t < .75F) {
                float remaining = 1 - t / .75F;
                float radius = .38F + .72F * (1 - remaining * remaining * remaining);
                draw(ms, out, BURST, FULL, 2.65F * MathHelper.sin(t * (float) Math.PI),
                        -angle, radius, .8F + .2F * remaining);
            }
        }
        if (tier >= 6) {
            draw(ms, out, CAKE, light, .56F * bob, angle, 1);
            draw(ms, out, TOP_FIRE, FULL, .56F * bob, angle, 1, power);
        }
        if (full) {
            // Keep both digits readable from above and from either side of the pool.
            ActiveRenderInfo camera = Minecraft.getInstance().gameRenderer.getActiveRenderInfo();
            ms.push();
            ms.translate(.5, ((tier >= 6 ? 19 : 13) + .56F * bob) / 16, .5);
            ms.rotate(Vector3f.YP.rotationDegrees(-camera.getYaw()));
            ms.rotate(Vector3f.XP.rotationDegrees(camera.getPitch()));
            ms.translate(-.5, -13F / 16, -.5);
            draw(ms, out, DATE, FULL, 0, 0, 1);
            ms.pop();
        }
    }

    private static void balloon(MatrixStack ms, IVertexBuilder out, ResourceLocation id, int light, float phase) {
        // Keep the lower end of the moving string inside the spool.
        draw(ms, out, id, light, .40F * MathHelper.sin(phase), 0, 1);
    }
}
