package com.evandev.under_the_weather.client.fog;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;

record FogProfile(float weather, float ambient, float thickness, float red, float green, float blue, float biomeTint) {
    static final FogProfile DEFAULT = new FogProfile(1.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
    private static final FogProfile SWAMP = new FogProfile(1.5F, 0.4F, 1.0F, 0.42F, 0.5F, 0.37F, 0.3F);
    private static final FogProfile JUNGLE = new FogProfile(1.3F, 0.25F, 1.1F, 0.9F, 0.97F, 0.88F, 1.0F);
    private static final FogProfile RIVER = new FogProfile(1.4F, 0.2F, 0.8F, 0.94F, 0.97F, 1.0F, 1.0F);
    private static final FogProfile OCEAN = new FogProfile(1.15F, 0.0F, 1.4F, 0.86F, 0.9F, 0.96F, 1.0F);
    private static final FogProfile SNOWY = new FogProfile(1.0F, 0.0F, 1.0F, 1.04F, 1.05F, 1.08F, 1.0F);
    private static final FogProfile FOREST = new FogProfile(1.15F, 0.08F, 1.0F, 0.95F, 0.98F, 0.95F, 1.0F);
    private static final FogProfile MOUNTAIN = new FogProfile(0.7F, 0.0F, 0.8F, 1.0F, 1.0F, 1.02F, 1.0F);
    private static final FogProfile DRY = new FogProfile(0.25F, 0.0F, 0.7F, 1.04F, 0.98F, 0.9F, 1.0F);

    private static final TagKey<Biome> IS_SWAMP = conventional("is_swamp");
    private static final TagKey<Biome> IS_DESERT = conventional("is_desert");
    private static final TagKey<Biome> IS_SNOWY = conventional("is_snowy");

    static FogProfile of(Holder<Biome> biome) {
        if (biome.is(IS_SWAMP)) return SWAMP;
        if (biome.is(BiomeTags.IS_RIVER)) return RIVER;
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH)) return OCEAN;
        if (biome.is(BiomeTags.IS_JUNGLE)) return JUNGLE;
        if (biome.is(IS_DESERT) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_SAVANNA)) return DRY;
        if (biome.is(IS_SNOWY)) return SNOWY;
        if (biome.is(BiomeTags.IS_MOUNTAIN)) return MOUNTAIN;
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)) return FOREST;
        return DEFAULT;
    }

    float tint(float base, int biomeChannel) {
        return base / 1.1F * Mth.lerp(biomeTint, 1.0F, biomeChannel / 255.0F);
    }

    private static TagKey<Biome> conventional(String path) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
