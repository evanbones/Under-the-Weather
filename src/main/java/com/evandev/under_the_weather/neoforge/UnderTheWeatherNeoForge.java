package com.evandev.under_the_weather.neoforge;

//? if neoforge {
/*import com.evandev.under_the_weather.CommonClass;
import com.evandev.under_the_weather.Constants;
import com.evandev.under_the_weather.client.ClientSky;
import com.evandev.under_the_weather.weather.SkyData;
import com.evandev.under_the_weather.weather.SkyPayload;
import com.evandev.under_the_weather.weather.WeatherCommands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Constants.MOD_ID)
public class UnderTheWeatherNeoForge {

    public UnderTheWeatherNeoForge(IEventBus eventBus) {
        eventBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(this::onServerTick);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> WeatherCommands.register(event.getDispatcher()));

        CommonClass.init();
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(SkyPayload.TYPE, SkyPayload.CODEC, (payload, context) -> ClientSky.receive(payload));
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SkyData.get(player.level().getServer().overworld()).sendTo(player);
    }

    private void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.tickRateManager().runsNormally()) SkyData.get(server.overworld()).tick(server.overworld());
    }
}
*///?}
