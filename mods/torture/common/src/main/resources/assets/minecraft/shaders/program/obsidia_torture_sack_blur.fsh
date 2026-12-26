#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform vec2 BlurDir;
uniform float RadiusShare;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

void main() {
    float radius = max(1.0, round(InSize.y * RadiusShare));
    vec2 texel = oneTexel * BlurDir;
    vec3 sum = texture(DiffuseSampler, texCoord + texel * radius).rgb * 0.5;

    for (float offset = 0.5 - radius; offset < radius; offset += 2.0) {
        sum += texture(DiffuseSampler, texCoord + texel * offset).rgb;
    }

    fragColor = vec4(sum / (radius + 0.5), 1.0);
}
