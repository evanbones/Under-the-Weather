package com.evandev.under_the_weather.client;

import com.evandev.under_the_weather.client.fog.VolumetricFog;
import com.evandev.under_the_weather.config.FogQuality;
import com.evandev.under_the_weather.config.ModConfig;
import com.evandev.under_the_weather.weather.LevelTime;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;

public class GroundFog {
    private static final float FADE_SECONDS = 60.0F;
    private static final float FAST_FADE_SECONDS = 15.0F;
    private static final float MIST_FADE_SECONDS = 20.0F;
    private static final float SHELTER_FADE_SECONDS = 3.0F;
    private static final long FAST_WINDOW_NANOS = 15_000_000_000L;
    private static final float FOG_TOP = 30.0F;
    private static final float FOG_FALLOFF = 10.0F;
    private static final float FOG_END = 80.0F;
    private static final float MIST_TOP = 3.0F;
    private static final float MIST_FALLOFF = 4.0F;
    private static final float MIST_END = 160.0F;
    private static final float FOG_TINT = 0.75F;
    private static final float MIST_TINT = 0.35F;
    private static final float GLOW = 1.1F;
    private static final Vector3f TINT = new Vector3f(0.78F, 0.80F, 0.82F);

    private static boolean fogTarget;
    private static boolean mistTarget;
    private static long fastUntil;
    private static long lastNanos;
    private static float fogProgress;
    private static float mistProgress;
    private static float fog;
    private static float mist;
    private static float underground;
    private static float cameraDensity;
    private static float cameraFogEnd;

    public static void receive(boolean fog, boolean mist, boolean fast) {
        fogTarget = fog;
        mistTarget = mist;
        if (fast) fastUntil = System.nanoTime() + FAST_WINDOW_NANOS;
    }

    public static void reset() {
        fogTarget = false;
        mistTarget = false;
        clear();
    }

    private static void clear() {
        fogProgress = 0.0F;
        mistProgress = 0.0F;
        fog = 0.0F;
        mist = 0.0F;
        cameraDensity = 0.0F;
        lastNanos = 0;
    }

    public static float fog() {
        return fog;
    }

    public static float mist() {
        return mist;
    }

    public static void update(ClientLevel level, Camera camera) {
        if (ModConfig.get().volumetricFog == FogQuality.OFF) {
            clear();
            return;
        }
        long now = System.nanoTime();
        boolean snap = lastNanos == 0;
        float seconds = Math.min((now - lastNanos) / 1.0E9F, 1.0F);
        lastNanos = now;

        boolean enabled = ModConfig.get().fogWeather && level.dimension() == Level.OVERWORLD;
        float fogGoal = enabled && fogTarget ? 1.0F : 0.0F;
        float mistGoal = enabled && mistTarget ? 1.0F : 0.0F;
        float shelterGoal = Math.clamp(1.0F - level.getBrightness(LightLayer.SKY, camera.getBlockPosition()) / 8.0F, 0.0F, 1.0F);
        fogProgress = snap ? fogGoal : Mth.approach(fogProgress, fogGoal, seconds / (now < fastUntil ? FAST_FADE_SECONDS : FADE_SECONDS));
        mistProgress = snap ? mistGoal : Mth.approach(mistProgress, mistGoal, seconds / MIST_FADE_SECONDS);
        underground = snap ? shelterGoal : Mth.approach(underground, shelterGoal, seconds / SHELTER_FADE_SECONDS);
        fog = smooth(fogProgress);
        mist = smooth(mistProgress) * dawn(LevelTime.ofDay(level)) * (1.0F - fog);

        float y = (float) camera.getPosition().y - level.getSeaLevel();
        float fogDensity = fog * density(y - FOG_TOP, FOG_FALLOFF);
        float mistDensity = mist * density(y - MIST_TOP, MIST_FALLOFF);
        float total = fogDensity + mistDensity;
        cameraDensity = (1.0F - underground) * Math.max(fogDensity, mistDensity);
        cameraFogEnd = total > 0.0F ? Mth.lerp(fogDensity / total, MIST_END, FOG_END) : MIST_END;
    }

    public static boolean affects(Camera camera) {
        return fog + mist > 0.0F && !isObscured(camera);
    }

    public static boolean isObscured(Camera camera) {
        if (camera.getFluidInCamera() != FogType.NONE) return true;
        return camera.getEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
    }

    public static float fogStart(float start) {
        return VolumetricFog.enabled() ? start : Mth.lerp(cameraDensity, start, Math.min(start, 0.0F));
    }

    public static float fogEnd(float end) {
        return VolumetricFog.enabled() ? end : Mth.lerp(cameraDensity, end, Math.min(end, cameraFogEnd));
    }

    public static Vector3f tint(float red, float green, float blue) {
        if (VolumetricFog.enabled()) return new Vector3f(red, green, blue);
        float amount = (1.0F - underground) * Math.max(fog * FOG_TINT, mist * MIST_TINT);
        float scale = GLOW * luminance(red, green, blue) / luminance(TINT.x, TINT.y, TINT.z);
        return new Vector3f(red, green, blue).lerp(new Vector3f(TINT).mul(scale), amount);
    }

    public static float dawn(float timeOfDay) {
        float time = timeOfDay - 22500.0F;
        if (time < 0.0F) time += LevelTime.DAY;
        if (time < 1000.0F) return smooth(time / 1000.0F);
        if (time < 2500.0F) return 1.0F;
        return 1.0F - smooth(Math.min((time - 2500.0F) / 2500.0F, 1.0F));
    }

    public static float night(float timeOfDay) {
        return smooth(Math.clamp((timeOfDay - 12500.0F) / 1000.0F, 0.0F, 1.0F)) * (1.0F - smooth(Math.clamp((timeOfDay - 22500.0F) / 1000.0F, 0.0F, 1.0F)));
    }

    private static float smooth(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    private static float density(float above, float falloff) {
        return above <= 0.0F ? 1.0F : (float) Math.exp(-above / falloff);
    }

    private static float luminance(float red, float green, float blue) {
        return 0.2126F * red + 0.7152F * green + 0.0722F * blue;
    }
}
