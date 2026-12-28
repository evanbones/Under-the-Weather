package com.evandev.under_the_weather.weather;

import com.evandev.under_the_weather.config.ModConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
//? if >=26.4 {
/*import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.arguments.IntegerArgument;
*///?} else
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import java.util.function.ToIntBiFunction;

public class WeatherCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        ModConfig config = ModConfig.get();
        LiteralArgumentBuilder<CommandSourceStack> weather = Commands.literal("weather")
                //? if >=26.4 {
                //.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
                //?} else if >=26.1 {
                //.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
                //?} else
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS));
        if (config.cloudCover) {
            for (CloudCover cover : CloudCover.values()) add(weather, cover.getSerializedName(), (source, time) -> setCover(source, cover, time));
        }
        if (config.fogWeather) add(weather, "fog", WeatherCommands::setFog);
        if (config.cloudCover || config.fogWeather) dispatcher.register(weather);
    }

    private static void add(LiteralArgumentBuilder<CommandSourceStack> weather, String name, ToIntBiFunction<CommandSourceStack, Integer> action) {
        weather.then(Commands.literal(name)
                .executes(context -> action.applyAsInt(context.getSource(), -1))
                .then(Commands.argument("duration", TimeArgument.time(1))
                        //? if >=26.4 {
                        //.executes(context -> action.applyAsInt(context.getSource(), IntegerArgument.getInteger(context, "duration")))));
                        //?} else
                        .executes(context -> action.applyAsInt(context.getSource(), IntegerArgumentType.getInteger(context, "duration")))));
    }

    private static int setCover(CommandSourceStack source, CloudCover cover, int time) {
        ServerLevel overworld = source.getServer().overworld();
        clearRain(overworld, time == -1 ? ServerLevel.RAIN_DELAY.sample(overworld.getRandom()) : time);
        SkyData.get(overworld).commandCover(overworld, cover, time == -1 ? cover.sampleDuration(overworld.getRandom()) : time);
        source.sendSuccess(() -> Component.translatable("commands.weather.set." + cover.getSerializedName()), true);
        return time;
    }

    private static int setFog(CommandSourceStack source, int time) {
        ServerLevel overworld = source.getServer().overworld();
        int duration = time == -1 ? SkyData.sampleFogDuration(overworld) : time;
        clearRain(overworld, duration);
        SkyData.get(overworld).commandFog(overworld, duration);
        source.sendSuccess(() -> Component.translatable("commands.weather.set.fog"), true);
        return time;
    }

    private static void clearRain(ServerLevel overworld, int duration) {
        //? if >=26.1 {
        //overworld.getServer().setWeatherParameters(duration, 0, false, false);
        //?} else
        overworld.setWeatherParameters(duration, 0, false, false);
    }
}
