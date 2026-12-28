package com.evandev.under_the_weather.mixin;

//? if fabric {
import net.fabricmc.loader.api.FabricLoader;
//?} else {
/*import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
*///?}
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class UnderTheWeatherMixinPlugin implements IMixinConfigPlugin {

    @Override
    public List<String> getMixins() {
        List<String> mixins = new ArrayList<>();
        if (MixinEnvironment.getCurrentEnvironment().getSide() != MixinEnvironment.Side.CLIENT) return mixins;
        //? if >=26.1 {
        //if (isPresent("cirrus")) mixins.add("compat.CirrusShaderMixin");
        //?} else {
        if (isPresent("better_cloud_shadows")) {
            mixins.add("compat.VanillaCloudTextureMixin");
            if (isPresent("cirrus")) mixins.add("compat.CirrusBridgeMixin");
        }
        if (isPresent("cirrus")) {
            mixins.add("compat.CirrusCloudRendererMixin");
            mixins.add("compat.ProgramMixin");
        }
        if (isPresent("sodium")) mixins.add("compat.SodiumCloudRendererMixin");
        if (isPresent("voxy") || isPresent("roxy")) mixins.add("compat.NormalRenderPipelineMixin");
        //?}
        return mixins;
    }

    private static boolean isPresent(String modId) {
        //? if fabric {
        return FabricLoader.getInstance().isModLoaded(modId);
        //?} else if >=26.1 {
        //return FMLLoader.getCurrent().getLoadingModList().getModFileById(modId) != null;
        //?} else
        //return LoadingModList.get().getModFileById(modId) != null;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
