package com.evandev.under_the_weather.mixin.client;

//? if >=26.1 {
/*import net.minecraft.client.renderer.CloudRenderer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CloudRenderer.class)
public interface CloudRendererAccessor {

    @Accessor("texture")
    CloudRenderer.@Nullable TextureData under_the_weather$getTexture();

    @Accessor("texture")
    void under_the_weather$setTexture(CloudRenderer.TextureData texture);
}
*///?}
