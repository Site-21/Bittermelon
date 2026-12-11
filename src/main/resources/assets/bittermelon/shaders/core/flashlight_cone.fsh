#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

uniform sampler2D DepthSampler;

in vec4 vertexColor;
in vec3 viewNormal;
in vec3 viewPos;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

float linearizeDepth(float depth) {
    float z = depth * 2.0 - 1.0;
    return ProjMat[3][2] / (z + ProjMat[2][2]);
}

void main() {
    vec3 normal = normalize(viewNormal);
    vec3 viewDir = normalize(-viewPos);

    float ndotv = abs(dot(normal, viewDir));
    float fresnel = smoothstep(0.15, 0.85, ndotv);
    fresnel = pow(fresnel, 1.4);

    // Soft particles stuff
    vec2 uv = gl_FragCoord.xy / vec2(textureSize(DepthSampler, 0));
    float sceneZ = linearizeDepth(texture(DepthSampler, uv).r);
    float particleZ = linearizeDepth(gl_FragCoord.z);
    float diff = sceneZ - particleZ;
    float fade = smoothstep(0.0, 0.5, diff);

    vec4 color = vertexColor * ColorModulator;
    float fogFade = 1.0f - total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    float intensity = fresnel * 0.45 * fogFade * fade;
    fragColor = vec4(color.rgb * intensity, color.a * intensity);
}