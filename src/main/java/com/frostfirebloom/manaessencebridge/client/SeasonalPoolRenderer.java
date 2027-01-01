package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.BridgeConfig;
import com.frostfirebloom.manaessencebridge.CakeDay;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.frostfirebloom.manaessencebridge.SnowGlobeEvents;
import com.frostfirebloom.manaessencebridge.SnowGlobeRules;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import vazkii.botania.common.block.tile.mana.TilePool;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Holiday overlay only. Botania still renders the pool, its contents and any catalyst below it. */
public final class SeasonalPoolRenderer {
    private static final int FULL = 0xF000F0;
    private static final int[] COLORS = {0xFF354C, 0xFFCE36, 0x49D9FF, 0x51FF86};
    private static final int[] GOLD = {0xFFA21F, 0xFFE345, 0xFFF7A3, 0xFFBE36};
    private static final ResourceLocation RIM = part("rim");
    private static final ResourceLocation SNOW = part("snow");
    private static final ResourceLocation GLINTS = part("glints");
    private static final ResourceLocation FLAKE = part("flake");
    private static final ResourceLocation GIFTS = part("gifts");
    private static final ResourceLocation AURA = part("aura");
    private static final ResourceLocation STAR = part("star");
    private static final ResourceLocation KEEPER = part("keeper");
    private static final ResourceLocation[] BULBS = {part("bulbs0"), part("bulbs1"), part("bulbs2"), part("bulbs3")};

    private final List<TilePool> nearby = new ArrayList<>();
    private final IRenderTypeBuffer.Impl buffers = IRenderTypeBuffer.getImpl(new BufferBuilder(4096));
    private final IRenderTypeBuffer.Impl effects = IRenderTypeBuffer.getImpl(new BufferBuilder(2048));
    private final Random random = new Random(0);
    private long checkedMinute = -1;
    private boolean christmas;
    private boolean birthday;
    private boolean halloween;
    private boolean wearingGlobe;
    private boolean wearingLantern;
    private int refresh;

