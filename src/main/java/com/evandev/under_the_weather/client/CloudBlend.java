package com.evandev.under_the_weather.client;

import com.evandev.under_the_weather.Constants;
import com.evandev.under_the_weather.config.ModConfig;
//? if >=26.1
//import com.evandev.under_the_weather.mixin.client.CloudRendererAccessor;
import com.evandev.under_the_weather.weather.CloudCover;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=26.1
//import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
//? if >=26.1
//import java.util.Arrays;
import java.util.Optional;

public class CloudBlend {
    public static final ResourceLocation TEXTURE = Constants.id("dynamic/clouds");
    public static final ResourceLocation VANILLA_TEXTURE = ResourceLocation.withDefaultNamespace("textures/environment/clouds.png");
    private static final ResourceLocation MOSTLY_CLEAR_TEXTURE = Constants.id("textures/environment/clouds_mostly_clear.png");
    private static final ResourceLocation CLOUDY_TEXTURE = Constants.id("textures/environment/clouds_cloudy.png");
    private static final float OVERCAST_RAIN = 0.8F;
    private static final int FAST_WINDOW_TICKS = 100;

    private static CloudCover received = CloudCover.PARTLY_CLOUDY;
    private static boolean awaitingSync = true;
    private static boolean snap = true;

    private static int[] @Nullable [] sources;
    private static boolean sourcesFailed;
    private static int width;
    private static int height;

    private static @Nullable DynamicImage image;
    private static int @Nullable [] composed;
    private static int[] from;
    private static CloudCover target = CloudCover.PARTLY_CLOUDY;
    private static float fromOvercast;
    private static float progress = 1.0F;
    private static float composedAmount = -1.0F;
    private static float fadeTicks = 800.0F;
    private static long version;
    private static int ticks;
    private static int fastUntil;

    public static void receive(CloudCover cover, boolean fast) {
        received = cover;
        if (fast) fastUntil = ticks + FAST_WINDOW_TICKS;
        if (awaitingSync) snap = true;
        awaitingSync = false;
    }

    public static void reset() {
        received = CloudCover.PARTLY_CLOUDY;
        target = CloudCover.PARTLY_CLOUDY;
        fromOvercast = 0.0F;
        progress = 1.0F;
        awaitingSync = true;
        snap = true;
    }

    public static void reload() {
        sources = null;
        sourcesFailed = false;
    }

    public static boolean active() {
        ClientLevel level = Minecraft.getInstance().level;
        return composed != null && level != null && level.dimensionType().hasSkyLight();
    }

    public static ResourceLocation texture(ResourceLocation original) {
        return active() && original.equals(VANILLA_TEXTURE) ? TEXTURE : original;
    }

    //? if <26.1 {
    public static NativeImage pixels() {
        return image.pixels();
    }
    //?}

    public static float alphaAt(int x, int z) {
        return (composed[Math.floorMod(z, height) * width + Math.floorMod(x, width)] >>> 24) / 255.0F;
    }

    public static long version() {
        return active() ? version : 0;
    }

