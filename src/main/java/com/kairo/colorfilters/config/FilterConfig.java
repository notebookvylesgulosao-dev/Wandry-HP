package com.kairo.colorfilters.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.MathHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FilterConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("ColorFilters");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("colorfilters.json");

    public static final boolean DEFAULT_MOD_ENABLED = true;
    public static final boolean DEFAULT_WHOLE_SCREEN = false;
    public static final boolean DEFAULT_TOGGLE_MESSAGES = true;
    public static final ColorPreset DEFAULT_PRESET = ColorPreset.VANILLA;

    public static final float DEFAULT_VIBRANCE = 0.0f;
    public static final float DEFAULT_SATURATION = 1.0f;
    public static final float DEFAULT_BRIGHTNESS = 1.0f;
    public static final float DEFAULT_CONTRAST = 1.0f;
    public static final float DEFAULT_TEMPERATURE = 0.0f;
    public static final float DEFAULT_HIGHLIGHTS = 0.0f;
    public static final float DEFAULT_SHADOWS = 0.0f;
    public static final float DEFAULT_GAMMA = 1.0f;
    public static final float DEFAULT_SHARPNESS = 0.0f;

    public static final float MIN_VIBRANCE = -1.0f, MAX_VIBRANCE = 1.0f;
    public static final float MIN_SATURATION = 0.0f, MAX_SATURATION = 2.0f;
    public static final float MIN_BRIGHTNESS = 0.2f, MAX_BRIGHTNESS = 2.0f;
    public static final float MIN_CONTRAST = 0.2f, MAX_CONTRAST = 2.0f;
    public static final float MIN_TEMPERATURE = -1.0f, MAX_TEMPERATURE = 1.0f;
    public static final float MIN_HIGHLIGHTS = -1.0f, MAX_HIGHLIGHTS = 1.0f;
    public static final float MIN_SHADOWS = -1.0f, MAX_SHADOWS = 1.0f;
    public static final float MIN_GAMMA = 0.2f, MAX_GAMMA = 2.2f;
    public static final float MIN_SHARPNESS = 0.0f, MAX_SHARPNESS = 1.0f;

    public boolean modEnabled = DEFAULT_MOD_ENABLED;
    public float sharpness = DEFAULT_SHARPNESS;
    public boolean wholeScreen = DEFAULT_WHOLE_SCREEN;
    public boolean toggleMessages = DEFAULT_TOGGLE_MESSAGES;
    public String selectedPreset = DEFAULT_PRESET.name();

    public float vibrance = DEFAULT_VIBRANCE;
    public float saturation = DEFAULT_SATURATION;
    public float brightness = DEFAULT_BRIGHTNESS;
    public float contrast = DEFAULT_CONTRAST;
    public float temperature = DEFAULT_TEMPERATURE;
    public float highlights = DEFAULT_HIGHLIGHTS;
    public float shadows = DEFAULT_SHADOWS;
    public float gamma = DEFAULT_GAMMA;

    private static FilterConfig instance;

    public static FilterConfig getInstance() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public FilterConfig copy() {
        FilterConfig clone = new FilterConfig();
        clone.copyFrom(this);
        return clone;
    }

    public void copyFrom(FilterConfig other) {
        this.modEnabled = other.modEnabled;
        this.sharpness = other.sharpness;
        this.wholeScreen = other.wholeScreen;
        this.toggleMessages = other.toggleMessages;
        this.selectedPreset = other.selectedPreset;

        this.vibrance = other.vibrance;
        this.saturation = other.saturation;
        this.brightness = other.brightness;
        this.contrast = other.contrast;
        this.temperature = other.temperature;
        this.highlights = other.highlights;
        this.shadows = other.shadows;
        this.gamma = other.gamma;
        this.sanitize();
    }

    public ColorPreset getPresetEnum() {
        return ColorPreset.fromName(this.selectedPreset);
    }

    public void applyPreset(ColorPreset preset) {
        if (preset == null || preset == ColorPreset.CUSTOM) {
            return;
        }
        this.selectedPreset = preset.name();
        this.vibrance = preset.getVibrance();
        this.saturation = preset.getSaturation();
        this.brightness = preset.getBrightness();
        this.contrast = preset.getContrast();
        this.temperature = preset.getTemperature();
        this.highlights = preset.getHighlights();
        this.shadows = preset.getShadows();
        this.gamma = preset.getGamma();
        this.sharpness = preset.getSharpness();
        this.sanitize();
    }

    public void resetToVanilla() {
        applyPreset(ColorPreset.VANILLA);
    }

    public void markCustomIfModified() {
        ColorPreset preset = getPresetEnum();
        if (preset == ColorPreset.CUSTOM) {
            return;
        }
        if (!approxEquals(vibrance, preset.getVibrance())
            || !approxEquals(saturation, preset.getSaturation())
            || !approxEquals(brightness, preset.getBrightness())
            || !approxEquals(contrast, preset.getContrast())
            || !approxEquals(temperature, preset.getTemperature())
            || !approxEquals(highlights, preset.getHighlights())
            || !approxEquals(shadows, preset.getShadows())
            || !approxEquals(gamma, preset.getGamma())
            || !approxEquals(sharpness, preset.getSharpness())) {
            this.selectedPreset = ColorPreset.CUSTOM.name();
        }
    }

    public boolean isIdentityPass() {
        return approxEquals(vibrance, 0.0f)
            && approxEquals(saturation, 1.0f)
            && approxEquals(brightness, 1.0f)
            && approxEquals(contrast, 1.0f)
            && approxEquals(temperature, 0.0f)
            && approxEquals(highlights, 0.0f)
            && approxEquals(shadows, 0.0f)
            && approxEquals(gamma, 1.0f)
            && approxEquals(sharpness, 0.0f);
    }

    public void sanitize() {
        vibrance = clampFinite(vibrance, MIN_VIBRANCE, MAX_VIBRANCE, DEFAULT_VIBRANCE);
        saturation = clampFinite(saturation, MIN_SATURATION, MAX_SATURATION, DEFAULT_SATURATION);
        brightness = clampFinite(brightness, MIN_BRIGHTNESS, MAX_BRIGHTNESS, DEFAULT_BRIGHTNESS);
        contrast = clampFinite(contrast, MIN_CONTRAST, MAX_CONTRAST, DEFAULT_CONTRAST);
        temperature = clampFinite(temperature, MIN_TEMPERATURE, MAX_TEMPERATURE, DEFAULT_TEMPERATURE);
        highlights = clampFinite(highlights, MIN_HIGHLIGHTS, MAX_HIGHLIGHTS, DEFAULT_HIGHLIGHTS);
        shadows = clampFinite(shadows, MIN_SHADOWS, MAX_SHADOWS, DEFAULT_SHADOWS);
        gamma = clampFinite(gamma, MIN_GAMMA, MAX_GAMMA, DEFAULT_GAMMA);
        sharpness = clampFinite(sharpness, MIN_SHARPNESS, MAX_SHARPNESS, DEFAULT_SHARPNESS);
        if (selectedPreset == null || selectedPreset.isBlank()) {
            selectedPreset = DEFAULT_PRESET.name();
        }
    }

    private static float clampFinite(float val, float min, float max, float fallback) {
        if (!Float.isFinite(val)) {
            return fallback;
        }
        return MathHelper.clamp(val, min, max);
    }

    private static boolean approxEquals(float a, float b) {
        return Math.abs(a - b) < 0.002f;
    }

    public static FilterConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                FilterConfig loaded = GSON.fromJson(reader, FilterConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    return loaded;
                }
            } catch (IOException | JsonParseException e) {
                LOGGER.error("Failed to read Color Filters config from {}", CONFIG_PATH, e);
            }
        }
        FilterConfig fresh = new FilterConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        sanitize();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save Color Filters config to {}", CONFIG_PATH, e);
        }
    }
}
