package com.evandev.under_the_weather.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
//? if >=26.1 {
/*import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.util.ARGB;
*///?}

public class DynamicImage {
    private final NativeImage pixels;
    //? if >=26.4 {
    //private final TextureResources texture;
    //?} else
    private final DynamicTexture texture;

    public DynamicImage(ResourceLocation id, int width, int height) {
        pixels = new NativeImage(width, height, true);
        //? if >=26.4 {
        /*texture = TextureResources.from2dImage(id::toString, pixels);
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
        *///?} else {
        //? if >=26.1 {
        //texture = new DynamicTexture(id::toString, pixels);
        //?} else
        texture = new DynamicTexture(pixels);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        //?}
    }

    public static int get(NativeImage image, int x, int y) {
        //? if >=26.1 {
        //return ARGB.toABGR(image.getPixel(x, y));
        //?} else
        return image.getPixelRGBA(x, y);
    }

    public void set(int x, int y, int abgr) {
        //? if >=26.1 {
        //pixels.setPixelABGR(x, y, abgr);
        //?} else
        pixels.setPixelRGBA(x, y, abgr);
    }

    public NativeImage pixels() {
        return pixels;
    }

    public void upload() {
        //? if >=26.4 {
        //pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        //?} else
        texture.upload();
    }

    //? if >=26.4 {
    /*public GpuTextureView view() {
        return texture.textureView();
    }
    *///?} else if >=26.1 {
    /*public GpuTextureView view() {
        return texture.getTextureView();
    }
    *///?} else {
    public int glId() {
        return texture.getId();
    }
    //?}
}
