package com.evandev.under_the_weather.mixin.compat;

//? if <26.1 {
import com.evandev.under_the_weather.client.CloudBlend;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.jvn.cirrus.client.CirrusCloudRenderer")
public class CirrusCloudRendererMixin {

    @ModifyArg(method = "cloudTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;getTexture(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/texture/AbstractTexture;"))
    private ResourceLocation under_the_weather$blendClouds(ResourceLocation texture) {
        return CloudBlend.texture(texture);
    }

    @ModifyArg(method = "renderSunMask", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V"))
    private ResourceLocation under_the_weather$blendSunMask(ResourceLocation texture) {
        return CloudBlend.texture(texture);
    }
}
//?}
