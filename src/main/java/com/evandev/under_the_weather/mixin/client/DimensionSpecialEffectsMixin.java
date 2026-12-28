package com.evandev.under_the_weather.mixin.client;

//? if <26.1 {
import com.evandev.under_the_weather.config.ModConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DimensionSpecialEffects.class)
public class DimensionSpecialEffectsMixin {

    @ModifyReturnValue(method = "getCloudHeight", at = @At("RETURN"))
    private float under_the_weather$offsetClouds(float height) {
        return (Object) this instanceof DimensionSpecialEffects.OverworldEffects ? height + ModConfig.get().cloudHeightOffset : height;
    }
}
//?}
