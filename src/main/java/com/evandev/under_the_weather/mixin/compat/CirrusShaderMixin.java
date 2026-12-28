package com.evandev.under_the_weather.mixin.compat;

//? if >=26.1 {
/*import com.evandev.under_the_weather.client.CloudBlend;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.jvn.cirrus.client.render.CirrusShader", remap = false)
public class CirrusShaderMixin {

    @ModifyReturnValue(method = "texture", at = @At("RETURN"))
    private ResourceLocation under_the_weather$blendClouds(ResourceLocation texture) {
        return texture == null ? null : CloudBlend.texture(texture);
    }
}
*///?}
