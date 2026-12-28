package com.evandev.under_the_weather.fabric;

//? if fabric {
import com.evandev.under_the_weather.CommonClass;
import com.evandev.under_the_weather.weather.SkyData;
import com.evandev.under_the_weather.weather.SkyPayload;
import com.evandev.under_the_weather.weather.WeatherCommands;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class UnderTheWeatherFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        //? if >=26.1 {
        //PayloadTypeRegistry.clientboundPlay().register(SkyPayload.TYPE, SkyPayload.CODEC);
        //?} else
        PayloadTypeRegistry.playS2C().register(SkyPayload.TYPE, SkyPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> SkyData.get(server.overworld()).sendTo(listener.player));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.tickRateManager().runsNormally()) SkyData.get(server.overworld()).tick(server.overworld());
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> WeatherCommands.register(dispatcher));

        CommonClass.init();
    }
}
//?}
