package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.event.world.ChunkEvent;

/** Render anchor only. No ticking, inventory or saved mana. */
public final class ExpanderCrystalBlockEntity extends BlockEntity {
    public ExpanderCrystalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.EXPANDER_CRYSTAL_BE.get(), pos, state);
    }

    /** Older saves contain plain blocks. Recreate missing anchors before the chunk is sent. */
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getWorld().isClientSide() || !(event.getChunk() instanceof LevelChunk)) return;
        LevelChunk chunk = (LevelChunk) event.getChunk();
        Block block = ModBlocks.EXPANDER_CRYSTAL.get();
        for (int i = 0; i < chunk.getSections().length; i++) {
            LevelChunkSection section = chunk.getSections()[i];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(s -> s.getBlock() == block)) continue;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (section.getBlockState(x, y, z).getBlock() != block) continue;
                        BlockPos pos = new BlockPos(chunk.getPos().getMinBlockX() + x, (chunk.getSectionYFromSectionIndex(i) << 4) + y,
                                chunk.getPos().getMinBlockZ() + z);
                        if (chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK) == null) {
                            chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
                            chunk.setUnsaved(true);
                        }
                    }
                }
            }
        }
    }
}
