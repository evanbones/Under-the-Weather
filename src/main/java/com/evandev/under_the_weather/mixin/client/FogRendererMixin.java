package com.evandev.under_the_weather.mixin.client;

import com.evandev.under_the_weather.client.GroundFog;
//? if >=26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
*///?} else {
import com.evandev.under_the_weather.client.Overcast;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.renderer.FogRenderer;
//?}
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
//? if <26.1
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
//? if <26.1 {
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

@Mixin(FogRenderer.class)
public class FogRendererMixin {

    //? if >=26.1 {
    /*@ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private FogData under_the_weather$addGroundFog(FogData fog, @Local(argsOnly = true) Camera camera, @Local(argsOnly = true) ClientLevel level) {
        GroundFog.update(level, camera);
        if (!GroundFog.affects(camera)) return fog;
        fog.environmentalStart = GroundFog.fogStart(fog.environmentalStart);
        fog.environmentalEnd = GroundFog.fogEnd(fog.environmentalEnd);
        fog.skyEnd = GroundFog.fogEnd(fog.skyEnd);
        fog.cloudEnd = GroundFog.fogEnd(fog.cloudEnd);
        Vector3f color = GroundFog.tint(fog.color.x, fog.color.y, fog.color.z);
        fog.color.set(color, fog.color.w);
        return fog;
    }
    *///?} else {
    @Shadow
    private static float fogRed;
    @Shadow
    private static float fogGreen;
    @Shadow
    private static float fogBlue;

    @WrapMethod(method = "setupColor")
    private static void under_the_weather$tintFog(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Operation<Void> original) {
        Overcast.enter();
        try {
            original.call(camera, partialTick, level, renderDistance, darkenWorldAmount);
        } finally {
            Overcast.exit();
        }
        GroundFog.update(level, camera);
        if (!GroundFog.affects(camera)) return;
        Vector3f color = GroundFog.tint(fogRed, fogGreen, fogBlue);
        fogRed = color.x;
        fogGreen = color.y;
        fogBlue = color.z;
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0F);
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void under_the_weather$thickenFog(Camera camera, FogRenderer.FogMode mode, float farPlaneDistance, boolean thickFog, float partialTick, CallbackInfo ci) {
        if (mode != FogRenderer.FogMode.FOG_TERRAIN || !GroundFog.affects(camera)) return;
        float end = RenderSystem.getShaderFogEnd();
        float thickened = GroundFog.fogEnd(end);
        if (thickened >= end) return;
        RenderSystem.setShaderFogStart(GroundFog.fogStart(RenderSystem.getShaderFogStart()));
        RenderSystem.setShaderFogEnd(thickened);
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
    }
    //?}
}
