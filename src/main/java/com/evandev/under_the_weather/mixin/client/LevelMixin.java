package com.evandev.under_the_weather.mixin.client;

//? if <26.1 {
import com.evandev.under_the_weather.client.Overcast;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
public class LevelMixin {
    @Shadow
    @Final
    public boolean isClientSide;

    @ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
    private float under_the_weather$darkenUnderClouds(float rain) {
        return isClientSide ? Overcast.scoped(rain) : rain;
    }
}
//?}
