package com.evandev.under_the_weather.client;

import com.evandev.under_the_weather.Constants;
import com.evandev.under_the_weather.config.ModConfig;
import com.evandev.under_the_weather.mixin.client.BlockColorsAccessor;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
//? if >=26.1 {
//import net.minecraft.client.color.block.BlockTintSource;
//?} else
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
//? if >=26.1
//import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class FrostedLeaves {
    public static final TagKey<Block> WHITENS_IN_SNOWFALL = TagKey.create(Registries.BLOCK, Constants.id("whitens_in_snowfall"));
    private static final int STAGES = 6;
    private static final int SECTION_SIZE = 4096;
    private static final int SAMPLES_PER_SECTION = 24;
    private static final int CHUNKS_PER_TICK = 64;
    private static final int REMESH_INTERVAL = 40;
    private static final int PRUNE_INTERVAL = 600;
    private static final int BARE_RECHECK = 200;
    private static final int FROST_RED = 0xF2;
    private static final int FROST_GREEN = 0xF6;
    private static final int FROST_BLUE = 0xFA;
    private static final byte UNKNOWN = 0;
    private static final byte SNOWING = 1;
    private static final byte DRY = 2;

    private static final Map<Long, byte[]> SECTIONS = new ConcurrentHashMap<>();
    private static final Set<Block> WHITENING = new ReferenceOpenHashSet<>();
    private static final Long2ObjectOpenHashMap<BareSection> BARE = new Long2ObjectOpenHashMap<>();
    private static final LongOpenHashSet DIRTY = new LongOpenHashSet();
    private static final byte[] CELLS = new byte[64];
    private static final RandomSource RANDOM = RandomSource.create();
    private static @Nullable ClientLevel trackedLevel;
    private static int ticks;

    private record BareSection(LevelChunkSection section, int tick) {
    }

    public static int frost(int color, BlockPos pos) {
        byte[] stages = SECTIONS.isEmpty() ? null : SECTIONS.get(SectionPos.asLong(pos));
        int stage = stages == null ? 0 : stages[index(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15)];
        if (stage == 0) return color;
        float amount = stage / (float) STAGES;
        return color & 0xFF000000
                | Math.round(Mth.lerp(amount, color >> 16 & 255, FROST_RED)) << 16
                | Math.round(Mth.lerp(amount, color >> 8 & 255, FROST_GREEN)) << 8
                | Math.round(Mth.lerp(amount, color & 255, FROST_BLUE));
    }

    public static void tick(Minecraft minecraft, @Nullable ClientLevel level) {
        if (level != trackedLevel) {
            SECTIONS.clear();
            DIRTY.clear();
            trackedLevel = level;
            if (level != null) wrapColors(minecraft.getBlockColors());
        }
        if (level == null || minecraft.player == null || minecraft.isPaused()) return;
        if (!ModConfig.get().frostedLeaves) {
            if (SECTIONS.isEmpty()) return;
            DIRTY.addAll(SECTIONS.keySet());
            SECTIONS.clear();
            remesh(minecraft);
            return;
        }

        ticks++;
        boolean raining = level.isRaining();
        SECTIONS.forEach((key, stages) -> {
            LevelChunkSection section = section(level, key);
            if (section != null) visit(level, section, key, stages, SAMPLES_PER_SECTION, raining);
        });
        if (raining) scanAroundPlayer(minecraft, level);
        if (ticks % REMESH_INTERVAL == 0) remesh(minecraft);
        if (ticks % PRUNE_INTERVAL == 0) {
            BARE.values().removeIf(bare -> ticks - bare.tick >= BARE_RECHECK);
            SECTIONS.entrySet().removeIf(entry -> !level.hasChunk(SectionPos.x(entry.getKey()), SectionPos.z(entry.getKey())) || isClear(entry.getValue()));
        }
    }

    private static void wrapColors(BlockColors colors) {
        WHITENING.clear();
        BARE.clear();
        for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(WHITENS_IN_SNOWFALL)) {
            Block block = holder.value();
            WHITENING.add(block);
            //? if >=26.1 {
            /*List<BlockTintSource> sources = ((BlockColorsAccessor) colors).under_the_weather$getColors().get(block);
            if (sources == null || sources.stream().anyMatch(FrostedTint.class::isInstance)) continue;
            colors.register(sources.stream().<BlockTintSource>map(FrostedTint::new).toList(), block);
            *///?} else {
            //? if fabric {
            BlockColor color = ((BlockColorsAccessor) colors).under_the_weather$getColors().byId(BuiltInRegistries.BLOCK.getId(block));
            //?} else
            //BlockColor color = ((BlockColorsAccessor) colors).under_the_weather$getColors().get(block);
            if (color != null && !(color instanceof FrostedTint)) colors.register(new FrostedTint(color), block);
            //?}
        }
    }

    private static boolean whitens(BlockState state) {
        return WHITENING.contains(state.getBlock());
    }

    private static void scanAroundPlayer(Minecraft minecraft, ClientLevel level) {
        int radius = Math.min(ModConfig.get().frostedLeavesRadius, minecraft.options.getEffectiveRenderDistance());
        int side = radius * 2 + 1;
        int slices = Mth.positiveCeilDiv(side * side, CHUNKS_PER_TICK);
        int playerX = minecraft.player.getBlockX() >> 4;
        int playerZ = minecraft.player.getBlockZ() >> 4;
        for (int chunkX = playerX - radius; chunkX <= playerX + radius; chunkX++) {
            for (int chunkZ = playerZ - radius; chunkZ <= playerZ + radius; chunkZ++) {
                if (Math.floorMod(HashCommon.mix(chunkX * 31 + chunkZ), slices) != ticks % slices) continue;
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    if (sections[i].hasOnlyAir()) continue;
                    long key = SectionPos.asLong(chunkX, level.getSectionYFromSectionIndex(i), chunkZ);
                    if (SECTIONS.containsKey(key) || isBare(level, key, sections[i])) continue;
                    visit(level, sections[i], key, null, SAMPLES_PER_SECTION * slices, true);
                }
            }
        }
    }

    private static void visit(ClientLevel level, LevelChunkSection section, long key, byte @Nullable [] stages, int samples, boolean raining) {
        Arrays.fill(CELLS, UNKNOWN);
        for (int n = 0; n < samples; n++) {
            int index = RANDOM.nextInt(SECTION_SIZE);
            int x = index & 15;
            int z = index >> 4 & 15;
            int y = index >> 8;
            int stage = stages == null ? 0 : stages[index];
            if (!whitens(section.getBlockState(x, y, z))) {
                if (stage != 0) stages[index] = 0;
                continue;
            }
            int next = Math.clamp(raining && snowsAt(level, key, x, y, z) ? stage + 1 : stage - 1, 0, STAGES);
            if (next == stage) continue;
            if (stages == null) {
                stages = new byte[SECTION_SIZE];
                SECTIONS.put(key, stages);
            }
            stages[index] = (byte) next;
            DIRTY.add(key);
        }
    }

    private static boolean snowsAt(ClientLevel level, long key, int x, int y, int z) {
        int cell = (y >> 2) << 4 | (z >> 2) << 2 | x >> 2;
        if (CELLS[cell] == UNKNOWN) {
            BlockPos pos = SectionPos.of(key).origin().offset((x & ~3) + 2, (y & ~3) + 2, (z & ~3) + 2);
            Biome biome = level.getBiome(pos).value();
            //? if >=26.1 {
            //boolean snows = biome.getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.SNOW;
            //?} else
            boolean snows = biome.getPrecipitationAt(pos) == Biome.Precipitation.SNOW;
            CELLS[cell] = snows ? SNOWING : DRY;
        }
        return CELLS[cell] == SNOWING;
    }

    private static boolean isBare(ClientLevel level, long key, LevelChunkSection section) {
        BareSection bare = BARE.get(key);
        if (bare != null && bare.section == section && ticks - bare.tick < BARE_RECHECK) return true;
        if (section.maybeHas(FrostedLeaves::whitens) && snowsAnywhere(level, key)) return false;
        BARE.put(key, new BareSection(section, ticks));
        return true;
    }

    private static boolean snowsAnywhere(ClientLevel level, long key) {
        Arrays.fill(CELLS, UNKNOWN);
        for (int cell = CELLS.length - 1; cell >= 0; cell--) {
            if (snowsAt(level, key, (cell & 3) << 2, cell >> 4 << 2, (cell >> 2 & 3) << 2)) return true;
        }
        return false;
    }

    private static @Nullable LevelChunkSection section(ClientLevel level, long key) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.x(key), SectionPos.z(key));
        return chunk == null ? null : chunk.getSection(level.getSectionIndexFromSectionY(SectionPos.y(key)));
    }

    private static void remesh(Minecraft minecraft) {
        int range = minecraft.options.getEffectiveRenderDistance() + 1;
        Camera camera = minecraft.gameRenderer.getMainCamera();
        SectionPos center = SectionPos.of(camera.getPosition());
        for (long key : DIRTY) {
            int x = SectionPos.x(key);
            int z = SectionPos.z(key);
            if (Math.abs(x - center.x()) > range || Math.abs(z - center.z()) > range) continue;
            //? if >=26.2 {
            //minecraft.levelExtractor.setSectionDirty(x, SectionPos.y(key), z);
            //?} else
            minecraft.levelRenderer.setSectionDirty(x, SectionPos.y(key), z);
        }
        DIRTY.clear();
    }

    private static boolean isClear(byte[] stages) {
        for (byte stage : stages) {
            if (stage != 0) return false;
        }
        return true;
    }

    private static int index(int x, int y, int z) {
        return y << 8 | z << 4 | x;
    }
}
