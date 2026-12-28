package com.evandev.under_the_weather.client.fog;

import com.evandev.under_the_weather.client.GroundFog;
import com.evandev.under_the_weather.compat.IrisCompat;
import com.evandev.under_the_weather.compat.voxy.LodDepth;
import com.evandev.under_the_weather.compat.voxy.LodGround;
import com.evandev.under_the_weather.config.FogQuality;
import com.evandev.under_the_weather.config.ModConfig;
//? if >=26.1 {
/*import com.evandev.under_the_weather.mixin.client.ClientLevelAccessor;
import com.mojang.blaze3d.systems.RenderSystem;
*///?}
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
//? if >=26.1 {
/*import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.dimension.DimensionType;
*///?}
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class VolumetricFog {
    static final float EXTINCTION = 0.075F;
    private static final int FAR_CELLS = 72;
    private static final int MIN_FAR_CELL = 16;
    private static final int MAX_FAR_CELL = 128;
    private static final float SUNSET_GLOW = 0.4F;
    private static final float DAY_GLOW = 0.08F;
    private static final float SUN_HAZE = 0.25F;
    private static final float NIGHT_GLOW = 0.15F;
    private static final float LIGHTNING_FLASH = 0.25F;
    private static final float DRIFT_X = 1.1F;
    private static final float DRIFT_Z = 0.5F;
    private static final float DRIFT_WRAP = 50000.0F;

    private static final FogField NEAR = new FogField("near", 40, 16, 4, 0, false);
    private static final FogField FAR = new FogField("far", FAR_CELLS, 32, 2, 4, true);
    private static final FogUniforms UNIFORMS = new FogUniforms();
    private static float lodDistance;
    private static float drift;
    private static long lastNanos;

    public static boolean enabled() {
        ModConfig config = ModConfig.get();
        return config.fogWeather && config.volumetricFog.volumetric() && !FogPass.hasFailed() && !IrisCompat.isShaderPackInUse();
    }

    public static void tick(Minecraft minecraft, @Nullable ClientLevel level) {
        if (level == null || level.dimension() != Level.OVERWORLD || !enabled()) {
            NEAR.reset();
            FAR.reset();
            return;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 position = camera.getPosition();
        NEAR.tick(level, position);
        lodDistance = LodGround.renderDistance();
        if (lodDistance <= ModConfig.get().volumetricFog.distance) {
            FAR.reset();
            return;
        }
        int cell = Mth.smallestEncompassingPowerOfTwo(Mth.ceil(lodDistance * 2.0F / (FAR_CELLS - 8)));
        FAR.setCell(Math.clamp(cell, MIN_FAR_CELL, MAX_FAR_CELL));
        FAR.tick(level, position);
    }

    public static void render(Minecraft minecraft, Matrix4fc projection, Matrix4fc view, float partialTick) {
        boolean lodDepth = LodDepth.take();
        ClientLevel level = minecraft.level;
        Camera camera = minecraft.gameRenderer.getMainCamera();
        boolean near = NEAR.isVisible();
        boolean far = FAR.isVisible();
        if (level == null || !near && !far || !enabled() || GroundFog.isObscured(camera)) return;

        long now = System.nanoTime();
        drift = (drift + Math.min((now - lastNanos) / 1.0E9F, 0.25F)) % DRIFT_WRAP;
        lastNanos = now;

        FogQuality quality = ModConfig.get().volumetricFog;
        Vec3 position = camera.getPosition();
        FogUniforms uniforms = UNIFORMS;
        projection.mul(view, uniforms.inverse).invert();
        uniforms.lodInverse.set(lodDepth ? LodDepth.inverse() : uniforms.inverse);
        uniforms.lodDepth = lodDepth;
        uniforms.lodZeroToOne = lodDepth && LodDepth.zeroToOne();
        uniforms.noiseOrigin.set((float) (position.x % 65536.0), (float) position.y, (float) (position.z % 65536.0));
        uniforms.cameraY = (float) position.y;
        uniforms.fieldX = NEAR.originX(position);
        uniforms.fieldZ = NEAR.originZ(position);
        uniforms.fieldScale = NEAR.inverseSize();
        uniforms.farFieldX = FAR.originX(position);
        uniforms.farFieldZ = FAR.originZ(position);
        uniforms.farFieldScale = FAR.inverseSize();
        uniforms.distance = quality.distance;
        uniforms.farDistance = far ? lodDistance : 0.0F;
        uniforms.steps = quality.steps;
        uniforms.farSteps = quality.farSteps;
        uniforms.minY = near ? NEAR.minY() : 0.0F;
        uniforms.maxY = near ? NEAR.maxY() : -1.0F;
        uniforms.farMinY = far ? FAR.minY() : 0.0F;
        uniforms.farMaxY = far ? FAR.maxY() : -1.0F;
        uniforms.driftX = drift * DRIFT_X;
        uniforms.driftZ = drift * DRIFT_Z;
        //? if >=26.2 {
        /*uniforms.farDepth = 0.0F;
        uniforms.zeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        *///?} else {
        uniforms.farDepth = 1.0F;
        //? if >=26.1
        //uniforms.zeroToOne = RenderSystem.getDevice().isZZeroToOne();
        //?}
        light(level, camera, uniforms, partialTick);
        FogPass.draw(minecraft, uniforms, NEAR, far ? FAR : NEAR, quality.maxLines);
    }

    private static void light(ClientLevel level, Camera camera, FogUniforms uniforms, float partialTick) {
        float angle = sunAngle(level, camera, partialTick);
        float sunX = -Mth.sin(angle);
        float sunY = Mth.cos(angle);
        float daylight = Math.clamp(sunY * 2.0F + 0.5F, 0.0F, 1.0F);
        float rain = level.getRainLevel(partialTick);
        float clear = 1.0F - rain * 0.8F;
        if (sunY < -0.1F) {
            uniforms.sunDirection.set(-sunX, -sunY, 0.0F);
            uniforms.sunColor.set(0.6F, 0.7F, 1.0F);
            uniforms.sunGlow = NIGHT_GLOW * clear * moonBrightness(level, camera, partialTick);
            uniforms.sunHaze = 0.0F;
        } else {
            Vector4f sunrise = sunriseColor(level, camera, partialTick);
            uniforms.sunDirection.set(sunX, sunY, 0.0F);
            uniforms.sunColor.set(1.0F, 0.92F, 0.8F).lerp(new Vector3f(sunrise.x, sunrise.y, sunrise.z), sunrise.w);
            uniforms.sunGlow = (SUNSET_GLOW * sunrise.w + DAY_GLOW * daylight) * clear;
            uniforms.sunHaze = SUN_HAZE * daylight * clear;
        }

        float storm = 1.0F - level.getThunderLevel(partialTick) * 0.5F;
        float ambient = (daylight * 0.94F + 0.06F) * (1.0F - rain * 0.5F) * storm;
        float ambientBlue = (daylight * 0.91F + 0.09F) * (1.0F - rain * 0.4F) * storm;
        uniforms.ambientColor.set(ambient, ambient, ambientBlue);
        if (camera.getEntity() instanceof LivingEntity living && living.hasEffect(MobEffects.NIGHT_VISION)) {
            uniforms.ambientColor.lerp(new Vector3f(1.0F), GameRenderer.getNightVisionScale(living, partialTick));
        }
        //? if >=26.1 {
        //uniforms.flash = ((ClientLevelAccessor) level).under_the_weather$getSkyFlashTime() > 0 ? LIGHTNING_FLASH : 0.0F;
        //?} else
        uniforms.flash = level.getSkyFlashTime() > 0 ? LIGHTNING_FLASH : 0.0F;
    }

    private static float sunAngle(ClientLevel level, Camera camera, float partialTick) {
        //? if >=26.1 {
        //return camera.attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE, partialTick) * Mth.DEG_TO_RAD;
        //?} else
        return level.getTimeOfDay(partialTick) * Mth.TWO_PI;
    }

    private static float moonBrightness(ClientLevel level, Camera camera, float partialTick) {
        //? if >=26.1 {
        //return DimensionType.MOON_BRIGHTNESS_PER_PHASE[camera.attributeProbe().getValue(EnvironmentAttributes.MOON_PHASE, partialTick).index()];
        //?} else
        return level.getMoonBrightness();
    }

    private static Vector4f sunriseColor(ClientLevel level, Camera camera, float partialTick) {
        //? if >=26.3 {
        //return new Vector4f(camera.attributeProbe().getValue(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, partialTick));
        //?} else if >=26.1 {
        /*int color = camera.attributeProbe().getValue(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, partialTick);
        return new Vector4f(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).div(255.0F);
        *///?} else {
        float[] color = level.effects().getSunriseColor(level.getTimeOfDay(partialTick), partialTick);
        return color == null ? new Vector4f() : new Vector4f(color);
        //?}
    }
}
