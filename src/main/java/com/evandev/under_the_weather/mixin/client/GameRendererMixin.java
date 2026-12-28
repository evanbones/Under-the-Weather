package com.evandev.under_the_weather.mixin.client;

import com.evandev.under_the_weather.client.fog.VolumetricFog;
//? if >=26.1
//import com.llamalad7.mixinextras.sugar.Local;
//? if <26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
//? if >=26.1
//import net.minecraft.client.renderer.state.GameRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
//? if >=26.1 {
/*import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;
    //? if >=26.1 {
    /*@Shadow
    @Final
    private GameRenderState gameRenderState;
    *///?}

    //? if >=26.1 {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel", shift = At.Shift.AFTER))
    private void under_the_weather$renderFog(CallbackInfo ci, @Local(ordinal = 0) Matrix4f projection) {
        VolumetricFog.render(minecraft, projection, gameRenderState.levelRenderState.cameraRenderState.viewRotationMatrix, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
    *///?} else {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private void under_the_weather$renderFog(LevelRenderer levelRenderer, DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera, GameRenderer renderer,
                                             LightTexture lightTexture, Matrix4f view, Matrix4f projection, Operation<Void> original) {
        original.call(levelRenderer, deltaTracker, renderBlockOutline, camera, renderer, lightTexture, view, projection);
        VolumetricFog.render(minecraft, projection, view, deltaTracker.getGameTimeDeltaPartialTick(false));
    }
    //?}
}
