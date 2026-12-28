package com.evandev.under_the_weather.mixin.client;

//? if >=26.1 {
/*import com.evandev.under_the_weather.client.Overcast;
import com.evandev.under_the_weather.config.ModConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.WeatherAttributes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnvironmentAttributeSystem.class)
public class EnvironmentAttributeSystemMixin {

    @WrapOperation(method = /^? if >=26.3 {^//^"addDynamicLayers"^//^?} else {^/"addDefaultLayers"/^?}^/, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/WeatherAttributes;addBuiltinLayers(Lnet/minecraft/world/attribute/EnvironmentAttributeSystem$Builder;Lnet/minecraft/world/attribute/WeatherAttributes$WeatherAccess;)V"))
    private static void under_the_weather$darkenUnderClouds(EnvironmentAttributeSystem.Builder builder, WeatherAttributes.WeatherAccess weather, Operation<Void> original, @Local(argsOnly = true) Level level) {
        if (!level.isClientSide()) {
            original.call(builder, weather);
            return;
        }
        original.call(builder, new WeatherAttributes.WeatherAccess() {
            @Override
            public float rainLevel() {
                return Overcast.darken(weather.rainLevel());
            }

            @Override
            public float thunderLevel() {
                return weather.thunderLevel();
            }
        });
        if (level.dimension() == Level.OVERWORLD) builder.addTimeBasedLayer(EnvironmentAttributes.CLOUD_HEIGHT, (height, tick) -> height + ModConfig.get().cloudHeightOffset);
    }
}
*///?}
