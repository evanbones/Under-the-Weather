package com.evandev.under_the_weather.client.fog;

import com.evandev.under_the_weather.Constants;
//? if >=26.1 {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.MappableRingBuffer;

import java.util.Optional;
*///?} else {
import com.evandev.under_the_weather.compat.voxy.LodDepth;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL33C;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
//?}
//? if >=26.2 {
/*import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
*///?} else if >=26.1 {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import java.util.OptionalInt;
*///?}
//? if >=26.3 && <26.4 {
//import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//?} else if >=26.1
//import com.mojang.blaze3d.pipeline.RenderPipeline;
//? if >=26.4
//import net.minecraft.client.renderer.RenderPassLayouts;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

class FogPass {
    private static final String[] MARCH_SAMPLERS = {"DepthSampler", "FieldColors", "FieldHeights", "FarFieldColors", "FarFieldHeights", "LodDepthSampler"};
    private static final String[] UPSAMPLE_SAMPLERS = {"FogSampler", "DepthSampler", "LodDepthSampler"};
    private static @Nullable TextureTarget buffer;

    //? if >=26.1 {
    /*private static final RenderPipeline MARCH = pipeline("volumetric_fog", MARCH_SAMPLERS, false);
    private static final RenderPipeline MARCH_BLENDED = pipeline("volumetric_fog", MARCH_SAMPLERS, true);
    private static final RenderPipeline UPSAMPLE = pipeline("volumetric_fog_upsample", UPSAMPLE_SAMPLERS, true);
    private static final MappableRingBuffer UNIFORM_BUFFER = new MappableRingBuffer(() -> "Under the Weather fog", GpuBuffer.USAGE_MAP_WRITE | GpuBuffer.USAGE_UNIFORM, FogUniforms.SIZE);

    static boolean hasFailed() {
        return false;
    }

    static void draw(Minecraft minecraft, FogUniforms uniforms, FogField near, FogField far, int maxLines) {
        writeUniforms(uniforms);
        RenderTarget main = mainTarget(minecraft);
        GpuTextureView depth = main.getDepthTextureView();
        GpuTextureView[] textures = {depth, near.colors().view(), near.heights().view(), far.colors().view(), far.heights().view(), depth};
        int divisor = Mth.positiveCeilDiv(main.height, maxLines);
        if (divisor <= 1) {
            pass(MARCH_BLENDED, main.getColorTextureView(), MARCH_SAMPLERS, textures);
        } else {
            TextureTarget low = buffer(Mth.positiveCeilDiv(main.width, divisor), Mth.positiveCeilDiv(main.height, divisor));
            pass(MARCH, low.getColorTextureView(), MARCH_SAMPLERS, textures);
            pass(UPSAMPLE, main.getColorTextureView(), UPSAMPLE_SAMPLERS, low.getColorTextureView(), depth, depth);
        }
        UNIFORM_BUFFER.rotate();
    }

    private static void writeUniforms(FogUniforms uniforms) {
        //? if >=26.2 {
        /^try (GpuBufferSlice.MappedView view = UNIFORM_BUFFER.currentBuffer().map(false, true)) {
        ^///?} else {
        try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(UNIFORM_BUFFER.currentBuffer(), false, true)) {
        //?}
            uniforms.write(view.data());
        }
    }

    private static RenderTarget mainTarget(Minecraft minecraft) {
        //? if >=26.2 {
        /^return minecraft.gameRenderer.mainRenderTarget();
        ^///?} else {
        return minecraft.getMainRenderTarget();
        //?}
    }

    private static TextureTarget buffer(int width, int height) {
        if (buffer == null) {
            //? if >=26.3 {
            /^buffer = new TextureTarget("Under the Weather fog", width, height, GpuFormat.RGBA8_UNORM, null);
            ^///?} else if >=26.2 {
            /^buffer = new TextureTarget("Under the Weather fog", width, height, false, GpuFormat.RGBA8_UNORM);
            ^///?} else {
            buffer = new TextureTarget("Under the Weather fog", width, height, false);
            //?}
        } else if (buffer.width != width || buffer.height != height) {
            buffer.resize(width, height);
        }
        return buffer;
    }

    private static void pass(RenderPipeline pipeline, GpuTextureView target, String[] samplers, GpuTextureView... textures) {
        //? if >=26.4 {
        /^try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Under the Weather fog", RenderPassLayouts.COLOR_ONLY, target)) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
        ^///?} else if >=26.3 {
        /^try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Under the Weather fog", target, Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
        ^///?} else if >=26.2 {
        /^try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Under the Weather fog", target, Optional.empty())) {
            pass.setPipeline(pipeline);
        ^///?} else {
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Under the Weather fog", target, OptionalInt.empty())) {
            pass.setPipeline(pipeline);
        //?}
            pass.setUniform("Fog", UNIFORM_BUFFER.currentBuffer());
            for (int i = 0; i < samplers.length; i++) {
                FilterMode filter = samplers[i].startsWith("Fi") || samplers[i].startsWith("Far") ? FilterMode.LINEAR : FilterMode.NEAREST;
                //? if >=26.3 {
                /^pass.setUniform(samplers[i], textures[i], RenderSystem.getSamplerCache().getClampToEdge(filter));
                ^///?} else {
                pass.bindTexture(samplers[i], textures[i], RenderSystem.getSamplerCache().getClampToEdge(filter));
                //?}
            }
            //? if >=26.2 {
            /^pass.draw(3, 1, 0, 0);
            ^///?} else {
            pass.draw(0, 3);
            //?}
        }
    }

    private static RenderPipeline pipeline(String shader, String[] samplers, boolean blended) {
        Optional<BlendFunction> blend = blended ? Optional.of(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA) : Optional.empty();
        int mask = blended ? ColorTargetState.WRITE_COLOR : ColorTargetState.WRITE_ALL;
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(Constants.id("pipeline/" + shader + (blended ? "_blended" : "")))
                .withVertexShader(Constants.id("core/fullscreen"))
                .withFragmentShader(Constants.id("core/" + shader));
        //? if >=26.2 {
        /^BindGroupLayout.Builder layout = BindGroupLayout.builder().withUniform("Fog", UniformType.UNIFORM_BUFFER);
        //? if >=26.3 {
        for (String sampler : samplers) layout.withUniform(sampler, UniformType.COMBINED_IMAGE_SAMPLER);
        //?} else {
        for (String sampler : samplers) layout.withSampler(sampler);
        //?}
        builder.withBindGroupLayout(layout.build()).withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
        ^///?} else {
        builder.withUniform("Fog", UniformType.UNIFORM_BUFFER).withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        for (String sampler : samplers) builder.withSampler(sampler);
        //?}
        //? if >=26.3 {
        /^builder.withShaderDefine("USES_VERTEX_INDEX");
        ^///?}
        //? if >=26.2 && <26.4 {
        /^builder.withColorTargetState(new ColorTargetState(blend, GpuFormat.RGBA8_UNORM, mask));
        ^///?} else {
        builder.withColorTargetState(new ColorTargetState(blend, mask));
        //?}
        return builder.build();
    }
    *///?} else {
    private static final int UNIFORM_BINDING = 7;
    private static boolean loaded;
    private static boolean failed;
    private static int march;
    private static int upsample;
    private static int uniformBuffer;
    private static int vertexArray;
    private static int mainFramebuffer;
    private static final ByteBuffer UNIFORM_DATA = BufferUtils.createByteBuffer(FogUniforms.SIZE);

