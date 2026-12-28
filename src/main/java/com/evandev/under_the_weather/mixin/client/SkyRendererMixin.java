package com.evandev.under_the_weather.mixin.client;

//? if >=26.1 {
/*import com.evandev.under_the_weather.client.Overcast;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float under_the_weather$hideSunBehindClouds(float rain) {
        return Overcast.darken(rain);
    }
}
*///?}
