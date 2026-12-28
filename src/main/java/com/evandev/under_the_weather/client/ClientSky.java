package com.evandev.under_the_weather.client;

import com.evandev.under_the_weather.client.fog.VolumetricFog;
import com.evandev.under_the_weather.weather.SkyPayload;
import net.minecraft.client.Minecraft;

public class ClientSky {

    public static void receive(SkyPayload payload) {
        CloudBlend.receive(payload.cover(), payload.fast());
        GroundFog.receive(payload.fog(), payload.mist(), payload.fast());
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.level != null) CloudBlend.tick(minecraft, minecraft.level);
        VolumetricFog.tick(minecraft, minecraft.level);
        FrostedLeaves.tick(minecraft, minecraft.level);
    }

    public static void reset() {
        CloudBlend.reset();
        GroundFog.reset();
    }
}
