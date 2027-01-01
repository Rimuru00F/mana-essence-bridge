package com.frostfirebloom.manaessencebridge;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraftforge.event.world.ChunkEvent;

/** Render anchor only. No ticking, inventory or saved mana. */
public final class ExpanderCrystalBlockEntity extends TileEntity {
    public ExpanderCrystalBlockEntity() {
        super(ModBlocks.EXPANDER_CRYSTAL_BE.get());
    }

    /** Older saves contain plain blocks. Recreate missing anchors before the chunk is sent. */
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getWorld().isRemote() || !(event.getChunk() instanceof Chunk)) return;
        Chunk chunk = (Chunk) event.getChunk();
        Block block = ModBlocks.EXPANDER_CRYSTAL.get();
        for (ChunkSection section : chunk.getSections()) {
            if (ChunkSection.isEmpty(section) || !section.isValidPOIState(s -> s.getBlock() == block)) continue;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (section.getBlockState(x, y, z).getBlock() != block) continue;
                        BlockPos pos = new BlockPos(chunk.getPos().getXStart() + x, section.getYLocation() + y,
                                chunk.getPos().getZStart() + z);
                        if (chunk.getTileEntity(pos, Chunk.CreateEntityType.CHECK) == null) {
                            chunk.getTileEntity(pos, Chunk.CreateEntityType.IMMEDIATE);
                            chunk.markDirty();
                        }
                    }
                }
            }
        }
    }
}
