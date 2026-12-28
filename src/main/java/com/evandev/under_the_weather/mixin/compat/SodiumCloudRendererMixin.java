package com.evandev.under_the_weather.mixin.compat;

//? if <26.1 {
import com.evandev.under_the_weather.client.CloudBlend;
import com.evandev.under_the_weather.compat.SodiumClouds;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.immediate.CloudRenderer", remap = false)
public class SodiumCloudRendererMixin {
    @Unique
    private long under_the_weather$version;
    @Unique
    private boolean under_the_weather$changed;

    @Inject(method = "render", at = @At("HEAD"))
    private void under_the_weather$blendClouds(CallbackInfo ci) {
        if (!CloudBlend.active() || under_the_weather$version == CloudBlend.version()) return;
        under_the_weather$version = CloudBlend.version();
        under_the_weather$changed = SodiumClouds.replaceTexture(this, CloudBlend.pixels());
    }

    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/Objects;equals(Ljava/lang/Object;Ljava/lang/Object;)Z"))
    private boolean under_the_weather$rebuildClouds(boolean upToDate) {
        boolean changed = under_the_weather$changed;
        under_the_weather$changed = false;
        return upToDate && !changed;
    }

    @Inject(method = "reload", at = @At("RETURN"))
    private void under_the_weather$replaceReloadedClouds(CallbackInfo ci) {
        under_the_weather$version = 0;
    }
}
//?}