    private static ResourceLocation part(String id) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/christmas_pool_" + id);
    }

    public static void registerModels(ModelRegistryEvent event) {
        BirthdayPoolDecorations.registerModels();
        HalloweenPoolDecorations.registerModels();
        for (ResourceLocation id : new ResourceLocation[]{RIM, SNOW, GLINTS, FLAKE, GIFTS, AURA, STAR, KEEPER}) {
            ModelLoader.addSpecialModel(id);
        }
        for (ResourceLocation id : BULBS) ModelLoader.addSpecialModel(id);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote()) {
            nearby.clear();
            refresh = 0;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        long minute = System.currentTimeMillis() / 60000;
        if (minute != checkedMinute) {
            checkedMinute = minute;
            christmas = SnowGlobeRules.isChristmas();
            halloween = HalloweenPoolDecorations.isHalloween(LocalDate.now());
        }
        birthday = CakeDay.isToday() && BridgeConfig.birthdayPools();
        if (mc.world == null || mc.player == null || !(birthday || christmas && BridgeConfig.christmasPools()
                || halloween && BridgeConfig.halloweenPools())) {
            nearby.clear();
            refresh = 0;
            return;
        }
        if (--refresh > 0) return;
        refresh = 10;
        nearby.clear();
        wearingGlobe = christmas && !SnowGlobeEvents.equipped(mc.player).isEmpty();
        wearingLantern = halloween && !com.frostfirebloom.manaessencebridge.SoulLanternItem.equipped(mc.player).isEmpty();
        Vector3d eye = mc.gameRenderer.getActiveRenderInfo().getProjectedView();
        for (TileEntity tile : mc.world.loadedTileEntityList) {
            if (tile instanceof TilePool && !tile.isRemoved() && tile.getPos().distanceSq(eye.x, eye.y, eye.z, true) < 34 * 34) {
                nearby.add((TilePool) tile);
            }
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        if (nearby.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.world == null || mc.player == null) return;
        Vector3d eye = mc.gameRenderer.getActiveRenderInfo().getProjectedView();
        MatrixStack ms = event.getMatrixStack();
        ClippingHelper frustum = new ClippingHelper(ms.getLast().getMatrix(), event.getProjectionMatrix());
        frustum.setCameraPosition(eye.x, eye.y, eye.z);
        float time = mc.world.getGameTime() % 160 + event.getPartialTicks();
        for (TilePool pool : nearby) {
            if (pool.isRemoved() || pool.getWorld() != mc.world) continue;
            BlockPos pos = pool.getPos();
            double distance = pos.distanceSq(eye.x, eye.y, eye.z, true);
            if (distance > 32 * 32 || !frustum.isBoundingBoxInFrustum(new AxisAlignedBB(pos).grow(.12, .5, .12))) continue;
            int tier = ClientPoolTiers.get(pos);
            int mana = pool.getCurrentMana();
            int cap = pool.manaCap > 0 ? pool.manaCap : TilePool.MAX_MANA;
            float fill = MathHelper.clamp(mana / (float) cap, 0, 1);
            boolean gold = wearingGlobe && pos.distanceSq(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ(), true) <= 64;
            float phase = (time + Math.floorMod(pos.hashCode(), 160)) * (float) Math.PI / 80;
            int light = WorldRenderer.getCombinedLight(mc.world, pos);
            ms.push();
            ms.translate(pos.getX() - eye.x, pos.getY() - eye.y, pos.getZ() - eye.z);
            boolean close = distance < 18 * 18;
            if (halloween) {
                IVertexBuilder solid = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
                boolean haunted = wearingLantern && pos.distanceSq(mc.player.getPosX(), mc.player.getPosY(),
                        mc.player.getPosZ(), true) <= 64;
                HalloweenPoolDecorations.render(ms, solid, tier, phase, light, fill, mana >= cap, close, haunted);
            } else if (birthday) {
                IVertexBuilder solid = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
                BirthdayPoolDecorations.render(ms, solid, tier, phase, light, fill, mana >= cap, close);
            } else {
                decorateChristmas(ms, tier, phase, light, fill, mana >= cap, gold, close);
            }
            ms.pop();
        }
        buffers.finish();
        effects.finish();
    }

    private void decorateChristmas(MatrixStack ms, int tier, float phase, int light, float fill, boolean full,
                          boolean gold, boolean close) {
        IVertexBuilder solid = buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        draw(ms, solid, RIM, light, 0, 0, 1);
        for (int i = 0; i < BULBS.length; i++) {
            int rgb = (gold ? GOLD : COLORS)[i];
            float pulse = tier >= 3 || gold ? .83F + .17F * MathHelper.sin(phase * 6 + i * 1.570796F) : 1;
            float power = (.38F + .62F * fill) * pulse;
            Minecraft mc = Minecraft.getInstance();
            mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), solid, null,
                    mc.getModelManager().getModel(BULBS[i]), power * (rgb >> 16) / 255,
                    power * (rgb >> 8 & 255) / 255, power * (rgb & 255) / 255, tier >= 2 || gold ? FULL : light,
                    OverlayTexture.NO_OVERLAY, EmptyModelData.INSTANCE);
        }
        float lift = .52F * MathHelper.sin(phase * 3);
        float angle = phase * 57.29578F;
        if (tier >= 4) draw(ms, solid, GIFTS, light, 0, 0, 1);
        if (tier >= 6) draw(ms, solid, KEEPER, light, lift, angle, 1);
        if (full) draw(ms, solid, STAR, FULL, lift + (tier >= 6 ? 7.87F : 0), angle * 2, tier >= 6 ? .74F : 1);
        if (!close) return;
        if (tier >= 2) draw(ms, solid, GLINTS, FULL, 0, 0, 1);
        if (tier >= 1) draw(ms, solid, SNOW, FULL, lift * 1.5F, angle, 1);
        float opacity = MathHelper.sin(phase);
        if (fill > 0 && opacity > 0) {
            // Match Botania's surface at y = .07 + .4 * fill, with a small depth offset.
            translucent(ms, FLAKE, 1.19F + 6.4F * fill, angle * .5F, opacity * .87F);
        }
        if (tier >= 5) translucent(ms, AURA, .35F * MathHelper.sin(phase * 2), -angle, .77F + .21F * MathHelper.sin(phase * 3));
    }

    static void draw(MatrixStack ms, IVertexBuilder out, ResourceLocation part, int light,
                             float lift, float yaw, float scale) {
        draw(ms, out, part, light, lift, yaw, scale, 1);
    }

    static void draw(MatrixStack ms, IVertexBuilder out, ResourceLocation part, int light,
                     float lift, float yaw, float scale, float brightness) {
        draw(ms, out, part, light, lift, yaw, scale, brightness, false);
    }

    static void draw(MatrixStack ms, IVertexBuilder out, ResourceLocation part, int light,
                     float lift, float yaw, float scale, float brightness, boolean green) {
        ms.push();
        ms.translate(.5, (13 + lift) / 16, .5);
        if (yaw != 0) ms.rotate(Vector3f.YP.rotationDegrees(yaw));
        if (scale != 1) ms.scale(scale, scale, scale);
        ms.translate(-.5, -13F / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(ms.getLast(), out, null,
                mc.getModelManager().getModel(part), green ? .12F * brightness : brightness, brightness, brightness, light,
                OverlayTexture.NO_OVERLAY, EmptyModelData.INSTANCE);
        ms.pop();
    }

    private void translucent(MatrixStack ms, ResourceLocation part, float lift, float yaw, float alpha) {
        IVertexBuilder out = effects.getBuffer(RenderType.getEntityTranslucentCull(AtlasTexture.LOCATION_BLOCKS_TEXTURE));
        ms.push();
        ms.translate(.5, lift / 16, .5);
        ms.rotate(Vector3f.YP.rotationDegrees(yaw));
        ms.translate(-.5, 0, -.5);
        IBakedModel model = Minecraft.getInstance().getModelManager().getModel(part);
        for (BakedQuad quad : model.getQuads(null, null, random, EmptyModelData.INSTANCE)) {
            out.addVertexData(ms.getLast(), quad, 1, 1, 1, alpha, FULL, OverlayTexture.NO_OVERLAY);
        }
        ms.pop();
    }
}
