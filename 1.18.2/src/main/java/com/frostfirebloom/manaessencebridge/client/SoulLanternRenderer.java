package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.ClientRegistry;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

import java.time.LocalDate;

import static com.frostfirebloom.manaessencebridge.client.SeasonalPoolRenderer.draw;

public final class SoulLanternRenderer extends BlockEntityWithoutLevelRenderer {
    public SoulLanternRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static final int FULL = 0xF000F0;
    private static final String CATEGORY = "key.categories.manaessencebridge";
    public static final KeyMapping STEP = new KeyMapping("key.manaessencebridge.step", GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping STORM = new KeyMapping("key.manaessencebridge.storm", GLFW.GLFW_KEY_G, CATEGORY);
    private static final ResourceLocation SHELL = part("shell");
    private static final ResourceLocation LIGHT = part("light");
    private static final ResourceLocation FLAME = part("flame");
    private static final ResourceLocation SOULS = part("souls");
    private static final ResourceLocation GHOST = part("ghost");

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "item/lost_soul_lantern_" + name);
    }

    public static void entities(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LanternSpirit.TYPE.get(), Ghost::new);
    }

    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ClientRegistry.registerKeyBinding(STEP);
            ClientRegistry.registerKeyBinding(STORM);
        });
    }

    public static void registerModels(ModelRegistryEvent event) {
        for (ResourceLocation id : new ResourceLocation[]{SHELL, LIGHT, FLAME, SOULS, GHOST}) ForgeModelBakery.addSpecialModel(id);
    }

    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean step = STEP.consumeClick(), storm = STORM.consumeClick();
        if ((!step && !storm) || mc.player == null || mc.screen != null || mc.isPaused()
                || SoulLanternItem.equipped(mc.player).isEmpty()) return;
        ModNetwork.CHANNEL.sendToServer(new LanternActionPacket(storm));
    }

    private static VertexConsumer solid(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
    }

    @Override
    public void renderByItem(ItemStack stack, TransformType view, PoseStack ms,
                               MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.level == null ? Util.getMillis()/50.0 : mc.level.getGameTime() + (double) mc.getFrameTime();
        float phase = (float) ((ticks % 160) * Math.PI / 80);
        float charge = SoulLanternItem.souls(stack) / 100F;
        float pulse = (float) (.91 + .09 * Math.sin(phase * 7));
        float brightness = (.39F + .61F * charge) * pulse;
        VertexConsumer out = solid(buffers);
        ms.pushPose();
        ms.translate(.5, .89, .5);
        // The carved face points north in the editor. GUI and handheld cameras look down -Z.
        if (view != TransformType.NONE) ms.mulPose(Vector3f.YP.rotationDegrees(180));
        ms.mulPose(Vector3f.ZP.rotationDegrees((float) Math.sin(phase * 2) * 4));
        ms.translate(-.5, -.89, -.5);
        draw(ms, out, SHELL, light, 0, 0, 1);
        draw(ms, out, LIGHT, FULL, 0, 0, 1, brightness);
        draw(ms, out, FLAME, FULL, (float) Math.sin(phase * 7) * .21F, 0, 1, brightness);
        if (charge > 0) draw(ms, out, SOULS, FULL, (float) Math.sin(phase * 3) * .67F, phase * 57.29578F, 1, .62F + .38F * charge);
        ms.popPose();
        if (view == TransformType.NONE && ticks % 160 < 62 && SoulLanternRules.halloween(LocalDate.now())) {
            ms.pushPose();
            ms.translate(.5 + Math.cos(phase * 3) * 2.2, 1.65 + Math.sin(phase * 4) * .5, .5 + Math.sin(phase * 3) * 2.2);
            ms.scale(1.4F, 1.4F, 1.4F);
            ms.translate(-.5, -13F / 16, -.5);
            HalloweenPoolDecorations.bat(ms, out, light, phase);
            ms.popPose();
        }
    }

    private static final class Ghost extends EntityRenderer<LanternSpirit> {
        Ghost(Context manager) { super(manager); }

        @Override
        public ResourceLocation getTextureLocation(LanternSpirit spirit) { return TextureAtlas.LOCATION_BLOCKS; }

        @Override
        public void render(LanternSpirit spirit, float yaw, float partial, PoseStack ms, MultiBufferSource buffers, int light) {
            ms.pushPose();
            ms.translate(0, .23 + .055 * Math.sin((spirit.tickCount + partial) * .17), 0);
            ms.mulPose(Vector3f.YP.rotationDegrees(-Minecraft.getInstance().gameRenderer.getMainCamera().getYRot()));
            ms.translate(-.5, -.5, -.5);
            draw(ms, solid(buffers), GHOST, FULL, 0, 0, 1);
            ms.popPose();
        }
    }
}
