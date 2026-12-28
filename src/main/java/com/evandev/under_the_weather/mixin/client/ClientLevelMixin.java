package com.evandev.under_the_weather.mixin.client;

//? if <26.1 {
import com.evandev.under_the_weather.client.Overcast;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {

    @WrapMethod(method = "getSkyDarken")
    private float under_the_weather$darkenLight(float partialTick, Operation<Float> original) {
        Overcast.enter();
        try {
            return original.call(partialTick);
        } finally {
            Overcast.exit();
        }
    }

    @WrapMethod(method = "getSkyColor")
    private Vec3 under_the_weather$darkenSky(Vec3 pos, float partialTick, Operation<Vec3> original) {
        Overcast.enter();
        try {
            return original.call(pos, partialTick);
        } finally {
            Overcast.exit();
        }
    }

    @WrapMethod(method = "getCloudColor")
    private Vec3 under_the_weather$darkenClouds(float partialTick, Operation<Vec3> original) {
        Overcast.enter();
        try {
            return original.call(partialTick);
        } finally {
            Overcast.exit();
        }
    }
}
//?}
