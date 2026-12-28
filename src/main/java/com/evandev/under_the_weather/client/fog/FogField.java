package com.evandev.under_the_weather.client.fog;

import com.evandev.under_the_weather.Constants;
import com.evandev.under_the_weather.client.DynamicImage;
import com.evandev.under_the_weather.client.GroundFog;
import com.evandev.under_the_weather.compat.voxy.LodGround;
import com.evandev.under_the_weather.weather.LevelTime;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
//? if >=26.1
//import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
//? if >=26.3
//import org.joml.Vector3f;

import java.util.concurrent.CompletableFuture;

class FogField {
    static final float MIN_Y = -64.0F;
    static final float RANGE_Y = 448.0F;
    private static final int UNPLACED = Integer.MIN_VALUE;
    private static final int REBUILD_TICKS = 10;
    private static final int REBUILDS_PER_SAMPLE = 4;
    private static final int LOD_REFRESH_TICKS = 200;
    private static final int DEFAULT_FOG_COLOR = 0xC0D8FF;
    private static final float FOG_THICKNESS = 26.0F;
    private static final float MIST_THICKNESS = 5.0F;
    private static final float AMBIENT_THICKNESS = 6.0F;
    private static final float FOG_FADE = 12.0F;
    private static final float MIST_FADE = 3.0F;
    private static final float DROP_PER_THICKNESS = 2.0F;
    private static final float SHELTERED = 0.06F;
    private static final float EXPOSED = 0.4F;
    private static final float RAIN_HAZE = 0.12F;
    private static final float THUNDER_HAZE = 0.12F;
    private static final float MIN_DENSITY = 0.004F;

    private final String name;
    private final int cells;
    private final int exposureRadius;
    private final float[] exposureWeights;
    private final int slack;
    private final boolean lodOnly;
    private final float[] ground;
    private final boolean[] known;
    private final boolean[] covered;
    private final FogProfile[] profiles;
    private final int[] fogColors;

    private int cell;
    private int originX = UNPLACED;
    private int originZ = UNPLACED;
    private LodGround.@Nullable Grid lodGround;
    private @Nullable CompletableFuture<LodGround.Grid> lodRequest;
    private int lodRefreshIn;
    private int rebuildIn;
    private int resampleIn;
    private @Nullable DynamicImage colors;
    private @Nullable DynamicImage heights;
    private boolean visible;
    private float minY;
    private float maxY;

    FogField(String name, int cells, int cell, int exposureRadius, int slack, boolean lodOnly) {
        this.name = name;
        this.cells = cells;
        this.cell = cell;
        this.exposureRadius = exposureRadius;
        this.exposureWeights = exposureWeights(exposureRadius);
        this.slack = slack;
        this.lodOnly = lodOnly;
        ground = new float[cells * cells];
        known = new boolean[cells * cells];
        covered = new boolean[cells * cells];
        profiles = new FogProfile[cells * cells];
        fogColors = new int[cells * cells];
    }

    void reset() {
        visible = false;
        originX = UNPLACED;
        lodGround = null;
        lodRequest = null;
        lodRefreshIn = 0;
    }

    void setCell(int size) {
        if (cell == size) return;
        reset();
        cell = size;
    }

    boolean isVisible() {
        return visible;
    }

    DynamicImage colors() {
        return colors;
    }

    DynamicImage heights() {
        return heights;
    }

    float originX(Vec3 camera) {
        return (float) (originX * (double) cell - camera.x);
    }

    float originZ(Vec3 camera) {
        return (float) (originZ * (double) cell - camera.z);
    }

    float inverseSize() {
        return 1.0F / (cells * cell);
    }

    float minY() {
        return minY;
    }

    float maxY() {
        return maxY;
    }

    void tick(ClientLevel level, Vec3 camera) {
        int cellX = Mth.floor(camera.x / cell) - cells / 2;
        int cellZ = Mth.floor(camera.z / cell) - cells / 2;
        if (originX != UNPLACED && Math.abs(cellX - originX) <= slack && Math.abs(cellZ - originZ) <= slack) {
            cellX = originX;
            cellZ = originZ;
        }
        boolean moved = cellX != originX || cellZ != originZ;
        boolean lodArrived = pollLodGround(level, cellX, cellZ, moved);
        if (!moved && !lodArrived && --rebuildIn > 0) return;
        rebuildIn = REBUILD_TICKS;
        if (moved || lodArrived || --resampleIn <= 0) {
            originX = cellX;
            originZ = cellZ;
            resampleIn = REBUILDS_PER_SAMPLE;
            if (!lodOnly || moved || lodArrived) sampleTerrain(level);
        }
        build(level);
    }

