package com.evandev.under_the_weather.mixin.compat;

//? if <26.1 {
import com.evandev.under_the_weather.client.Overcast;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.evandev.better_cloud_shadows.compat.cirrus.CirrusBridge")
public class CirrusBridgeMixin {

    @ModifyExpressionValue(method = "field", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private static float under_the_weather$shadeUnderClouds(float rain) {
        return Overcast.darken(rain);
    }
}
//?}
