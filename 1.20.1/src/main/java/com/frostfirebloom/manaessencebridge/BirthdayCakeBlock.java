package com.frostfirebloom.manaessencebridge;

import vazkii.botania.client.fx.SparkleParticleData;
import net.minecraft.util.RandomSource;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Праздничный мана-тортик блоком: ставится и съедается за 7 кусков, как
 * ванильный торт, - и так же только когда игрок голоден. Каждый кусок -
 * праздничные эффекты, мана в ближайший пул (чанк торта и соседние) и достижение
 * (см. BirthdayCakeItem.celebrate).
 *
 * Ванильную ветку со свечами пропускаем: она превратила бы наш торт
 * в обычный ванильный торт со свечой.
 */
public class BirthdayCakeBlock extends CakeBlock {

    public BirthdayCakeBlock() {
        super(BlockBehaviour.Properties.copy(Blocks.CAKE));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (level.isClientSide) {
            if (player.canEat(false)) {
                return InteractionResult.SUCCESS;
            }
            return player.getItemInHand(hand).isEmpty() ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        boolean hungry = player.canEat(false);
        InteractionResult result = eat(level, pos, state, player);
        if (hungry && result.consumesAction() && player instanceof ServerPlayer) {
            BirthdayCakeItem.celebrate((ServerPlayer) player, pos);
        }
        return result;
    }

    @Override
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        // Candle centres match the three decorated portions in the baked models.
        int left = 1 + 2 * state.getValue(BITES);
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
}
