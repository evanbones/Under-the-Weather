package com.evandev.under_the_weather.fabric;

//? if fabric {
import com.evandev.under_the_weather.client.ClientSky;
import com.evandev.under_the_weather.weather.SkyPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class UnderTheWeatherFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SkyPayload.TYPE, (payload, context) -> ClientSky.receive(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(ClientSky::reset));
        ClientTickEvents.END_CLIENT_TICK.register(ClientSky::tick);
    }
}
//?}
