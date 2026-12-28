package com.evandev.under_the_weather.mixin.client;

import net.minecraft.client.color.block.BlockColors;
//? if >=26.1 {
/*import net.minecraft.client.color.block.BlockTintSource;

import java.util.List;
*///?} else
import net.minecraft.client.color.block.BlockColor;
//? if <26.1 && fabric {
import net.minecraft.core.IdMapper;
//?} else
//import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >=26.1 || neoforge
//import java.util.Map;

@Mixin(BlockColors.class)
public interface BlockColorsAccessor {

    //? if >=26.1 {
    /*@Accessor("sources")
    Map<Block, List<BlockTintSource>> under_the_weather$getColors();
    *///?} else if fabric {
    @Accessor("blockColors")
    IdMapper<BlockColor> under_the_weather$getColors();
    //?} else {
    /*@Accessor("blockColors")
    Map<Block, BlockColor> under_the_weather$getColors();
    *///?}
}
