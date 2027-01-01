package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.CakeDay;
import com.frostfirebloom.manaessencebridge.EssenceCondenserBlockEntity;
import com.frostfirebloom.manaessencebridge.ManaEssenceBridge;
import com.frostfirebloom.manaessencebridge.ModItems;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.data.EmptyModelData;

/** The pedestal is part of the chunk. Only its luminous and moving parts need a per-frame draw. */
public class CondenserRenderer extends TileEntityRenderer<EssenceCondenserBlockEntity> {
    private static final ResourceLocation PIPES = part("pipes");
    private static final ResourceLocation HALO = part("halo");
    private static final ResourceLocation CRYSTAL = part("crystal");
    private static final int FULL_BRIGHT = 0xF000F0;

    private static ResourceLocation part(String name) {
        return new ResourceLocation(ManaEssenceBridge.MODID, "block/essence_condenser_" + name);
    }

    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.addSpecialModel(PIPES);
        ModelLoader.addSpecialModel(HALO);
        ModelLoader.addSpecialModel(CRYSTAL);
    }

    /** Праздничный тортик 17 октября; создаётся при первом показе, когда реестр уже готов. */
    private static ItemStack cake = ItemStack.EMPTY;


    public CondenserRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(EssenceCondenserBlockEntity condenser, float partialTicks, MatrixStack matrix,
                       IRenderTypeBuffer buffers, int light, int overlay) {
        World world = condenser.getWorld();
        if (world == null) return;
        float time = condenser.animationTicks(partialTicks);
        float angle = time * (360F / 160F);
        double wave = Math.sin(time * Math.PI / 40);
        float pulse = condenser.productionPulse(partialTicks);
        float glow = 0.67F + (float) wave * 0.08F + pulse * 0.25F;
        draw(PIPES, matrix, buffers, FULL_BRIGHT, overlay, glow);

        // Same pivots and periods as the two loops in the editable Blockbench file.
        float spread = 1 + (0.025F + 0.095F * pulse) * (float) (1 - Math.cos(time * Math.PI / 40)) / 2;
        matrix.push();
        matrix.translate(0.5, -0.13 * wave / 16, 0.5);
        matrix.rotate(Vector3f.YP.rotationDegrees(-angle));
        matrix.scale(spread, 1, spread);
        matrix.translate(-0.5, 0, -0.5);
        draw(HALO, matrix, buffers, FULL_BRIGHT, overlay, 1);
        matrix.pop();

        matrix.push();
        matrix.translate(0.5, (0.38 + 0.08 * pulse) * wave / 16, 0.5);
        matrix.rotate(Vector3f.YP.rotationDegrees(angle));
        matrix.translate(-0.5, 0, -0.5);
        draw(CRYSTAL, matrix, buffers, FULL_BRIGHT, overlay, 1);
        matrix.pop();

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
        matrix.push();
        matrix.translate(0.5, 1.26 + Math.sin(itemTime / 10.0) * 0.05, 0.5);
        matrix.rotate(Vector3f.YP.rotationDegrees((float) (itemTime * 2 % 360)));
        matrix.scale(0.6F, 0.6F, 0.6F);
        int above = WorldRenderer.getCombinedLight(world, condenser.getPos().up());
        Minecraft.getInstance().getItemRenderer().renderItem(stack, ItemCameraTransforms.TransformType.FIXED, above,
                OverlayTexture.NO_OVERLAY, matrix, buffers);
        matrix.pop();
    }

    private static void draw(ResourceLocation part, MatrixStack matrix, IRenderTypeBuffer buffers,
                             int light, int overlay, float brightness) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRendererDispatcher().getBlockModelRenderer().renderModel(matrix.getLast(),
                buffers.getBuffer(RenderType.getEntitySolid(AtlasTexture.LOCATION_BLOCKS_TEXTURE)),
                null, mc.getModelManager().getModel(part), brightness, brightness, brightness,
                light, overlay, EmptyModelData.INSTANCE);
    }
}