    static boolean hasFailed() {
        return failed;
    }

    static void draw(Minecraft minecraft, FogUniforms uniforms, FogField near, FogField far, int maxLines) {
        if (!loaded) load(minecraft);
        if (failed) return;

        int previousProgram = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
        BufferUploader.invalidate();
        GlStateManager._glBindVertexArray(vertexArray);
        uniforms.write(UNIFORM_DATA.clear());
        GL33C.glBindBufferBase(GL33C.GL_UNIFORM_BUFFER, UNIFORM_BINDING, uniformBuffer);
        GL33C.glBufferData(GL33C.GL_UNIFORM_BUFFER, UNIFORM_DATA.flip(), GL33C.GL_STREAM_DRAW);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        RenderTarget main = minecraft.getMainRenderTarget();
        int depth = main.getDepthTextureId();
        int lodDepth = uniforms.lodDepth ? LodDepth.texture() : depth;
        int divisor = Mth.positiveCeilDiv(main.height, maxLines);
        int[] textures = {depth, near.colors().glId(), near.heights().glId(), far.colors().glId(), far.heights().glId(), lodDepth};
        for (int i = 1; i < 5; i++) smooth(textures[i]);
        if (divisor <= 1) {
            bindMain(main);
            pass(march, textures);
        } else {
            TextureTarget low = buffer(Mth.positiveCeilDiv(main.width, divisor), Mth.positiveCeilDiv(main.height, divisor));
            low.bindWrite(true);
            RenderSystem.disableBlend();
            pass(march, textures);
            bindMain(main);
            pass(upsample, low.getColorTextureId(), depth, lodDepth);
        }

        main.bindWrite(true);
        RenderSystem.activeTexture(GL33C.GL_TEXTURE0);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        GL33C.glBindBuffer(GL33C.GL_UNIFORM_BUFFER, 0);
        GlStateManager._glBindVertexArray(0);
        GlStateManager._glUseProgram(previousProgram);
    }

