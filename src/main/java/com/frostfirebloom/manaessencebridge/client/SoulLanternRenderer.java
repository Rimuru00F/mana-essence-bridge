package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDate;

import static com.frostfirebloom.manaessencebridge.client.SeasonalPoolRenderer.draw;

public final class SoulLanternRenderer extends ItemStackTileEntityRenderer {
    private static final int FULL = 0xF000F0;
    private static final String CATEGORY = "key.categories.manaessencebridge";
    public static final KeyBinding STEP = new KeyBinding("key.manaessencebridge.step", GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyBinding STORM = new KeyBinding("key.manaessencebridge.storm", GLFW.GLFW_KEY_G, CATEGORY);
    private static final ResourceLocation SHELL = part("shell");
    private static final ResourceLocation LIGHT = part("light");
    private static final ResourceLocation FLAME = part("flame");
    private static final ResourceLocation SOULS = part("souls");
    private static final ResourceLocation GHOST = part("ghost");

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/lost_soul_lantern_" + name);
    }

    public static void setup(FMLClientSetupEvent event) {
        RenderingRegistry.registerEntityRenderingHandler(LanternSpirit.TYPE.get(), Ghost::new);
        event.enqueueWork(() -> {
            ClientRegistry.registerKeyBinding(STEP);
            ClientRegistry.registerKeyBinding(STORM);
        });
    }

    public static void registerModels(ModelRegistryEvent event) {
        for (ResourceLocation id : new ResourceLocation[]{SHELL, LIGHT, FLAME, SOULS, GHOST}) ModelLoader.addSpecialModel(id);
    }

    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean step = STEP.isPressed(), storm = STORM.isPressed();
        if ((!step && !storm) || mc.player == null || mc.currentScreen != null || mc.isGamePaused()
                || SoulLanternItem.equipped(mc.player).isEmpty()) return;
        ModNetwork.CHANNEL.sendToServer(new LanternActionPacket(storm));
    }

    private static IVertexBuilder solid(IRenderTypeBuffer buffers) {
        return buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
    }

    @Override
    public void func_239207_a_(ItemStack stack, TransformType view, MatrixStack ms,
                               IRenderTypeBuffer buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.world == null ? Util.milliTime()/50.0 : mc.world.getGameTime() + (double) mc.getRenderPartialTicks();
        float phase = (float) ((ticks % 160) * Math.PI / 80);
        float charge = SoulLanternItem.souls(stack) / 100F;
        float pulse = (float) (.91 + .09 * Math.sin(phase * 7));
        float brightness = (.39F + .61F * charge) * pulse;
        IVertexBuilder out = solid(buffers);
        ms.push();
        ms.translate(.5, .89, .5);
        // The carved face points north in the editor. GUI and handheld cameras look down -Z.
        if (view != TransformType.NONE) ms.rotate(Vector3f.YP.rotationDegrees(180));
        ms.rotate(Vector3f.ZP.rotationDegrees((float) Math.sin(phase * 2) * 4));
        ms.translate(-.5, -.89, -.5);
        draw(ms, out, SHELL, light, 0, 0, 1);
        draw(ms, out, LIGHT, FULL, 0, 0, 1, brightness);
        draw(ms, out, FLAME, FULL, (float) Math.sin(phase * 7) * .21F, 0, 1, brightness);
        if (charge > 0) draw(ms, out, SOULS, FULL, (float) Math.sin(phase * 3) * .67F, phase * 57.29578F, 1, .62F + .38F * charge);
        ms.pop();
        if (view == TransformType.NONE && ticks % 160 < 62 && SoulLanternRules.halloween(LocalDate.now())) {
            ms.push();
            ms.translate(.5 + Math.cos(phase * 3) * 2.2, 1.65 + Math.sin(phase * 4) * .5, .5 + Math.sin(phase * 3) * 2.2);
            ms.scale(1.4F, 1.4F, 1.4F);
            ms.translate(-.5, -13F / 16, -.5);
            HalloweenPoolDecorations.bat(ms, out, light, phase);
            ms.pop();
        }
    }

    private static final class Ghost extends EntityRenderer<LanternSpirit> {
        Ghost(EntityRendererManager manager) { super(manager); }

        @Override
        public ResourceLocation getEntityTexture(LanternSpirit spirit) { return AtlasTexture.LOCATION_BLOCKS_TEXTURE; }

        @Override
        public void render(LanternSpirit spirit, float yaw, float partial, MatrixStack ms, IRenderTypeBuffer buffers, int light) {
            ms.push();
            ms.translate(0, .23 + .055 * Math.sin((spirit.ticksExisted + partial) * .17), 0);
            ms.rotate(Vector3f.YP.rotationDegrees(-Minecraft.getInstance().gameRenderer.getActiveRenderInfo().getYaw()));
            ms.translate(-.5, -.5, -.5);
            draw(ms, solid(buffers), GHOST, FULL, 0, 0, 1);
            ms.pop();
        }
    }
}
