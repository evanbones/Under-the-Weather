package com.evandev.under_the_weather.compat.voxy;

import com.evandev.under_the_weather.Constants;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Predicate;

public class LodGround {
    private static final int FINE_LOD = 3;
    private static final int COARSE_LOD = 4;
    private static final int COARSE_CELL = 64;
    private static final int TOP = 511;
    private static final int BOTTOM = -256;
    private static final @Nullable VoxyAccess VOXY = VoxyAccess.find();

    public record Grid(int originX, int originZ, int size, float[] heights, String[] biomes) {

        public int index(int cellX, int cellZ) {
            int x = cellX - originX;
            int z = cellZ - originZ;
            if (x < 0 || z < 0 || x >= size || z >= size) return -1;
            int index = z * size + x;
            return Float.isNaN(heights[index]) ? -1 : index;
        }
    }

    public static boolean isAvailable() {
        return VOXY != null;
    }

    public static float renderDistance() {
        if (VOXY == null) return 0.0F;
        try {
            return VOXY.renderDistance();
        } catch (Throwable e) {
            return 0.0F;
        }
    }

    public static @Nullable CompletableFuture<Grid> request(Level level, int originX, int originZ, int size, int cell, Predicate<BlockState> isGround) {
        if (VOXY == null) return null;
        Object engine;
        try {
            engine = VOXY.acquireEngine(level);
        } catch (Throwable e) {
            return null;
        }
        if (engine == null) return null;
        return CompletableFuture.supplyAsync(() -> {
            try {
                return read(VOXY, engine, originX, originZ, size, cell, isGround);
            } catch (Throwable e) {
                Constants.LOG.warn("Could not read ground heights from Voxy", e);
                return null;
            } finally {
                VOXY.releaseEngine(engine);
            }
        }, ForkJoinPool.commonPool());
    }

    private static Grid read(VoxyAccess voxy, Object engine, int originX, int originZ, int size, int cell, Predicate<BlockState> isGround) throws Throwable {
        int lod = cell >= COARSE_CELL ? COARSE_LOD : FINE_LOD;
        int voxelSize = 1 << lod;
        int shift = lod + 5;
        float[] heights = new float[size * size];
        String[] biomes = new String[size * size];
        Arrays.fill(heights, Float.NaN);
        Object mapper = voxy.mapper(engine);
        String[] biomeIds = voxy.biomeIds(mapper);
        int minX = originX * cell + cell / 2 >> shift, maxX = (originX + size - 1) * cell + cell / 2 >> shift;
        int minZ = originZ * cell + cell / 2 >> shift, maxZ = (originZ + size - 1) * cell + cell / 2 >> shift;
        for (int sectionY = TOP >> shift; sectionY >= BOTTOM >> shift; sectionY--) {
            for (int sectionZ = minZ; sectionZ <= maxZ; sectionZ++) {
                for (int sectionX = minX; sectionX <= maxX; sectionX++) {
                    Object section = voxy.acquireSection(engine, lod, sectionX, sectionY, sectionZ);
                    if (section == null) continue;
                    try {
                        long[] voxels = voxy.voxels(section);
                        for (int z = 0; z < size; z++) {
                            int blockZ = (originZ + z) * cell + cell / 2;
                            if (blockZ >> shift != sectionZ) continue;
                            for (int x = 0; x < size; x++) {
                                int blockX = (originX + x) * cell + cell / 2;
                                int index = z * size + x;
                                if (blockX >> shift != sectionX || !Float.isNaN(heights[index])) continue;
                                for (int y = 31; y >= 0; y--) {
                                    long voxel = voxels[voxy.voxelIndex(blockX >> lod & 31, y, blockZ >> lod & 31)];
                                    BlockState state = voxy.state(mapper, voxel);
                                    if (state == null || !isGround.test(state)) continue;
                                    heights[index] = (sectionY << shift) + (y + 0.5F) * voxelSize;
                                    int biome = voxy.biome(voxel);
                                    if (biome < biomeIds.length) biomes[index] = biomeIds[biome];
                                    break;
                                }
                            }
                        }
                    } finally {
                        voxy.releaseSection(section);
                    }
                }
            }
        }
        return new Grid(originX, originZ, size, heights, biomes);
    }
}
