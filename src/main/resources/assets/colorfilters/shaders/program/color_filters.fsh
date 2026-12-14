#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;

uniform float Vibrance;
uniform float Saturation;
uniform float Brightness;
uniform float Contrast;
uniform float Temperature;
uniform float Highlights;
uniform float Shadows;
uniform float Gamma;
uniform float Sharpness;

in vec2 texCoord;
out vec4 fragColor;

float getLuminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

// Contrast-Adaptive Sharpening (CAS-inspired) to avoid ringing/halos
vec3 applyAdaptiveSharpness(sampler2D tex, vec2 uv, vec2 texelSize, float amount) {
    vec3 center = texture(tex, uv).rgb;
    if (amount <= 0.0001) {
        return center;
    }

    vec3 north = texture(tex, uv + vec2(0.0, -texelSize.y)).rgb;
    vec3 south = texture(tex, uv + vec2(0.0,  texelSize.y)).rgb;
    vec3 east  = texture(tex, uv + vec2( texelSize.x, 0.0)).rgb;
    vec3 west  = texture(tex, uv + vec2(-texelSize.x, 0.0)).rgb;

    vec3 minNeighbor = min(center, min(min(north, south), min(east, west)));
    vec3 maxNeighbor = max(center, max(max(north, south), max(east, west)));

    vec3 contrastRange = maxNeighbor - minNeighbor;
    vec3 adaptivePeak = clamp(min(minNeighbor, 1.0 - maxNeighbor) / max(maxNeighbor, vec3(1e-4)), 0.0, 1.0);
    vec3 weight = -0.18 * amount * sqrt(adaptivePeak) * (1.0 - contrastRange * 0.35);

    vec3 blurSum = north + south + east + west;
    vec3 sharpened = (center + blurSum * weight) / (1.0 + 4.0 * weight);

    return clamp(sharpened, minNeighbor, maxNeighbor);
}

vec3 applyTemperature(vec3 color, float temp) {
    if (abs(temp) <= 0.0001) {
        return color;
    }
    vec3 warmBalance = vec3(
        1.0 + temp * 0.24,
        1.0 + temp * 0.04,
        1.0 - temp * 0.26
    );
    float origLuma = getLuminance(color);
    vec3 tinted = max(color * warmBalance, vec3(0.0));
    float newLuma = max(getLuminance(tinted), 1e-4);
    return mix(tinted, tinted * (origLuma / newLuma), 0.55);
}

vec3 applyHighlightsShadows(vec3 color, float highlights, float shadows) {
    float luma = getLuminance(color);
    float highlightMask = smoothstep(0.45, 0.95, luma);
    float shadowMask = 1.0 - smoothstep(0.05, 0.55, luma);

    vec3 result = color;
    if (abs(highlights) > 0.0001) {
        result += result * (highlights * 0.45 * highlightMask);
    }
    if (abs(shadows) > 0.0001) {
        float shadowLift = shadows * 0.35 * shadowMask;
        result = result + shadowLift * (1.0 - result * 0.5);
    }
    return max(result, vec3(0.0));
}

vec3 applyVibrance(vec3 color, float vibrance) {
    if (abs(vibrance) <= 0.0001) {
        return color;
    }
    float luma = getLuminance(color);
    float maxChannel = max(color.r, max(color.g, color.b));
    float minChannel = min(color.r, min(color.g, color.b));
    float currentSat = maxChannel - minChannel;

    float warmProtection = smoothstep(0.0, 0.6, color.r - max(color.g, color.b));
    float weight = (1.0 - clamp(currentSat, 0.0, 1.0)) * (1.0 - warmProtection * 0.25);

    float boost = 1.0 + vibrance * weight;
    return mix(vec3(luma), color, max(boost, 0.0));
}

void main() {
    vec2 texelSize = 1.0 / max(InSize, vec2(1.0));

    vec3 color = applyAdaptiveSharpness(DiffuseSampler, texCoord, texelSize, Sharpness);
    color *= Brightness;
    color = applyHighlightsShadows(color, Highlights, Shadows);
    color = (color - 0.5) * Contrast + 0.5;
    color = max(color, vec3(0.0));
    color = applyTemperature(color, Temperature);
    color = applyVibrance(color, Vibrance);

    float luma = getLuminance(color);
    color = mix(vec3(luma), color, Saturation);
    color = max(color, vec3(0.0));

    float safeGamma = max(Gamma, 0.05);
    color = pow(color, vec3(1.0 / safeGamma));

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
