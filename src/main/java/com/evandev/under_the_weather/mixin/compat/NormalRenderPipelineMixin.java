package com.evandev.under_the_weather.mixin.compat;

//? if <26.1 {
import com.evandev.under_the_weather.compat.voxy.LodDepth;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.NormalRenderPipeline", remap = false)
public class NormalRenderPipelineMixin {

    @Inject(method = "finish", at = @At("HEAD"))
    private void under_the_weather$captureDepth(@Coerce Object viewport, int framebuffer, int width, int height, CallbackInfo ci) {
        LodDepth.capture(this, viewport);
    }
}
//?}
