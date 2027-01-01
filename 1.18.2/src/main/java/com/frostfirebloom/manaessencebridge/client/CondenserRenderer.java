package com.frostfirebloom.manaessencebridge.client;

import net.minecraftforge.client.event.EntityRenderersEvent;
import com.frostfirebloom.manaessencebridge.ModBlocks;

import com.frostfirebloom.manaessencebridge.CakeDay;
import com.frostfirebloom.manaessencebridge.EssenceCondenserBlockEntity;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.frostfirebloom.manaessencebridge.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import com.mojang.math.Vector3f;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.client.model.data.EmptyModelData;

/** The pedestal is part of the chunk. Only its luminous and moving parts need a per-frame draw. */
public class CondenserRenderer implements BlockEntityRenderer<EssenceCondenserBlockEntity> {
    private static final ResourceLocation PIPES = part("pipes");
    private static final ResourceLocation HALO = part("halo");
    private static final ResourceLocation CRYSTAL = part("crystal");
    private static final int FULL_BRIGHT = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/essence_condenser_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ForgeModelBakery.addSpecialModel(PIPES);
        ForgeModelBakery.addSpecialModel(HALO);
        ForgeModelBakery.addSpecialModel(CRYSTAL);
    }

    /** Праздничный тортик 17 октября; создаётся при первом показе, когда реестр уже готов. */
    private static ItemStack cake = ItemStack.EMPTY;

    public CondenserRenderer(Context dispatcher) {
    }

    @Override
    public void render(EssenceCondenserBlockEntity condenser, float partialTicks, PoseStack matrix,
                       MultiBufferSource buffers, int light, int overlay) {
        Level world = condenser.getLevel();
        if (world == null) return;
        float time = condenser.animationTicks(partialTicks);
        float angle = time * (360F / 160F);
        double wave = Math.sin(time * Math.PI / 40);
        float pulse = condenser.productionPulse(partialTicks);
        float glow = 0.67F + (float) wave * 0.08F + pulse * 0.25F;
        draw(PIPES, matrix, buffers, FULL_BRIGHT, overlay, glow);

        // Same pivots and periods as the two loops in the editable Blockbench file.
        float spread = 1 + (0.025F + 0.095F * pulse) * (float) (1 - Math.cos(time * Math.PI / 40)) / 2;
        matrix.pushPose();
        matrix.translate(0.5, -0.13 * wave / 16, 0.5);
        matrix.mulPose(Vector3f.YP.rotationDegrees(-angle));
        matrix.scale(spread, 1, spread);
        matrix.translate(-0.5, 0, -0.5);
        draw(HALO, matrix, buffers, FULL_BRIGHT, overlay, 1);
        matrix.popPose();

        matrix.pushPose();
        matrix.translate(0.5, (0.38 + 0.08 * pulse) * wave / 16, 0.5);
        matrix.mulPose(Vector3f.YP.rotationDegrees(angle));
        matrix.translate(-0.5, 0, -0.5);
        draw(CRYSTAL, matrix, buffers, FULL_BRIGHT, overlay, 1);
        matrix.popPose();

        ItemStack stack = condenser.getDisplayedStack();
        if (stack.isEmpty() && CakeDay.isToday()) {
            if (cake.isEmpty()) {
                cake = new ItemStack(ModItems.BIRTHDAY_CAKE.get());
            }
            stack = cake; // 17 октября над пустым конденсатором парит тортик
        }
        if (stack.isEmpty()) {
            return;
        }
        double itemTime = world.getGameTime() + (double) partialTicks;
        matrix.pushPose();
        matrix.translate(0.5, 1.26 + Math.sin(itemTime / 10.0) * 0.05, 0.5);
        matrix.mulPose(Vector3f.YP.rotationDegrees((float) (itemTime * 2 % 360)));
        matrix.scale(0.6F, 0.6F, 0.6F);
        int above = LevelRenderer.getLightColor(world, condenser.getBlockPos().above());
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemTransforms.TransformType.FIXED, above,
                OverlayTexture.NO_OVERLAY, matrix, buffers, 0);
        matrix.popPose();
    }

    private static void draw(ResourceLocation part, PoseStack matrix, MultiBufferSource buffers,
                             int light, int overlay, float brightness) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(matrix.last(),
                buffers.getBuffer(RenderType.entitySolid(TextureAtlas.LOCATION_BLOCKS)),
                null, mc.getModelManager().getModel(part), brightness, brightness, brightness,
                light, overlay, EmptyModelData.INSTANCE);
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.ESSENCE_CONDENSER_BE.get(), CondenserRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.EXPANDER_CRYSTAL_BE.get(), ExpanderRenderer::new);
    }
}
