package com.kairo.colorfilters.render;

import com.kairo.colorfilters.config.FilterConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectPass;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

public final class FilterShaderManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("ColorFilters");
    private static final Identifier SHADER_ID = Identifier.of("colorfilters", "shaders/post/color_filters.json");

    private static PostEffectProcessor processor;
    private static List<PostEffectPass> cachedPasses = Collections.emptyList();
    private static int lastWidth = -1;
    private static int lastHeight = -1;
    private static boolean loadFailed = false;

    private FilterShaderManager() {
    }

    public static void renderPostProcess(float tickDelta, boolean isWholeScreenStage) {
        FilterConfig config = FilterConfig.getInstance();
        if (!config.modEnabled || config.isIdentityPass()) {
            return;
        }
        if (config.wholeScreen != isWholeScreenStage) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getFramebuffer() == null || client.world == null) {
            return;
        }

        if (!ensureLoaded(client)) {
            return;
        }

        int width = client.getFramebuffer().textureWidth;
        int height = client.getFramebuffer().textureHeight;
        if (width <= 0 || height <= 0) {
            return;
        }

        if (width != lastWidth || height != lastHeight) {
            processor.setupDimensions(width, height);
            lastWidth = width;
            lastHeight = height;
        }

        updateUniforms(config);

        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();

        processor.render(tickDelta);

        client.getFramebuffer().beginWrite(false);
    }

    private static void updateUniforms(FilterConfig config) {
        for (PostEffectPass pass : cachedPasses) {
            if (pass == null || pass.getProgram() == null) {
                continue;
            }
            setUniform(pass, "Vibrance", config.vibrance);
            setUniform(pass, "Saturation", config.saturation);
            setUniform(pass, "Brightness", config.brightness);
            setUniform(pass, "Contrast", config.contrast);
            setUniform(pass, "Temperature", config.temperature);
            setUniform(pass, "Highlights", config.highlights);
            setUniform(pass, "Shadows", config.shadows);
            setUniform(pass, "Gamma", config.gamma);
            setUniform(pass, "Sharpness", config.sharpness);
        }
    }

    private static void setUniform(PostEffectPass pass, String name, float value) {
        var uniform = pass.getProgram().getUniformByName(name);
        if (uniform != null) {
            uniform.set(value);
        }
    }

    private static boolean ensureLoaded(MinecraftClient client) {
        if (processor != null) {
            return true;
        }
        if (loadFailed) {
            return false;
        }
        try {
            processor = new PostEffectProcessor(
                client.getTextureManager(),
                client.getResourceManager(),
                client.getFramebuffer(),
                SHADER_ID
            );
            lastWidth = client.getFramebuffer().textureWidth;
            lastHeight = client.getFramebuffer().textureHeight;
            processor.setupDimensions(lastWidth, lastHeight);
            cachedPasses = extractPasses(processor);
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to load Color Filters post-processing shader", e);
            loadFailed = true;
            close();
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<PostEffectPass> extractPasses(PostEffectProcessor effect) {
        for (Field field : PostEffectProcessor.class.getDeclaredFields()) {
            if (List.class.isAssignableFrom(field.getType())) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(effect);
                    if (value instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof PostEffectPass) {
                        return (List<PostEffectPass>) list;
                    }
                } catch (ReflectiveOperationException ignored) {
                }
            }
        }
        return Collections.emptyList();
    }

    public static void onResourceReload() {
        loadFailed = false;
        close();
    }

    public static void close() {
        if (processor != null) {
            processor.close();
            processor = null;
        }
        cachedPasses = Collections.emptyList();
        lastWidth = -1;
        lastHeight = -1;
    }
}
