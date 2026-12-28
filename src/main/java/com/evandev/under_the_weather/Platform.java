package com.evandev.under_the_weather;

//? if fabric {
import net.fabricmc.loader.api.FabricLoader;
//?} else {
/*import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
*///?}

import java.nio.file.Path;

public class Platform {
    public static boolean isModLoaded(String modId) {
        //? if fabric {
        return FabricLoader.getInstance().isModLoaded(modId);
        //?} else
        //return ModList.get().isLoaded(modId);
    }

    public static Path configDirectory() {
        //? if fabric {
        return FabricLoader.getInstance().getConfigDir();
        //?} else
        //return FMLPaths.CONFIGDIR.get();
    }
}
