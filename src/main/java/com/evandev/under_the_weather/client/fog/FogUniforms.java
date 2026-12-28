package com.evandev.under_the_weather.client.fog;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.ByteBuffer;

class FogUniforms {
    static final int SIZE = 2 * 64 + 10 * 16;

    final Matrix4f inverse = new Matrix4f();
    final Matrix4f lodInverse = new Matrix4f();
    final Vector3f noiseOrigin = new Vector3f();
    final Vector3f sunDirection = new Vector3f();
    final Vector3f sunColor = new Vector3f();
    final Vector3f ambientColor = new Vector3f();
    float cameraY;
    float fieldX, fieldZ, fieldScale;
    float farFieldX, farFieldZ, farFieldScale;
    float distance, farDistance;
    float steps, farSteps;
    float sunGlow, sunHaze, flash;
    float minY, maxY, farMinY, farMaxY;
    float driftX, driftZ;
    float farDepth;
    boolean zeroToOne;
    boolean lodDepth;
    boolean lodZeroToOne;

    void write(ByteBuffer buffer) {
        inverse.get(0, buffer);
        lodInverse.get(64, buffer);
        buffer.position(128);
        put(buffer, noiseOrigin.x, noiseOrigin.y, noiseOrigin.z, cameraY);
        put(buffer, fieldX, fieldZ, fieldScale, farFieldScale);
        put(buffer, farFieldX, farFieldZ, distance, farDistance);
        put(buffer, sunDirection.x, sunDirection.y, sunDirection.z, sunGlow);
        put(buffer, sunColor.x, sunColor.y, sunColor.z, sunHaze);
        put(buffer, ambientColor.x, ambientColor.y, ambientColor.z, flash);
        put(buffer, minY, maxY, farMinY, farMaxY);
        put(buffer, driftX, driftZ, steps, farSteps);
        put(buffer, FogField.MIN_Y, FogField.RANGE_Y, VolumetricFog.EXTINCTION, Math.max(distance, farDistance));
        put(buffer, farDepth, zeroToOne ? 1.0F : 0.0F, lodDepth ? 1.0F : 0.0F, lodZeroToOne ? 1.0F : 0.0F);
    }

    private static void put(ByteBuffer buffer, float x, float y, float z, float w) {
        buffer.putFloat(x).putFloat(y).putFloat(z).putFloat(w);
    }
}
