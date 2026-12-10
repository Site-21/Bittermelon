#version 330

// From https://godotshaders.com/shader/texel-space-quantization/

vec2 screenDelta(vec2 uv, sampler2D tex) {
    vec2 texSize = vec2(textureSize(tex, 0));
    vec2 texelCenter = (floor(uv * texSize) + 0.5) / texSize;
    vec2 offset = texelCenter - uv;
    mat2 screenToUV = mat2(dFdx(uv), dFdy(uv));
    mat2 uvToScreen = inverse(screenToUV);
    return uvToScreen * offset;
}

float texelSnap(float v, vec2 delta) {
    return v + dFdx(v) * delta.x + dFdy(v) * delta.y;
}

vec2 texelSnap(vec2 v, vec2 delta) {
    return v + dFdx(v) * delta.x + dFdy(v) * delta.y;
}

vec3 texelSnap(vec3 v, vec2 delta) {
    return v + dFdx(v) * delta.x + dFdy(v) * delta.y;
}

vec4 texelSnap(vec4 v, vec2 delta) {
    return v + dFdx(v) * delta.x + dFdy(v) * delta.y;
}