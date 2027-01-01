package com.frostfirebloom.manaessencebridge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import java.util.ArrayList;
import java.util.List;

public final class NearbyPools {
    private NearbyPools() {}

    public static List<BlockEntity> loaded(Level level, BlockPos center, int radius) {
        List<BlockEntity> nearby = new ArrayList<>();
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) nearby.addAll(chunk.getBlockEntities().values());
            }
        }
        return nearby;
    }
}
