package com.evandev.under_the_weather.compat.voxy;

import com.evandev.under_the_weather.Constants;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

class VoxyAccess {
    private static final float BLOCKS_PER_SECTION = 512.0F;

    private final Field config;
    private final Field sectionRenderDistance;
    private final MethodHandle isRenderingEnabled;
    private final MethodHandle engineOf;
    private final MethodHandle isLive;
    private final MethodHandle acquireRef;
    private final MethodHandle releaseRef;
    private final MethodHandle getMapper;
    private final MethodHandle acquireIfExists;
    private final MethodHandle getIndex;
    private final MethodHandle getVoxels;
    private final MethodHandle release;
    private final MethodHandle isAir;
    private final MethodHandle getBlockId;
    private final MethodHandle getBiomeId;
    private final MethodHandle getState;
    private final MethodHandle getBiomeEntries;
    private final Field biomeName;

    private VoxyAccess() throws ReflectiveOperationException {
        Class<?> configClass = Class.forName("me.cortex.voxy.client.config.VoxyConfig");
        Class<?> engine = Class.forName("me.cortex.voxy.common.world.WorldEngine");
        Class<?> section = Class.forName("me.cortex.voxy.common.world.WorldSection");
        Class<?> mapper = Class.forName("me.cortex.voxy.common.world.other.Mapper");
        config = configClass.getField("CONFIG");
        sectionRenderDistance = configClass.getField("sectionRenderDistance");
        isRenderingEnabled = handle(configClass, "isRenderingEnabled", MethodType.methodType(boolean.class, Object.class));
        engineOf = handle(Class.forName("me.cortex.voxy.commonImpl.WorldIdentifier"), "ofEngineNullable", MethodType.methodType(Object.class, Level.class), Level.class);
        isLive = handle(engine, "isLive", MethodType.methodType(boolean.class, Object.class));
        acquireRef = handle(engine, "acquireRef", MethodType.methodType(void.class, Object.class));
        releaseRef = handle(engine, "releaseRef", MethodType.methodType(void.class, Object.class));
        getMapper = handle(engine, "getMapper", MethodType.methodType(Object.class, Object.class));
        acquireIfExists = handle(engine, "acquireIfExists", MethodType.methodType(Object.class, Object.class, int.class, int.class, int.class, int.class), int.class, int.class, int.class, int.class);
        getIndex = handle(section, "getIndex", MethodType.methodType(int.class, int.class, int.class, int.class), int.class, int.class, int.class);
        getVoxels = handle(section, "_unsafeGetRawDataArray", MethodType.methodType(long[].class, Object.class));
        release = handle(section, "release", MethodType.methodType(void.class, Object.class));
        isAir = handle(mapper, "isAir", MethodType.methodType(boolean.class, long.class), long.class);
        getBlockId = handle(mapper, "getBlockId", MethodType.methodType(int.class, long.class), long.class);
        getBiomeId = handle(mapper, "getBiomeId", MethodType.methodType(int.class, long.class), long.class);
        getState = handle(mapper, "getBlockStateFromBlockId", MethodType.methodType(BlockState.class, Object.class, int.class), int.class);
        getBiomeEntries = handle(mapper, "getBiomeEntries", MethodType.methodType(Object[].class, Object.class));
        biomeName = Class.forName("me.cortex.voxy.common.world.other.Mapper$BiomeEntry").getField("biome");
    }

    static @Nullable VoxyAccess find() {
        try {
            return new VoxyAccess();
        } catch (ClassNotFoundException e) {
            return null;
        } catch (ReflectiveOperationException | LinkageError e) {
            Constants.LOG.warn("Voxy has changed, fog won't reach its distant terrain", e);
            return null;
        }
    }

    private static MethodHandle handle(Class<?> owner, String name, MethodType type, Class<?>... parameters) throws ReflectiveOperationException {
        return MethodHandles.publicLookup().unreflect(owner.getMethod(name, parameters)).asType(type);
    }

    float renderDistance() throws Throwable {
        Object current = config.get(null);
        if (current == null || !(boolean) isRenderingEnabled.invokeExact(current)) return 0.0F;
        return ((Number) sectionRenderDistance.get(current)).floatValue() * BLOCKS_PER_SECTION;
    }

    @Nullable Object acquireEngine(Level level) throws Throwable {
        Object engine = (Object) engineOf.invokeExact(level);
        if (engine == null || !(boolean) isLive.invokeExact(engine)) return null;
        acquireRef.invokeExact(engine);
        return engine;
    }

    void releaseEngine(Object engine) {
        try {
            releaseRef.invokeExact(engine);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    Object mapper(Object engine) throws Throwable {
        return (Object) getMapper.invokeExact(engine);
    }

    @Nullable Object acquireSection(Object engine, int lod, int x, int y, int z) throws Throwable {
        return (Object) acquireIfExists.invokeExact(engine, lod, x, y, z);
    }

    void releaseSection(Object section) throws Throwable {
        release.invoke(section);
    }

    long[] voxels(Object section) throws Throwable {
        return (long[]) getVoxels.invokeExact(section);
    }

    int voxelIndex(int x, int y, int z) throws Throwable {
        return (int) getIndex.invokeExact(x, y, z);
    }

    @Nullable BlockState state(Object mapper, long voxel) throws Throwable {
        return (boolean) isAir.invokeExact(voxel) ? null : (BlockState) getState.invokeExact(mapper, (int) getBlockId.invokeExact(voxel));
    }

    int biome(long voxel) throws Throwable {
        return (int) getBiomeId.invokeExact(voxel);
    }

    String[] biomeIds(Object mapper) throws Throwable {
        Object[] entries = (Object[]) getBiomeEntries.invokeExact(mapper);
        String[] ids = new String[entries.length];
        for (int i = 0; i < ids.length; i++) ids[i] = (String) biomeName.get(entries[i]);
        return ids;
    }
}
