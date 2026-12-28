package com.evandev.under_the_weather.weather;

import net.minecraft.world.level.Level;

public class LevelTime {
    public static final int DAY = 24000;

    public static long total(Level level) {
        //? if >=26.1 {
        //return level.getOverworldClockTime();
        //?} else
        return level.getDayTime();
    }

    public static float ofDay(Level level) {
        return Math.floorMod(total(level), (long) DAY);
    }
}
