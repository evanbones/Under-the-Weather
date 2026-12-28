package com.evandev.under_the_weather.compat;

import com.evandev.under_the_weather.Constants;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

public class IrisCompat {
    private static final @Nullable MethodHandle SHADER_PACK_IN_USE = find();

    public static boolean isShaderPackInUse() {
        if (SHADER_PACK_IN_USE == null) return false;
        try {
            return (boolean) SHADER_PACK_IN_USE.invoke();
        } catch (Throwable e) {
            return false;
        }
    }

    private static @Nullable MethodHandle find() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            MethodHandle handle = MethodHandles.publicLookup().unreflect(api.getMethod("isShaderPackInUse"));
            return handle.bindTo(api.getMethod("getInstance").invoke(null));
        } catch (ClassNotFoundException e) {
            return null;
        } catch (ReflectiveOperationException | LinkageError e) {
            Constants.LOG.warn("Could not reach Iris, volumetric fog may clash with shader packs", e);
            return null;
        }
    }
}
