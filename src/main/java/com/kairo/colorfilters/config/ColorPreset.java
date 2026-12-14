package com.kairo.colorfilters.config;

public enum ColorPreset {
    VANILLA("Vanilla", 0.0f, 1.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f),
    VIBRANT("Vibrant", 0.65f, 1.28f, 1.04f, 1.16f, 0.06f, 0.12f, -0.06f, 1.04f, 0.25f),
    PVP("PvP", 0.45f, 1.20f, 1.12f, 1.18f, 0.0f, 0.08f, 0.26f, 1.18f, 0.45f),
    CRISP("Crisp", 0.22f, 1.08f, 1.02f, 1.14f, -0.02f, 0.06f, 0.04f, 1.02f, 0.75f),
    WARM("Warm", 0.30f, 1.10f, 1.03f, 1.08f, 0.42f, 0.05f, 0.04f, 1.03f, 0.15f),
    COOL("Cool", 0.28f, 1.08f, 1.02f, 1.10f, -0.42f, 0.08f, 0.02f, 1.02f, 0.15f),
    CINEMATIC("Cinematic", 0.18f, 0.92f, 0.92f, 1.32f, -0.08f, -0.18f, -0.24f, 0.94f, 0.30f),
    CUSTOM("Custom", 0.0f, 1.0f, 1.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f);

    public static final ColorPreset[] SELECTABLE_PRESETS = {
        VIBRANT, PVP, CRISP, WARM, COOL, CINEMATIC, VANILLA
    };

    private final String displayName;
    private final float vibrance;
    private final float saturation;
    private final float brightness;
    private final float contrast;
    private final float temperature;
    private final float highlights;
    private final float shadows;
    private final float gamma;
    private final float sharpness;

    ColorPreset(
        String displayName,
        float vibrance,
        float saturation,
        float brightness,
        float contrast,
        float temperature,
        float highlights,
        float shadows,
        float gamma,
        float sharpness
    ) {
        this.displayName = displayName;
        this.vibrance = vibrance;
        this.saturation = saturation;
        this.brightness = brightness;
        this.contrast = contrast;
        this.temperature = temperature;
        this.highlights = highlights;
        this.shadows = shadows;
        this.gamma = gamma;
        this.sharpness = sharpness;
    }

    public String getDisplayName() {
        return displayName;
    }

    public float getVibrance() {
        return vibrance;
    }

    public float getSaturation() {
        return saturation;
    }

    public float getBrightness() {
        return brightness;
    }

    public float getContrast() {
        return contrast;
    }

    public float getTemperature() {
        return temperature;
    }

    public float getHighlights() {
        return highlights;
    }

    public float getShadows() {
        return shadows;
    }

    public float getGamma() {
        return gamma;
    }

    public float getSharpness() {
        return sharpness;
    }

    public ColorPreset nextSelectable() {
        for (int i = 0; i < SELECTABLE_PRESETS.length; i++) {
            if (SELECTABLE_PRESETS[i] == this) {
                return SELECTABLE_PRESETS[(i + 1) % SELECTABLE_PRESETS.length];
            }
        }
        return SELECTABLE_PRESETS[0];
    }

    public static ColorPreset fromName(String name) {
        if (name == null || name.isBlank()) {
            return VANILLA;
        }
        for (ColorPreset preset : values()) {
            if (preset.name().equalsIgnoreCase(name) || preset.displayName.equalsIgnoreCase(name)) {
                return preset;
            }
        }
        return VANILLA;
    }
}
