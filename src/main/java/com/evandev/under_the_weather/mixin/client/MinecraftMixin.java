package com.evandev.under_the_weather.mixin.client;

import com.evandev.under_the_weather.client.CloudBlend;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;

@Mixin(Minecraft.class)
public class MinecraftMixin {

    @ModifyReturnValue(method = "reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"))
    private CompletableFuture<Void> under_the_weather$reloadClouds(CompletableFuture<Void> reload) {
        return reload.thenRunAsync(CloudBlend::reload, (Minecraft) (Object) this);
    }
}
