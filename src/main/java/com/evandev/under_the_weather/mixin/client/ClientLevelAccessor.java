package com.evandev.under_the_weather.mixin.client;

//? if >=26.1 {
/*import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientLevel.class)
public interface ClientLevelAccessor {

    @Invoker("getSkyFlashTime")
    int under_the_weather$getSkyFlashTime();
}
*///?}
