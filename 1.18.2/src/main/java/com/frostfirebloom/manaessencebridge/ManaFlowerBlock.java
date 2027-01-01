package com.frostfirebloom.manaessencebridge;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import vazkii.botania.api.subtile.TileEntitySpecialFlower;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Блок функционального цветка мода.
 *
 * Свой, на основе ванильного куста: блок цветка у Botania - внутренний класс,
 * а мы держимся публичного API. Вся логика живёт в блок-сущности - наследнике
 * TileEntityFunctionalFlower из API, которая сама находит пул, тянет из него
 * ману, привязывается Жезлом леса и слушает редстоун.
 */
public class ManaFlowerBlock extends BushBlock implements EntityBlock {

    private static final VoxelShape SHAPE = Block.box(4.8, 0, 4.8, 11.2, 12.8, 11.2);

    private final Supplier<BlockEntityType<?>> type;
    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;
    private final String[] tooltip;
    private static final net.minecraft.resources.ResourceLocation RED_STRING_RELAY =
            new net.minecraft.resources.ResourceLocation("botania", "red_string_relay");

    public ManaFlowerBlock(Supplier<BlockEntityType<?>> type, BiFunction<BlockPos, BlockState, BlockEntity> factory,
                           String... tooltip) {
        this(BlockBehaviour.Properties.of(Material.PLANT).noCollission().instabreak().sound(SoundType.GRASS), type, factory, tooltip);
    }

    /** Для парящего варианта - со своими свойствами блока. */
    protected ManaFlowerBlock(BlockBehaviour.Properties properties, Supplier<BlockEntityType<?>> type,
                              BiFunction<BlockPos, BlockState, BlockEntity> factory, String... tooltip) {
        super(properties);
        this.type = type;
        this.factory = factory;
        this.tooltip = tooltip;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        net.minecraft.world.phys.Vec3 offset = state.getOffset(level, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != this.type.get()) {
            return null;
        }
        return (l, p, s, be) -> TileEntitySpecialFlower.commonTick(l, p, s, (TileEntitySpecialFlower) be);
    }

    /** Как у цветков Botania: при посадке цветок сразу ищет ближайший пул. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof TileEntitySpecialFlower) {
            ((TileEntitySpecialFlower) be).setPlacedBy(level, pos, state, placer, stack);
        }
        if (placer instanceof net.minecraft.server.level.ServerPlayer) {
            // «Ферма на цветках»: у достижения по критерию на каждый цветок мода
            // парящий вариант засчитывается за тот же цветок
            String flower = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(this).getPath()
                    .replace("floating_", "");
            PoolThroughput.award((net.minecraft.server.level.ServerPlayer) placer, "auto_farm", flower);
            // «Садовник Botania»: по критерию на каждый из восьми цветков мода
            PoolThroughput.award((net.minecraft.server.level.ServerPlayer) placer, "gardener", flower);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        for (int i = 0; i < tooltip.length; i++) {
            lines.add(new TranslatableComponent(tooltip[i]).withStyle(i == 0 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
        }
    }

    /** Как у цветков Botania: можно сажать и на Red String Relay. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return RED_STRING_RELAY.equals(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock()))
                || super.mayPlaceOn(state, level, pos);
    }

    /** Как у цветков Botania: функциональный цветок, выключенный редстоуном, искрит. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, java.util.Random random) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof vazkii.botania.api.subtile.TileEntityFunctionalFlower) || !random.nextBoolean()) {
            return;
        }
        vazkii.botania.api.subtile.TileEntityFunctionalFlower flower = (vazkii.botania.api.subtile.TileEntityFunctionalFlower) be;
        VoxelShape shape = state.getShape(level, pos);
        if (flower.acceptsRedstone() && flower.redstoneSignal > 0 && !shape.isEmpty()) {
            net.minecraft.world.phys.AABB box = shape.bounds();
            level.addParticle(net.minecraft.core.particles.DustParticleOptions.REDSTONE,
                    pos.getX() + box.minX + random.nextDouble() * (box.maxX - box.minX),
                    pos.getY() + box.minY + random.nextDouble() * (box.maxY - box.minY),
                    pos.getZ() + box.minZ + random.nextDouble() * (box.maxZ - box.minZ), 0, 0, 0);
        }
    }

    /** Как ванильные цветы и цветки Botania - чуть сдвинут в блоке случайным образом. */
    @Override
    public BlockBehaviour.OffsetType getOffsetType() {
        return BlockBehaviour.OffsetType.XZ;
    }

    @Override
    public boolean triggerEvent(BlockState state, Level world, BlockPos pos, int id, int param) {
        if (id == BrookbellBlockEntity.RIPPLE_EVENT) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof BrookbellBlockEntity) {
                if (world.isClientSide) {
                    ((BrookbellBlockEntity) tile).showRipple();
                }
                return true;
            }
        }
        if (id == MelodiaBlockEntity.NOTE_EVENT || id == MelodiaBlockEntity.CHORD_EVENT) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof MelodiaBlockEntity) {
                if (world.isClientSide) {
                    ((MelodiaBlockEntity) tile).showNote(param, id == MelodiaBlockEntity.CHORD_EVENT);
                }
                return true;
            }
        }
        if (id == WardeniaBlockEntity.GUARD_EVENT) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof WardeniaBlockEntity) {
                if (world.isClientSide) {
                    ((WardeniaBlockEntity) tile).showShield();
                }
                return true;
            }
        }
        if (id == ReaperbloomBlockEntity.HARVEST_EVENT) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof ReaperbloomBlockEntity) {
                if (world.isClientSide) {
                    ((ReaperbloomBlockEntity) tile).showHarvest();
                }
                return true;
            }
        }
        if (id == BoltbloomBlockEntity.ABSORB_EVENT) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof BoltbloomBlockEntity) {
                if (world.isClientSide) {
                    ((BoltbloomBlockEntity) tile).showAbsorption();
                }
                return true;
            }
        }
        return super.triggerEvent(state, world, pos, id, param);
    }
}