    private boolean pollLodGround(ClientLevel level, int cellX, int cellZ, boolean moved) {
        boolean arrived = false;
        if (lodRequest != null && lodRequest.isDone()) {
            LodGround.Grid grid = lodRequest.join();
            lodRequest = null;
            if (grid != null) {
                lodGround = grid;
                arrived = true;
            }
        }
        lodRefreshIn = moved ? 0 : lodRefreshIn - 1;
        boolean outdated = lodGround != null && (lodGround.originX() != cellX || lodGround.originZ() != cellZ);
        if (lodRequest == null && LodGround.isAvailable() && (lodRefreshIn <= 0 || outdated)) {
            lodRefreshIn = LOD_REFRESH_TICKS;
            lodRequest = LodGround.request(level, cellX, cellZ, cells, cell, ClientGround::isGround);
        }
        return arrived;
    }

    private void sampleTerrain(ClientLevel level) {
        Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        for (int z = 0; z < cells; z++) {
            for (int x = 0; x < cells; x++) sampleCell(level, biomes, x, z);
        }
        float average = averageGround(level.getSeaLevel());
        for (int z = 0; z < cells; z++) {
            for (int x = 0; x < cells; x++) fillGap(x, z, average);
        }
    }

    private void sampleCell(ClientLevel level, Registry<Biome> biomes, int x, int z) {
        int index = z * cells + x;
        int blockX = (originX + x) * cell + cell / 2;
        int blockZ = (originZ + z) * cell + cell / 2;
        int seaLevel = level.getSeaLevel();
        LevelChunk chunk = lodOnly ? null : level.getChunkSource().getChunkNow(blockX >> 4, blockZ >> 4);
        int lod = chunk != null || lodGround == null ? -1 : lodGround.index(originX + x, originZ + z);
        Holder<Biome> biome = null;
        known[index] = false;
        if (chunk != null) {
            int height = ClientGround.height(chunk, blockX, blockZ);
            known[index] = height > level.getMinBuildHeight();
            if (known[index]) ground[index] = height;
            biome = level.getBiome(new BlockPos(blockX, Math.max(height, seaLevel), blockZ));
        } else if (lod >= 0) {
            known[index] = true;
            ground[index] = lodGround.heights()[lod];
            biome = biome(biomes, lodGround.biomes()[lod]);
        }
        profiles[index] = biome == null ? FogProfile.DEFAULT : FogProfile.of(biome);
        fogColors[index] = biome == null ? DEFAULT_FOG_COLOR : fogColor(biome.value());
    }

    private float averageGround(int fallback) {
        float sum = 0.0F;
        int count = 0;
        for (int i = 0; i < ground.length; i++) {
            if (!known[i]) continue;
            sum += ground[i];
            count++;
        }
        return count == 0 ? fallback : sum / count;
    }

    private void fillGap(int x, int z, float average) {
        int index = z * cells + x;
        covered[index] = known[index] || !lodOnly;
        if (known[index]) return;
        ground[index] = average;
        float sum = 0.0F;
        int count = 0;
        for (int neighborZ = Math.max(z - 2, 0); neighborZ <= Math.min(z + 2, cells - 1); neighborZ++) {
            for (int neighborX = Math.max(x - 2, 0); neighborX <= Math.min(x + 2, cells - 1); neighborX++) {
                if (!known[neighborZ * cells + neighborX]) continue;
                sum += ground[neighborZ * cells + neighborX];
                count++;
            }
        }
        if (count == 0) return;
        ground[index] = sum / count;
        covered[index] = true;
    }

    private static @Nullable Holder<Biome> biome(Registry<Biome> biomes, @Nullable String id) {
        ResourceLocation location = id == null ? null : ResourceLocation.tryParse(id);
        if (location == null) return null;
        //? if >=26.1 {
        //return biomes.get(ResourceKey.create(Registries.BIOME, location)).orElse(null);
        //?} else
        return biomes.getHolder(ResourceKey.create(Registries.BIOME, location)).orElse(null);
    }

    private static int fogColor(Biome biome) {
        //? if >=26.3 {
        /*Vector3f color = new Vector3f(biome.getAttributes().applyModifier(EnvironmentAttributes.FOG_COLOR,
                new Vector3f(DEFAULT_FOG_COLOR >> 16 & 255, DEFAULT_FOG_COLOR >> 8 & 255, DEFAULT_FOG_COLOR & 255).div(255.0F))).mul(255.0F);
        return Math.round(color.x) << 16 | Math.round(color.y) << 8 | Math.round(color.z);
        *///?} else if >=26.1 {
        //return biome.getAttributes().applyModifier(EnvironmentAttributes.FOG_COLOR, DEFAULT_FOG_COLOR);
        //?} else
        return biome.getFogColor();
    }

