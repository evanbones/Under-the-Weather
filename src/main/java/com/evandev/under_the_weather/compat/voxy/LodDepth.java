package com.evandev.under_the_weather.compat.voxy;

import com.evandev.under_the_weather.Constants;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class LodDepth {
    private static final Matrix4f INVERSE = new Matrix4f();
    private static int texture;
    private static boolean zeroToOne;
    private static boolean fresh;
    private static boolean failed;

    public static void capture(Object pipeline, Object viewport) {
        if (failed) return;
        try {
            Object depth = invoke(field(pipeline, "fb"), "getDepthTex");
            if (depth == null) return;
            texture = (int) field(depth, "id");
            ((Matrix4fc) field(viewport, "MVP")).invert(INVERSE);
            zeroToOne = (boolean) invoke(field(pipeline, "properties"), "isZero2One");
            fresh = true;
        } catch (ReflectiveOperationException e) {
            failed = true;
            Constants.LOG.warn("Voxy has changed, fog may not line up with its distant terrain", e);
        }
    }

    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!field.getName().equals(name)) continue;
                field.setAccessible(true);
                return field.get(owner);
            }
        }
        throw new NoSuchFieldException(owner.getClass().getName() + "." + name);
    }

    private static Object invoke(Object owner, String name) throws ReflectiveOperationException {
        Method method = owner.getClass().getMethod(name);
        method.setAccessible(true);
        return method.invoke(owner);
    }

    public static boolean take() {
        boolean available = fresh;
        fresh = false;
        return available;
    }

    public static int texture() {
        return texture;
    }

    public static Matrix4f inverse() {
        return INVERSE;
    }

    public static boolean zeroToOne() {
        return zeroToOne;
    }
}
