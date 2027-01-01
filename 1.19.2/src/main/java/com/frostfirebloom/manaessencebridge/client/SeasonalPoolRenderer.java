package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.BridgeConfig;
import com.frostfirebloom.manaessencebridge.CakeDay;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.frostfirebloom.manaessencebridge.SnowGlobeEvents;
import com.frostfirebloom.manaessencebridge.SnowGlobeRules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import vazkii.botania.common.block.block_entity.mana.ManaPoolBlockEntity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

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

    private final List<ManaPoolBlockEntity> nearby = new ArrayList<>();
    private final MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(new BufferBuilder(4096));
    private final MultiBufferSource.BufferSource effects = MultiBufferSource.immediate(new BufferBuilder(2048));
    private final RandomSource random = RandomSource.create(0);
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

    public static void registerModels(RegisterAdditional event) {
        BirthdayPoolDecorations.registerModels(event);
        HalloweenPoolDecorations.registerModels(event);
        for (ResourceLocation id : new ResourceLocation[]{RIM, SNOW, GLINTS, FLAKE, GIFTS, AURA, STAR, KEEPER}) {
            event.register(id);
        }
        for (ResourceLocation id : BULBS) event.register(id);
    }

    @SubscribeEvent
    public void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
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
        if (mc.level == null || mc.player == null || !(birthday || christmas && BridgeConfig.christmasPools()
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
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        for (BlockEntity tile : com.frostfirebloom.manaessencebridge.NearbyPools.loaded(mc.level, mc.player.blockPosition(), 34)) {
            if (tile instanceof ManaPoolBlockEntity && !tile.isRemoved() && tile.getBlockPos().distToCenterSqr(eye.x, eye.y, eye.z) < 34 * 34) {
                nearby.add((ManaPoolBlockEntity) tile);
            }
        }
    }

    @SubscribeEvent
    public void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        if (nearby.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        PoseStack ms = event.getPoseStack();
        Frustum frustum = event.getFrustum();
        float time = mc.level.getGameTime() % 160 + event.getPartialTick();
        for (ManaPoolBlockEntity pool : nearby) {
            if (pool.isRemoved() || pool.getLevel() != mc.level) continue;
            BlockPos pos = pool.getBlockPos();
            double distance = pos.distToCenterSqr(eye.x, eye.y, eye.z);
            if (distance > 32 * 32 || !frustum.isVisible(new AABB(pos).inflate(.12, .5, .12))) continue;
            int tier = ClientPoolTiers.get(pos);
            int mana = pool.getCurrentMana();
            int cap = Math.max(1, com.frostfirebloom.manaessencebridge.PoolCapacity.maxMana(pool));
            float fill = Mth.clamp(mana / (float) cap, 0, 1);
            boolean gold = wearingGlobe && pos.distToCenterSqr(mc.player.getX(), mc.player.getY(), mc.player.getZ()) <= 64;
            float phase = (time + Math.floorMod(pos.hashCode(), 160)) * (float) Math.PI / 80;
            int light = LevelRenderer.getLightColor(mc.level, pos);
            ms.pushPose();
            ms.translate(pos.getX() - eye.x, pos.getY() - eye.y, pos.getZ() - eye.z);
            boolean close = distance < 18 * 18;
            if (halloween) {
                VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
                boolean haunted = wearingLantern && pos.distToCenterSqr(mc.player.getX(), mc.player.getY(),
                        mc.player.getZ()) <= 64;
                HalloweenPoolDecorations.render(ms, solid, tier, phase, light, fill, mana >= cap, close, haunted);
            } else if (birthday) {
                VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
                BirthdayPoolDecorations.render(ms, solid, tier, phase, light, fill, mana >= cap, close);
            } else {
                decorateChristmas(ms, tier, phase, light, fill, mana >= cap, gold, close);
            }
            ms.popPose();
        }
        buffers.endBatch();
        effects.endBatch();
    }

    private void decorateChristmas(PoseStack ms, int tier, float phase, int light, float fill, boolean full,
                          boolean gold, boolean close) {
        VertexConsumer solid = buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS));
        draw(ms, solid, RIM, light, 0, 0, 1);
        for (int i = 0; i < BULBS.length; i++) {
            int rgb = (gold ? GOLD : COLORS)[i];
            float pulse = tier >= 3 || gold ? .83F + .17F * Mth.sin(phase * 6 + i * 1.570796F) : 1;
            float power = (.38F + .62F * fill) * pulse;
            Minecraft mc = Minecraft.getInstance();
            mc.getBlockRenderer().getModelRenderer().renderModel(ms.last(), solid, null,
                    mc.getModelManager().getModel(BULBS[i]), power * (rgb >> 16) / 255,
                    power * (rgb >> 8 & 255) / 255, power * (rgb & 255) / 255, tier >= 2 || gold ? FULL : light,
                    OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        }
        float lift = .52F * Mth.sin(phase * 3);
        float angle = phase * 57.29578F;
        if (tier >= 4) draw(ms, solid, GIFTS, light, 0, 0, 1);
        if (tier >= 6) draw(ms, solid, KEEPER, light, lift, angle, 1);
        if (full) draw(ms, solid, STAR, FULL, lift + (tier >= 6 ? 7.87F : 0), angle * 2, tier >= 6 ? .74F : 1);
        if (!close) return;
        if (tier >= 2) draw(ms, solid, GLINTS, FULL, 0, 0, 1);
        if (tier >= 1) draw(ms, solid, SNOW, FULL, lift * 1.5F, angle, 1);
        float opacity = Mth.sin(phase);
        if (fill > 0 && opacity > 0) {
            // Match Botania's surface at y = .07 + .4 * fill, with a small depth offset.
            translucent(ms, FLAKE, 1.19F + 6.4F * fill, angle * .5F, opacity * .87F);
        }
        if (tier >= 5) translucent(ms, AURA, .35F * Mth.sin(phase * 2), -angle, .77F + .21F * Mth.sin(phase * 3));
    }

    static void draw(PoseStack ms, VertexConsumer out, ResourceLocation part, int light,
                             float lift, float yaw, float scale) {
        draw(ms, out, part, light, lift, yaw, scale, 1);
    }

    static void draw(PoseStack ms, VertexConsumer out, ResourceLocation part, int light,
                     float lift, float yaw, float scale, float brightness) {
        draw(ms, out, part, light, lift, yaw, scale, brightness, false);
    }

    static void draw(PoseStack ms, VertexConsumer out, ResourceLocation part, int light,
                     float lift, float yaw, float scale, float brightness, boolean green) {
        ms.pushPose();
        ms.translate(.5, (13 + lift) / 16, .5);
        if (yaw != 0) ms.mulPose(Vector3f.YP.rotationDegrees(yaw));
        if (scale != 1) ms.scale(scale, scale, scale);
        ms.translate(-.5, -13F / 16, -.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(ms.last(), out, null,
                mc.getModelManager().getModel(part), green ? .12F * brightness : brightness, brightness, brightness, light,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        ms.popPose();
    }

    private void translucent(PoseStack ms, ResourceLocation part, float lift, float yaw, float alpha) {
        VertexConsumer out = effects.getBuffer(RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS));
        ms.pushPose();
        ms.translate(.5, lift / 16, .5);
        ms.mulPose(Vector3f.YP.rotationDegrees(yaw));
        ms.translate(-.5, 0, -.5);
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(part);
        for (BakedQuad quad : model.getQuads(null, null, random, ModelData.EMPTY, null)) {
            out.putBulkData(ms.last(), quad, 1, 1, 1, alpha, FULL, OverlayTexture.NO_OVERLAY, true);
        }
        ms.popPose();
    }
}
