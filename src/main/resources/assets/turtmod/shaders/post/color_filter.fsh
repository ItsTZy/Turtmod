#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform FilterConfig {
    vec3 Tint;
    float Saturation;
    float Contrast;
    float Brightness;
};

out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(luma), c, Saturation);
    c = (c - 0.5) * Contrast + 0.5;
    c = c * Tint * Brightness;
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
