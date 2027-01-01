package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.BridgeConfig;
import com.frostfirebloom.manaessencebridge.EssenceTier;
import com.frostfirebloom.manaessencebridge.ExpanderCrystalBlockEntity;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.frostfirebloom.manaessencebridge.ModBlocks;
import com.frostfirebloom.manaessencebridge.PoolCapacity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import com.mojang.math.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.client.model.data.EmptyModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.WorldEvent;
import vazkii.botania.api.mana.IManaPool;

import java.util.HashMap;
import java.util.Map;

/** The stone base is baked into the chunk. Nearby prisms retain their resting angle. */
public final class ExpanderRenderer implements BlockEntityRenderer<ExpanderCrystalBlockEntity> {
    private static final ResourceLocation ORBIT = part("orbit");
    private static final ResourceLocation BELT = part("belt");
    private static final ResourceLocation CRYSTAL = part("crystal");
    private static final ResourceLocation PULSE = part("pulse");
    private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(
            ManaEssenceBridge.MODID, "textures/misc/expander_glow.png"));
    private static final MultiBufferSource.BufferSource HALOS = MultiBufferSource.immediate(new BufferBuilder(1024));
    private static final int BRIGHT = 0xF000F0;
    private static final Direction[] FORWARD = {Direction.EAST, Direction.SOUTH, Direction.UP};
    private static final Map<BlockPos, Link> LINKS = new HashMap<>();

    public ExpanderRenderer(Context dispatcher) {
    }

    private static ResourceLocation part(String part) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/expander_crystal_" + part);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ForgeModelBakery.addSpecialModel(ORBIT);
        ForgeModelBakery.addSpecialModel(BELT);
        ForgeModelBakery.addSpecialModel(CRYSTAL);
        ForgeModelBakery.addSpecialModel(PULSE);
    }

    private static final class Link {
        int distance;
        int level;
        int power;
        int previous;
        float phase;
        float targetFill;
        float fill;
        float previousFill;
        EssenceTier color;

        void connect(int depth, int tier, float fraction) {
            if (level == 0 || depth < distance || (depth == distance &&
                    (tier > level || tier == level && fraction > targetFill))) {
                level = tier;
                distance = depth;
                targetFill = fraction;
            }
        }

        void tick() {
            previous = power;
            previousFill = fill;
            fill = Mth.lerp(.23F, fill, level > 0 ? targetFill : 0);
            if (level > 0) {
                if (color == null || color.getLevel() != level) color = EssenceTier.byLevel(level);
                power = Math.min(20, power + 1);
            } else {
                power = Math.max(0, power - 1);
            }
            phase = (phase + previous / 20F) % 240;
        }
    }

    public static void onUnload(WorldEvent.Unload event) {
        if (event.getWorld().isClientSide()) LINKS.clear();
    }

    // The solid prism is batched by Minecraft. Blend all halos after the opaque geometry.
    public static void finishHalos(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        HALOS.endBatch();
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel world = mc.level;
        if (world == null || mc.player == null || mc.isPaused()) return;
        // One traversal per nearby upgraded pool, never per visible block or per frame.
        if (world.getGameTime() % 5 == 0) {
            BlockPos player = mc.player.blockPosition();
            LINKS.keySet().removeIf(pos -> !world.hasChunkAt(pos)
                    || pos.distSqr(player) > 68 * 68
                    || world.getBlockState(pos).getBlock() != ModBlocks.EXPANDER_CRYSTAL.get());
            LINKS.values().forEach(link -> link.level = 0);
            int max = BridgeConfig.expanderMaxCrystals();
            double range = 68 + max;
            ClientPoolTiers.forEachTier((pool, tier) -> {
                if (pool.distSqr(player) > range * range || !world.hasChunkAt(pool)) return;
                BlockEntity tile = world.getBlockEntity(pool);
                if (!(tile instanceof IManaPool)) return;
                // maxMana can serialize the pool. Read it only once, and only for a visible chain.
                PoolCapacity.visitCrystals(world, pool, max, new java.util.function.BiConsumer<BlockPos, Integer>() {
                    private float fraction = -1;

                    @Override
                    public void accept(BlockPos pos, Integer depth) {
                        if (pos.distSqr(player) > 68 * 68) return;
                        if (fraction < 0) {
                            int capacity = PoolCapacity.maxMana(tile);
                            fraction = capacity <= 0 ? 0 : Mth.clamp(
                                    ((IManaPool) tile).getCurrentMana() / (float) capacity, 0F, 1F);
                        }
                        LINKS.computeIfAbsent(pos, key -> new Link()).connect(depth, tier, fraction);
                    }
                });
            });
        }
        LINKS.values().forEach(Link::tick);
    }

    @Override
    public void render(ExpanderCrystalBlockEntity entity, float partial, PoseStack matrix,
                       MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = entity.getBlockPos();
        Link link = LINKS.get(pos);
        float power = link == null ? 0 : Mth.lerp(partial, link.previous, link.power) / 20F;
        float lift = power * power * (3 - 2 * power);
        float fill = link == null ? 0 : Mth.lerp(partial, link.previousFill, link.fill);
        float brightness = Mth.lerp(lift, 1F, .46F + .54F * fill);
        float time = link == null ? 0 : link.phase + partial * link.power / 20F;
        float wave = Mth.sin(time * (float) Math.PI / 30);
        EssenceTier tier = link == null ? null : link.color;
        float r = Mth.lerp(lift, .39F, tier == null ? 0 : .17F + .83F * tier.particleRed());
        float g = Mth.lerp(lift, .49F, tier == null ? 0 : .17F + .83F * tier.particleGreen());
        float b = Mth.lerp(lift, .62F, tier == null ? 0 : .17F + .83F * tier.particleBlue());

        matrix.pushPose();
        matrix.translate(.5, 9 / 16D, .5);
        matrix.mulPose(Vector3f.YP.rotationDegrees(-1.5F * time));
        matrix.mulPose(Vector3f.XP.rotationDegrees(-180F / 7 * (1 - lift)));
        matrix.translate(-.5, -9 / 16D, -.5);
        draw(ORBIT, matrix, buffers, light, overlay, 1, 1, 1);
        matrix.popPose();

        matrix.pushPose();
        matrix.translate(.5, (-.72 * (1 - lift) + .18 * wave * lift) / 16, .5);
        matrix.mulPose(Vector3f.YP.rotationDegrees(3 * time));
        matrix.translate(-.5, 0, -.5);
        draw(BELT, matrix, buffers, light, overlay, 1, 1, 1);
        matrix.popPose();

        double offset = (-1.7 * (1 - lift) + .49 * wave * lift) / 16;
        matrix.pushPose();
        matrix.translate(.5, offset, .5);
        matrix.mulPose(Vector3f.YP.rotationDegrees(3 * time));
        matrix.translate(-.5, 0, -.5);
        draw(CRYSTAL, matrix, buffers, BRIGHT, overlay, r * brightness, g * brightness, b * brightness);
        matrix.popPose();

        float glow = fill * lift;
        if (glow > .005F) {
            matrix.pushPose();
            matrix.translate(.5, .625 + offset, .5);
            matrix.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            matrix.mulPose(Vector3f.YP.rotationDegrees(180));
            matrix.translate(0, 0, .205);
            float radius = .36F + .17F * glow;
            float intensity = .65F * glow;
            VertexConsumer halo = HALOS.getBuffer(GLOW);
            for (int i = 0; i < 4; i++) {
                int u = i == 1 || i == 2 ? 1 : 0;
                int v = i < 2 ? 0 : 1;
                halo.vertex(matrix.last().pose(), (2 * u - 1) * radius, (2 * v - 1) * radius, 0)
                        .color(r * intensity, g * intensity, b * intensity, 1F).uv(u, v)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(BRIGHT).normal(0, 0, 1).endVertex();
            }
            matrix.popPose();
        }

        if (link == null || link.level == 0 || power < .9F) return;
        for (Direction dir : FORWARD) {
            Link neighbor = LINKS.get(pos.relative(dir));
            if (neighbor == null || neighbor.level == 0 || neighbor.power < 18) continue;
            // One emitter per undirected edge. A bright head followed by four smaller sparks.
            float step = ((time + dir.ordinal() * 7) % 40) / 25;
            for (int i = 0; i < 5; i++) {
                float t = step - i * .074F;
                if (t <= 0 || t >= 1) continue;
                double arc = Math.sin(Math.PI * t);
                double along = neighbor.distance < link.distance ? 1 - t : t;
                boolean up = dir == Direction.UP;
                matrix.pushPose();
                matrix.translate(.5 + dir.getStepX() * along + (up ? arc * .35 : 0),
                        .58 + dir.getStepY() * along + (up ? 0 : arc * .32),
                        .5 + dir.getStepZ() * along);
                float size = 1.62F - .28F * i;
                matrix.scale(size, size, size);
                matrix.translate(-.5, -.5, -.5);
                float white = .74F - i * .16F;
                draw(PULSE, matrix, buffers, BRIGHT, overlay,
                        Mth.lerp(white, r, 1), Mth.lerp(white, g, 1), Mth.lerp(white, b, 1));
                matrix.popPose();
            }
        }
    }

    private static void draw(ResourceLocation part, PoseStack matrix, MultiBufferSource buffers,
                             int light, int overlay, float r, float g, float b) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(matrix.last(),
                buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS)),
                null, mc.getModelManager().getModel(part), r, g, b, light, overlay, EmptyModelData.INSTANCE);
    }
}
