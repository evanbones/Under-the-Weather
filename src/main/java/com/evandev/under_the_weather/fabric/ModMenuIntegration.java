package com.evandev.under_the_weather.fabric;

//? if fabric {
import com.evandev.under_the_weather.Platform;
import com.evandev.under_the_weather.config.ConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> Platform.isModLoaded("yet_another_config_lib_v3") ? ConfigScreen.create(parent) : null;
    }
}
//?}
