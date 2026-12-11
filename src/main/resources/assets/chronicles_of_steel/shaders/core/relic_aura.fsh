#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    if (tex.a < 0.03) {
        discard;
    }

    float wave = 0.72 + 0.28 * sin(GameTime * 1600.0 + (texCoord0.x + texCoord0.y) * 6.28318);
    vec4 color = tex * vertexColor * ColorModulator;
    color.rgb *= wave;
    color.a *= 0.45;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
