#version 330
#moj_import <bittermelon:texel_snap.glsl>

layout(std140) uniform Flashlights {
    vec4 flashlightPos[8];
    vec4 flashlightDir[8];
    int flashlightCount;
};

vec3 spotlight(vec3 normal, vec3 fromLight, vec3 dir, float intensity, vec2 uv, sampler2D tex) {
    vec3 lightDir = -normalize(fromLight);
    float cone = smoothstep(0.90, 0.96, dot(lightDir, dir));
    float facing = max(dot(normal, lightDir), 0.0);

    const float halfBrightnessDist = 16.0;
    float relativeDist = length(fromLight) / halfBrightnessDist;
    float falloff = 1.0 / (1.0 + relativeDist * relativeDist);

    const vec3 color = vec3(1.0, 0.95, 0.85);
    return color * intensity * cone * facing * falloff;
}

vec3 flashlight(vec3 pos, vec2 uv, sampler2D tex) {
    vec3 normal = normalize(cross(dFdx(pos), dFdy(pos)));
    vec3 snapped = texelSnap(pos, screenDelta(uv, tex));

    vec3 totalLight = vec3(0.0);
    for (int i = 0; i < flashlightCount; i++) {
        totalLight += spotlight(normal, snapped - flashlightPos[i].xyz, flashlightDir[i].xyz, flashlightPos[i].w, uv, tex);
    }
    return totalLight;
}

//vec3 flashlight(vec3 pos, vec2 uv, sampler2D tex) {
//    vec3 normal = normalize(cross(dFdx(pos), dFdy(pos)));
//    vec3 texel = texelSnap(pos, screenDelta(uv, tex));
//
//    vec3 dir = normalize(texel);
//    float dist = length(texel);
//
//    float cone = smoothstep(0.90, 0.96, dot(dir, vec3(0.0, 0.0, -1.0)));
//    float facing = max(dot(normal, -dir), 0.0);
//
//    const float halfBrightnessDist = 16.0;
//    float relativeDist = dist / halfBrightnessDist;
//    float falloff = 1.0 / (1.0 + relativeDist * relativeDist);
//
//    const vec3 color = vec3(1.0, 0.95, 0.85);
//    const float intensity = 1.5;
//
//    return color * intensity * cone * facing * falloff;
//}