    public static float overcastRain() {
        float at = progress;
        //? if <26.1
        if (at < 1.0F) at = Math.min(1.0F, at + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false) / fadeTicks);
        return OVERCAST_RAIN * overcast(at);
    }

    public static void tick(Minecraft minecraft, ClientLevel level) {
        if (!loadSources(minecraft.getResourceManager())) return;
        ticks++;

        CloudCover wanted = level.getRainLevel(1.0F) > 0.0F ? CloudCover.CLOUDY : received;
        if (!ModConfig.get().cloudCover) wanted = CloudCover.PARTLY_CLOUDY;
        if (image == null || composed == null) {
            image = new DynamicImage(TEXTURE, width, height);
            composed = new int[width * height];
            from = new int[width * height];
            snap = true;
        }
        if (snap) {
            snap = false;
            target = wanted;
            fromOvercast = target.overcast();
            progress = 1.0F;
            composedAmount = -1.0F;
        } else if (wanted != target) {
            System.arraycopy(composed, 0, from, 0, composed.length);
            fromOvercast = overcast(progress);
            target = wanted;
            fadeTicks = 20.0F * (ticks < fastUntil ? ModConfig.get().commandCloudFadeSeconds : ModConfig.get().cloudFadeSeconds);
            progress = fadeTicks <= 0.0F ? 1.0F : 0.0F;
            composedAmount = -1.0F;
        }

        if (progress < 1.0F && !minecraft.isPaused()) progress = Math.min(1.0F, progress + 1.0F / fadeTicks);
        float amount = ease(progress);
        if (amount == composedAmount) return;
        composedAmount = amount;
        compose(amount);
        //? if >=26.1
        //rebuildCells(minecraft);
    }

    private static float overcast(float at) {
        return Mth.lerp(ease(at), fromOvercast, target.overcast());
    }

    private static float ease(float at) {
        return at * at * (3.0F - 2.0F * at);
    }

    private static void compose(float amount) {
        int[] to = sources[target.ordinal()];
        for (int i = 0; i < composed.length; i++) {
            composed[i] = blend(from[i], to[i], amount);
            image.set(i % width, i / width, composed[i]);
        }
        image.upload();
        version++;
    }

    private static int blend(int from, int to, float amount) {
        if (amount >= 1.0F) return to;
        int fromAlpha = from >>> 24;
        int toAlpha = to >>> 24;
        int color = fromAlpha == 0 ? to : toAlpha == 0 || amount < 0.5F ? from : to;
        return Math.round(Mth.lerp(amount, fromAlpha, toAlpha)) << 24 | color & 0xFFFFFF;
    }

    //? if >=26.1 {
    /*private static void rebuildCells(Minecraft minecraft) {
        long[] cells = new long[width * height];
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                if (!filled(x, z)) continue;
                cells[z * width + x] = (long) (composed[z * width + x] | 0xFF000000) << 4
                        | (filled(x, z - 1) ? 0 : 8) | (filled(x + 1, z) ? 0 : 4) | (filled(x, z + 1) ? 0 : 2) | (filled(x - 1, z) ? 0 : 1);
            }
        }
        CloudRenderer renderer = minecraft.levelRenderer.getCloudRenderer();
        CloudRendererAccessor accessor = (CloudRendererAccessor) renderer;
        CloudRenderer.TextureData current = accessor.under_the_weather$getTexture();
        if (current != null && Arrays.equals(current.cells(), cells)) return;
        accessor.under_the_weather$setTexture(new CloudRenderer.TextureData(cells, width, height));
        renderer.markForRebuild();
    }

    private static boolean filled(int x, int z) {
        x = Math.floorMod(x, width);
        z = Math.floorMod(z, height);
        int alpha = composed[z * width + x] >>> 24;
        return alpha >= (composedAmount < 1.0F ? 10 + 235 * threshold(x, z) : 10);
    }

    private static float threshold(int x, int z) {
        int cellX = x >> 2;
        int cellZ = z >> 2;
        float smooth = (float) Mth.lerp2((x & 3) / 4.0F, (z & 3) / 4.0F, random(cellX, cellZ), random(cellX + 1, cellZ), random(cellX, cellZ + 1), random(cellX + 1, cellZ + 1));
        return smooth * 0.75F + random(x + 7919, z) * 0.25F;
    }

    private static float random(int x, int z) {
        int hash = x * 374761393 + z * 668265263;
        hash = (hash ^ hash >>> 13) * 1274126177;
        return ((hash ^ hash >>> 16) & 0xFFFF) / 65535.0F;
    }
    *///?}

    private static boolean loadSources(ResourceManager resources) {
        if (sources != null) return true;
        if (sourcesFailed) return false;

        int[] partlyCloudy = read(resources, VANILLA_TEXTURE, true);
        if (partlyCloudy == null) {
            sourcesFailed = true;
            return false;
        }
        int[] clear = new int[partlyCloudy.length];
        int[] mostlyClear = read(resources, MOSTLY_CLEAR_TEXTURE, false);
        int[] cloudy = read(resources, CLOUDY_TEXTURE, false);
        sources = new int[][]{clear, mostlyClear == null ? clear : mostlyClear, partlyCloudy, cloudy == null ? partlyCloudy : cloudy};
        if (composed != null && composed.length != partlyCloudy.length) composed = null;
        snap = true;
        return true;
    }

    private static int @Nullable [] read(ResourceManager resources, ResourceLocation location, boolean setsSize) {
        Optional<Resource> resource = resources.getResource(location);
        if (resource.isEmpty()) return null;
        try (InputStream stream = resource.get().open(); NativeImage source = NativeImage.read(stream)) {
            if (setsSize) {
                width = source.getWidth();
                height = source.getHeight();
            }
            int[] pixels = new int[width * height];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = DynamicImage.get(source, i % width * source.getWidth() / width, i / width * source.getHeight() / height);
            }
            return pixels;
        } catch (IOException e) {
            Constants.LOG.error("Failed to read the cloud texture {}", location, e);
            return null;
        }
    }
}
