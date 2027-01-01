package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.CatalystItem;
import com.frostfirebloom.manaessencebridge.EssenceTier;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

import java.util.EnumMap;
import java.util.Map;

/** The six models share a clock, including JEI and inventory renders. */
public final class CatalystRenderer extends ItemStackTileEntityRenderer {
    private enum Part { FRAME, CORE, LEFT, RIGHT, ORBIT, SPARKS, STORM }

    private static final Map<EssenceTier, Map<Part, ResourceLocation>> MODELS = new EnumMap<>(EssenceTier.class);

    public static void registerModels(ModelRegistryEvent event) {
        for (EssenceTier tier : EssenceTier.values()) {
            Map<Part, ResourceLocation> parts = new EnumMap<>(Part.class);
            MODELS.put(tier, parts);
            for (Part part : Part.values()) {
                if (!hasPart(tier, part)) continue;
                String path = "item/" + tier.getCatalystRegistryName() + "_" + part.name().toLowerCase(java.util.Locale.ROOT);
                ResourceLocation id = new ResourceLocation(ManaEssenceBridge.MODID, path);
                ModelLoader.addSpecialModel(id);
                parts.put(part, id);
            }
        }
    }

    private static boolean hasPart(EssenceTier tier, Part part) {
        switch (part) {
            case LEFT:
            case RIGHT:
                return tier == EssenceTier.PRUDENTIUM || tier == EssenceTier.TERTIUM || tier == EssenceTier.SUPREMIUM;
            case ORBIT:
                return tier.getLevel() >= EssenceTier.TERTIUM.getLevel();
            case STORM:
                return tier == EssenceTier.INSANIUM;
            default:
                return true;
        }
    }

    @Override
    public void func_239207_a_(ItemStack stack, TransformType view, MatrixStack matrix,
                               IRenderTypeBuffer buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof CatalystItem)) return;
        EssenceTier tier = ((CatalystItem) stack.getItem()).getTier();
        Map<Part, ResourceLocation> parts = MODELS.get(tier);
        if (parts == null) return;
        Minecraft mc = Minecraft.getInstance();
        double ticks = mc.world == null ? Util.milliTime() / 50.0
                : mc.world.getGameTime() + (double) mc.getRenderPartialTicks();
        float angle = (float) ((ticks % 160) * 2.25);
        float wave = (float) Math.sin(Math.toRadians(angle * 2));
        for (Map.Entry<Part, ResourceLocation> entry : parts.entrySet()) {
            Part part = entry.getKey();
            if (part == Part.STORM && !flash(ticks)) continue;
            matrix.push();
            matrix.translate(.5, .5, .5);
            switch (part) {
                case CORE:
                    matrix.translate(0, .34 * wave / 16, 0);
                    matrix.rotate(Vector3f.YP.rotationDegrees(angle * (tier == EssenceTier.INSANIUM ? 2 : 1)));
                    break;
                case LEFT:
                case RIGHT:
                    float sway = tier == EssenceTier.TERTIUM ? 6 : 4;
                    matrix.rotate(Vector3f.ZP.rotationDegrees((part == Part.LEFT ? sway : -sway) * wave));
                    break;
                case ORBIT:
                    if (tier == EssenceTier.TERTIUM) {
                        matrix.rotate(Vector3f.XP.rotationDegrees(13 * wave));
                        matrix.rotate(Vector3f.YP.rotationDegrees(2 * angle));
                    } else {
                        matrix.rotate(Vector3f.ZP.rotationDegrees(tier == EssenceTier.SUPREMIUM ? -angle : angle));
                    }
                    break;
                case SPARKS:
                    if (tier == EssenceTier.TERTIUM) {
                        matrix.translate(.22 * wave / 16, .51 * Math.sin(Math.toRadians(angle * 4)) / 16, 0);
                    } else if (tier == EssenceTier.IMPERIUM) {
                        matrix.rotate(Vector3f.ZP.rotationDegrees(-2 * angle));
                    } else {
                        matrix.rotate(Vector3f.YP.rotationDegrees(-angle * (tier == EssenceTier.INSANIUM ? 3 : 2)));
                    }
                    break;
                case STORM:
                    matrix.rotate(Vector3f.ZP.rotationDegrees(-2 * angle));
                    break;
                default:
                    break;
            }
            matrix.translate(-.5, -.5, -.5);
            int brightness = part == Part.CORE || part == Part.SPARKS || part == Part.STORM ? 0xF000F0 : light;
            mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(matrix.getLast(),
                    buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE)),
                    null, mc.getModelManager().getModel(entry.getValue()), 1, 1, 1, brightness, overlay,
                    EmptyModelData.INSTANCE);
            matrix.pop();
        }
    }

    private static boolean flash(double ticks) {
        double phase = ticks % 40;
        return phase >= 1.25 && phase < 3.75 || phase >= 6.25 && phase < 8.75 || phase >= 23.75 && phase < 26.25;
    }
}
