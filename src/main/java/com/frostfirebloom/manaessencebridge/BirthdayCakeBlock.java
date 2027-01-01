package com.frostfirebloom.manaessencebridge;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CakeBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.World;
import vazkii.botania.client.fx.SparkleParticleData;

import java.util.Random;

/**
 * Праздничный мана-тортик блоком: ставится и съедается за 7 кусков, как
 * ванильный торт, - и так же только когда игрок голоден. Каждый кусок -
 * праздничные эффекты, мана в ближайший пул (чанк торта и соседние) и достижение
 * (см. BirthdayCakeItem.celebrate).
 */
public class BirthdayCakeBlock extends CakeBlock {

    public BirthdayCakeBlock() {
        super(AbstractBlock.Properties.from(Blocks.CAKE));
    }

    @Override
    public void animateTick(BlockState state, World world, BlockPos pos, Random random) {
        // Candle centres match the three decorated portions in the baked models.
        int left = 1 + 2 * state.get(BITES);
        for (int x = 4; x <= 12; x += 4) {
            if (x < left || random.nextBoolean()) continue;
            boolean center = x == 8;
            world.addParticle(SparkleParticleData.sparkle(.35f, .18f, .92f, 1f, 2),
                    pos.getX() + x / 16.0, pos.getY() + (center ? 15.0 : 14.1) / 16.0,
                    pos.getZ() + (center ? 9 : 7) / 16.0,
                    (random.nextDouble() - .5) * .018, .012 + random.nextDouble() * .008,
                    (random.nextDouble() - .5) * .018);
        }
    }

    @Override
    public ActionResultType onBlockActivated(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand,
                                             BlockRayTraceResult hit) {
        boolean hungry = player.canEat(false);
        ActionResultType result = super.onBlockActivated(state, world, pos, player, hand, hit);
        if (!world.isRemote && hungry && result.isSuccessOrConsume() && player instanceof ServerPlayerEntity) {
            BirthdayCakeItem.celebrate((ServerPlayerEntity) player, pos);
        }
        return result;
    }
}
