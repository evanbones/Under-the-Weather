package com.evandev.under_the_weather.compat;

//? if <26.1 {
import com.evandev.under_the_weather.Constants;
import com.mojang.blaze3d.platform.NativeImage;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class SodiumClouds {
    private static boolean failed;

    public static boolean replaceTexture(Object renderer, NativeImage pixels) {
        if (failed) return false;
        try {
            Field texture = renderer.getClass().getDeclaredField("textureData");
            Method load = texture.getType().getDeclaredMethod("load", NativeImage.class);
            texture.setAccessible(true);
            load.setAccessible(true);
            texture.set(renderer, load.invoke(null, pixels));
            return true;
        } catch (ReflectiveOperationException e) {
            failed = true;
            Constants.LOG.warn("Sodium has changed, its clouds won't follow the cloud cover", e);
            return false;
        }
    }
}
//?}
