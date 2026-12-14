#version 330

// Lunar-style Color Saturation: hue rotate, saturation, brightness, contrast (+ grayscale). Values are live
// (TurtMod rewrites this block when you move a slider). 1.0 = unchanged for the three factors, Hue in radians.
uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform AdjustConfig {
    float Hue;
    float Saturation;
    float Brightness;
    float Contrast;
    float Grayscale;
};

out vec4 fragColor;

vec3 hueRotate(vec3 c, float a) {
    // rotate around the grey axis (YIQ), keeps brightness
    const mat3 toYIQ = mat3(0.299, 0.596, 0.211, 0.587, -0.274, -0.523, 0.114, -0.322, 0.312);
    const mat3 toRGB = mat3(1.0, 1.0, 1.0, 0.956, -0.272, -1.106, 0.621, -0.647, 1.703);
    vec3 yiq = toYIQ * c;
    float s = sin(a), co = cos(a);
    yiq.yz = vec2(yiq.y * co - yiq.z * s, yiq.y * s + yiq.z * co);
    return toRGB * yiq;
}

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    if (Hue != 0.0) c = hueRotate(c, Hue);
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(luma), c, Grayscale > 0.5 ? 0.0 : Saturation);
    c = c * Brightness;
    c = (c - 0.5) * Contrast + 0.5;
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
