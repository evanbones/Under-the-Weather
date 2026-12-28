package com.evandev.under_the_weather.config;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ConfigScreen {

    public static Screen create(Screen parent) {
        ModConfig config = ModConfig.get();
        ModConfig defaults = new ModConfig();
        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("config.under_the_weather.title"))
                .category(ConfigCategory.createBuilder()
                        .name(Component.translatable("config.under_the_weather.category.general"))
                        .group(OptionGroup.createBuilder()
                                .name(Component.translatable("config.under_the_weather.group.weather"))
                                .option(toggle("cloud_cover", defaults.cloudCover, () -> config.cloudCover, value -> config.cloudCover = value))
                                .option(toggle("fog_weather", defaults.fogWeather, () -> config.fogWeather, value -> config.fogWeather = value))
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(Component.translatable("config.under_the_weather.group.clouds"))
                                .option(slider("cloud_fade", "seconds", defaults.cloudFadeSeconds, 1, ModConfig.MAX_FADE, 1, () -> config.cloudFadeSeconds, value -> config.cloudFadeSeconds = value))
                                .option(slider("command_cloud_fade", "seconds", defaults.commandCloudFadeSeconds, 0, ModConfig.MAX_COMMAND_FADE, 1, () -> config.commandCloudFadeSeconds, value -> config.commandCloudFadeSeconds = value))
                                .option(slider("cloud_height", "blocks", defaults.cloudHeightOffset, ModConfig.MIN_CLOUD_HEIGHT, ModConfig.MAX_CLOUD_HEIGHT, 1, () -> config.cloudHeightOffset, value -> config.cloudHeightOffset = value))
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(Component.translatable("config.under_the_weather.group.fog"))
                                .option(ConfigScreen.<FogQuality>option("volumetric_fog")
                                        .binding(defaults.volumetricFog, () -> config.volumetricFog, value -> config.volumetricFog = value)
                                        .controller(option -> EnumControllerBuilder.create(option).enumClass(FogQuality.class)
                                                .formatValue(value -> Component.translatable("config.under_the_weather.fog_quality." + value.name().toLowerCase(Locale.ROOT))))
                                        .build())
                                .build())
                        .group(OptionGroup.createBuilder()
                                .name(Component.translatable("config.under_the_weather.group.leaves"))
                                .option(toggle("frosted_leaves", defaults.frostedLeaves, () -> config.frostedLeaves, value -> config.frostedLeaves = value))
                                .option(slider("frosted_leaves_radius", "chunks", defaults.frostedLeavesRadius, ModConfig.MIN_FROST_RADIUS, ModConfig.MAX_FROST_RADIUS, 1, () -> config.frostedLeavesRadius, value -> config.frostedLeavesRadius = value))
                                .build())
                        .build())
                .save(ModConfig::save)
                .build()
                .generateScreen(parent);
    }

    private static Option<Boolean> toggle(String name, boolean fallback, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return ConfigScreen.<Boolean>option(name).binding(fallback, getter, setter).controller(TickBoxControllerBuilder::create).build();
    }

    private static Option<Integer> slider(String name, String unit, int fallback, int min, int max, int step, Supplier<Integer> getter, Consumer<Integer> setter) {
        return ConfigScreen.<Integer>option(name).binding(fallback, getter, setter)
                .controller(option -> IntegerSliderControllerBuilder.create(option).range(min, max).step(step)
                        .formatValue(value -> Component.translatable("config.under_the_weather.unit." + unit, value))).build();
    }

    private static <T> Option.Builder<T> option(String name) {
        String key = "config.under_the_weather.option." + name;
        return Option.<T>createBuilder().name(Component.translatable(key)).description(OptionDescription.of(Component.translatable(key + ".desc")));
    }
}
