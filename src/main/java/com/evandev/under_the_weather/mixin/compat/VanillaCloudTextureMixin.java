package com.evandev.under_the_weather.mixin.compat;

//? if <26.1 {
import com.evandev.under_the_weather.client.CloudBlend;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.evandev.better_cloud_shadows.clouds.VanillaCloudTexture", remap = false)
public class VanillaCloudTextureMixin {

    @ModifyReturnValue(method = "alphaAt", at = @At("RETURN"))
    private static float under_the_weather$shadeBlendedClouds(float alpha, int x, int z) {
        return CloudBlend.active() ? CloudBlend.alphaAt(x, z) : alpha;
    }

    @ModifyReturnValue(method = "signature", at = @At("RETURN"))
    private static long under_the_weather$followCloudChanges(long signature) {
        return signature * 31 + CloudBlend.version();
    }
}
//?}
