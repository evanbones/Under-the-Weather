package com.evandev.under_the_weather.neoforge;

//? if neoforge {
/*import com.evandev.under_the_weather.Constants;
import com.evandev.under_the_weather.Platform;
import com.evandev.under_the_weather.client.ClientSky;
import com.evandev.under_the_weather.config.ConfigScreen;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class UnderTheWeatherNeoForgeClient {

    public UnderTheWeatherNeoForgeClient(ModContainer container) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientSky.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientSky.reset());
        if (Platform.isModLoaded("yet_another_config_lib_v3")) {
            container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> ConfigScreen.create(parent));
        }
    }
}
*///?}
