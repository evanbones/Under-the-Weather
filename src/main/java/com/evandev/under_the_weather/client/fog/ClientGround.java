package com.evandev.under_the_weather.client.fog;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

class ClientGround {

    static int height(LevelChunk chunk, int x, int z) {
        int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = top; y >= chunk.getMinBuildHeight(); y--) {
            if (isGround(chunk.getBlockState(pos.set(x, y, z)))) return y + 1;
        }
        return top + 1;
    }

    static boolean isGround(BlockState state) {
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) return false;
        return state.isSolid() || !state.getFluidState().isEmpty();
    }
}
