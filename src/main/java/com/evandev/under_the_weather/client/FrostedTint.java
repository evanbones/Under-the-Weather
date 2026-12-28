package com.evandev.under_the_weather.client;

//? if >=26.1 {
/*import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Set;

public record FrostedTint(BlockTintSource inner) implements BlockTintSource {

    @Override
    public int color(BlockState state) {
        return inner.color(state);
    }

    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return FrostedLeaves.frost(inner.colorInWorld(state, level, pos), pos);
    }

    @Override
    public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return FrostedLeaves.frost(inner.colorAsTerrainParticle(state, level, pos), pos);
    }

    @Override
    public Set<Property<?>> relevantProperties() {
        return inner.relevantProperties();
    }
}
*///?} else {
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public record FrostedTint(BlockColor inner) implements BlockColor {

    @Override
    public int getColor(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        int color = inner.getColor(state, level, pos, tintIndex);
        return level == null || pos == null || color == -1 ? color : FrostedLeaves.frost(color, pos);
    }
}
//?}
