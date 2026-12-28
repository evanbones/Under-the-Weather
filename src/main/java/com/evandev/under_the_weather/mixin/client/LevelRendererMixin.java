package com.evandev.under_the_weather.mixin.client;

//? if <26.1 {
import com.evandev.under_the_weather.client.CloudBlend;
import com.evandev.under_the_weather.client.Overcast;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Shadow
    @Final
    protected static ResourceLocation CLOUDS_LOCATION;

    @WrapMethod(method = "renderSky")
    private void under_the_weather$darkenSky(Matrix4f view, Matrix4f projection, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, Operation<Void> original) {
        Overcast.enter();
        try {
            original.call(view, projection, partialTick, camera, isFoggy, skyFogSetup);
        } finally {
            Overcast.exit();
        }
    }

    @Inject(method = "renderClouds", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getShader()Lnet/minecraft/client/renderer/ShaderInstance;"))
    private void under_the_weather$blendClouds(CallbackInfo ci) {
        RenderSystem.setShaderTexture(0, CloudBlend.texture(CLOUDS_LOCATION));
    }
}
//?}
