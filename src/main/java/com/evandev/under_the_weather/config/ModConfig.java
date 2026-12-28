package com.evandev.under_the_weather.config;

import com.evandev.under_the_weather.Constants;
import com.evandev.under_the_weather.Platform;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    public static final int MAX_FADE = 300;
    public static final int MAX_COMMAND_FADE = 60;
    public static final int MIN_CLOUD_HEIGHT = -64;
    public static final int MAX_CLOUD_HEIGHT = 128;
    public static final int MIN_FROST_RADIUS = 2;
    public static final int MAX_FROST_RADIUS = 32;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig instance;

    public boolean cloudCover = true;
    public boolean fogWeather = true;

    public int cloudFadeSeconds = 40;
    public int commandCloudFadeSeconds = 5;
    public int cloudHeightOffset = 0;

    public FogQuality volumetricFog = FogQuality.HIGH;

    public boolean frostedLeaves = true;
    public int frostedLeavesRadius = 8;

    public static ModConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static void load() {
        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                instance = GSON.fromJson(reader, ModConfig.class);
            } catch (Exception e) {
                Constants.LOG.error("Failed to load the config", e);
                instance = new ModConfig();
                return;
            }
        }
        if (instance == null) instance = new ModConfig();
        instance.validate();
        save();
    }

    public static void save() {
        try (Writer writer = Files.newBufferedWriter(file())) {
            GSON.toJson(get(), writer);
        } catch (IOException e) {
            Constants.LOG.error("Failed to save the config", e);
        }
    }

    private static Path file() {
        return Platform.configDirectory().resolve(Constants.MOD_ID + ".json");
    }

    void validate() {
        cloudFadeSeconds = Math.clamp(cloudFadeSeconds, 1, MAX_FADE);
        commandCloudFadeSeconds = Math.clamp(commandCloudFadeSeconds, 0, MAX_COMMAND_FADE);
        cloudHeightOffset = Math.clamp(cloudHeightOffset, MIN_CLOUD_HEIGHT, MAX_CLOUD_HEIGHT);
        frostedLeavesRadius = Math.clamp(frostedLeavesRadius, MIN_FROST_RADIUS, MAX_FROST_RADIUS);
        if (volumetricFog == null) volumetricFog = FogQuality.HIGH;
    }
}
