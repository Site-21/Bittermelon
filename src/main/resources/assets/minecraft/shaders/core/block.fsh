#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <bittermelon:flashlight.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 viewPos;
in vec4 baseColor;

out vec4 fragColor;

void main() {
    vec4 flashlight = min(vertexColor + vec4(baseColor.rgb * flashlight(viewPos, texCoord0, Sampler0), 0.0), vec4(1.0));
    vec4 color = texture(Sampler0, texCoord0) * flashlight * ColorModulator;
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