    private void build(ClientLevel level) {
        if (colors == null || heights == null) {
            colors = new DynamicImage(Constants.id("dynamic/fog_colors_" + name), cells, cells);
            heights = new DynamicImage(Constants.id("dynamic/fog_heights_" + name), cells, cells);
        }

        float fog = GroundFog.fog();
        float mist = GroundFog.mist();
        float weatherAmount = Math.max(fog, mist);
        float share = fog + mist > 0.0F ? fog / (fog + mist) : 0.0F;
        float weatherThickness = Mth.lerp(share, MIST_THICKNESS, FOG_THICKNESS);
        float weatherFade = Mth.lerp(share, MIST_FADE, FOG_FADE);
        float time = LevelTime.ofDay(level);
        float ambientAmount = Math.max(GroundFog.dawn(time), GroundFog.night(time));
        float haze = level.getRainLevel(1.0F) * RAIN_HAZE + level.getThunderLevel(1.0F) * THUNDER_HAZE;

        visible = false;
        minY = Float.MAX_VALUE;
        maxY = -Float.MAX_VALUE;
        for (int z = 0; z < cells; z++) {
            for (int x = 0; x < cells; x++) {
                int index = z * cells + x;
                FogProfile profile = profiles[index];
                float weather = weatherAmount * profile.weather();
                float ambient = ambientAmount * profile.ambient();
                float total = weather + ambient + haze;
                float density = covered[index] ? Math.min(total, 2.0F) : 0.0F;
                float thickness = 0.0F;
                float fade = 1.0F;
                float shelter = 0.0F;
                if (density > MIN_DENSITY) {
                    thickness = (weather * weatherThickness + ambient * AMBIENT_THICKNESS + haze * FOG_THICKNESS) / total * profile.thickness();
                    fade = (weather * weatherFade + ambient * MIST_FADE + haze * FOG_FADE) / total;
                    shelter = shelter(x, z, thickness * DROP_PER_THICKNESS);
                }
                density *= shelter;
                float top = ground[index] + thickness * Mth.lerp(shelter, 0.5F, 1.0F);
                float bottom = ground[index] - 2.0F;
                if (density > MIN_DENSITY) {
                    visible = true;
                    minY = Math.min(minY, bottom - 6.0F);
                    maxY = Math.max(maxY, top);
                } else {
                    density = 0.0F;
                }
                int fogColor = fogColors[index];
                colors.set(x, z, abgr(density * 0.5F,
                        profile.tint(profile.blue(), fogColor & 255),
                        profile.tint(profile.green(), fogColor >> 8 & 255),
                        profile.tint(profile.red(), fogColor >> 16 & 255)));
                heights.set(x, z, abgr(1.0F, fade / 32.0F, (bottom - MIN_Y) / RANGE_Y, (top - MIN_Y) / RANGE_Y));
            }
        }
        colors.upload();
        heights.upload();
    }

    private float shelter(int x, int z, float fullDrop) {
        float here = ground[z * cells + x];
        float exposure = 0.0F;
        float total = 0.0F;
        int size = exposureRadius * 2 + 1;
        for (int i = 0; i < exposureWeights.length; i++) {
            int neighborX = x + i % size - exposureRadius;
            int neighborZ = z + i / size - exposureRadius;
            if (neighborX < 0 || neighborZ < 0 || neighborX >= cells || neighborZ >= cells) continue;
            float drop = here - ground[neighborZ * cells + neighborX];
            if (drop > 0.0F) exposure += exposureWeights[i] * Math.min(drop / fullDrop, 1.0F);
            total += exposureWeights[i];
        }
        float open = Math.clamp((exposure / total - SHELTERED) / (EXPOSED - SHELTERED), 0.0F, 1.0F);
        return 1.0F - open * open * (3.0F - 2.0F * open);
    }

    private static float[] exposureWeights(int radius) {
        int size = radius * 2 + 1;
        float[] weights = new float[size * size];
        for (int i = 0; i < weights.length; i++) {
            float x = (i % size - radius) * 2.0F / radius;
            float z = (i / size - radius) * 2.0F / radius;
            weights[i] = (float) Math.exp(-0.5F * (x * x + z * z));
        }
        return weights;
    }

    private static int abgr(float alpha, float blue, float green, float red) {
        return channel(alpha) << 24 | channel(blue) << 16 | channel(green) << 8 | channel(red);
    }

    private static int channel(float value) {
        return Math.clamp(Math.round(value * 255.0F), 0, 255);
    }
}
