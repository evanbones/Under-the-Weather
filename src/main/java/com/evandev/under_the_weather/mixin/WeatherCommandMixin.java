package com.evandev.under_the_weather.mixin;

import com.evandev.under_the_weather.weather.SkyData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.WeatherCommand;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WeatherCommand.class)
public class WeatherCommandMixin {

    @Inject(method = {"setClear", "setRain", "setThunder"}, at = @At("HEAD"))
    private static void under_the_weather$fadeQuickly(CommandSourceStack source, int time, CallbackInfoReturnable<Integer> cir) {
        ServerLevel overworld = source.getServer().overworld();
        SkyData.get(overworld).onVanillaCommand(overworld);
    }
}