    private static void bindMain(RenderTarget main) {
        GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, mainFramebuffer);
        GlStateManager._glFramebufferTexture2D(GL33C.GL_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0, GL33C.GL_TEXTURE_2D, main.getColorTextureId(), 0);
        RenderSystem.viewport(0, 0, main.width, main.height);
        RenderSystem.colorMask(true, true, true, false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
    }

    private static TextureTarget buffer(int width, int height) {
        if (buffer == null) buffer = new TextureTarget(width, height, false, Minecraft.ON_OSX);
        else if (buffer.width != width || buffer.height != height) buffer.resize(width, height, Minecraft.ON_OSX);
        return buffer;
    }

    private static void pass(int program, int... textures) {
        GlStateManager._glUseProgram(program);
        for (int i = 0; i < textures.length; i++) {
            RenderSystem.activeTexture(GL33C.GL_TEXTURE0 + i);
            RenderSystem.bindTexture(textures[i]);
        }
        GL33C.glDrawArrays(GL33C.GL_TRIANGLES, 0, 3);
    }

    private static void smooth(int texture) {
        RenderSystem.activeTexture(GL33C.GL_TEXTURE0);
        RenderSystem.bindTexture(texture);
        RenderSystem.texParameter(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR);
        RenderSystem.texParameter(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
        RenderSystem.texParameter(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
        RenderSystem.texParameter(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
    }

    private static void load(Minecraft minecraft) {
        loaded = true;
        try {
            march = program(minecraft, "volumetric_fog", MARCH_SAMPLERS);
            upsample = program(minecraft, "volumetric_fog_upsample", UPSAMPLE_SAMPLERS);
            uniformBuffer = GL33C.glGenBuffers();
            vertexArray = GL33C.glGenVertexArrays();
            mainFramebuffer = GL33C.glGenFramebuffers();
        } catch (IOException | IllegalStateException e) {
            failed = true;
            Constants.LOG.error("Volumetric fog is unavailable, using simple fog instead", e);
        }
    }

    private static int program(Minecraft minecraft, String name, String[] samplers) throws IOException {
        int vertex = shader(minecraft, GL33C.GL_VERTEX_SHADER, "fullscreen.vsh");
        int fragment = shader(minecraft, GL33C.GL_FRAGMENT_SHADER, name + ".fsh");
        int program = GL33C.glCreateProgram();
        GL33C.glAttachShader(program, vertex);
        GL33C.glAttachShader(program, fragment);
        GL33C.glLinkProgram(program);
        GL33C.glDeleteShader(vertex);
        GL33C.glDeleteShader(fragment);
        if (GL33C.glGetProgrami(program, GL33C.GL_LINK_STATUS) == GL33C.GL_FALSE) throw new IllegalStateException(name + ": " + GL33C.glGetProgramInfoLog(program));

        int previous = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
        GL33C.glUseProgram(program);
        GL33C.glUniformBlockBinding(program, GL33C.glGetUniformBlockIndex(program, "Fog"), UNIFORM_BINDING);
        for (int i = 0; i < samplers.length; i++) GL33C.glUniform1i(GL33C.glGetUniformLocation(program, samplers[i]), i);
        GL33C.glUseProgram(previous);
        return program;
    }

    private static int shader(Minecraft minecraft, int type, String file) throws IOException {
        try (InputStream stream = minecraft.getResourceManager().open(Constants.id("shaders/core/" + file))) {
            int shader = GL33C.glCreateShader(type);
            GL33C.glShaderSource(shader, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            GL33C.glCompileShader(shader);
            if (GL33C.glGetShaderi(shader, GL33C.GL_COMPILE_STATUS) == GL33C.GL_FALSE) throw new IllegalStateException(file + ": " + GL33C.glGetShaderInfoLog(shader));
            return shader;
        }
    }
    //?}
}
