#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D FogSampler;
uniform sampler2D DepthSampler;
uniform sampler2D LodDepthSampler;

layout(std140) uniform Fog {
    mat4 InvViewProjMat;
    mat4 LodInvViewProjMat;
    vec4 NoiseOrigin;
    vec4 Field;
    vec4 FarField;
    vec4 Sun;
    vec4 SunColor;
    vec4 Ambient;
    vec4 Layers;
    vec4 March;
    vec4 Range;
    vec4 DepthMode;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

bool isSky(float depth) {
    return DepthMode.x > 0.5 ? depth >= 1.0 : depth <= 0.0;
}

bool isBehindTerrain(float depth) {
    return abs(depth - DepthMode.x) < 0.000001;
}

vec3 unproject(mat4 inverseMatrix, vec2 uv, float depth, bool zeroToOne) {
    vec4 position = inverseMatrix * vec4(uv * 2.0 - 1.0, zeroToOne ? depth : depth * 2.0 - 1.0, 1.0);
    return position.xyz / position.w;
}

float sceneDistance(vec2 uv) {
    float reach = Range.w;
    float depth = texture(DepthSampler, uv).r;
    if (DepthMode.z > 0.5 && isBehindTerrain(depth)) {
        float lodDepth = texture(LodDepthSampler, uv).r;
        if (lodDepth > 0.0 && lodDepth < 1.0) return min(length(unproject(LodInvViewProjMat, uv, lodDepth, DepthMode.w > 0.5)), reach);
    }
    return isSky(depth) ? reach : min(length(unproject(InvViewProjMat, uv, depth, DepthMode.y > 0.5)), reach);
}

void main() {
    ivec2 size = textureSize(FogSampler, 0);
    vec2 position = texCoord * vec2(size) - 0.5;
    ivec2 corner = ivec2(floor(position));
    vec2 blend = position - vec2(corner);
    float here = sceneDistance(texCoord);
    vec4 fog = vec4(0.0);
    float total = 0.0;
    for (int i = 0; i < 4; i++) {
        ivec2 offset = ivec2(i & 1, i >> 1);
        ivec2 texel = clamp(corner + offset, ivec2(0), size - 1);
        vec2 side = mix(1.0 - blend, blend, vec2(offset));
        float there = sceneDistance((vec2(texel) + 0.5) / vec2(size));
        float weight = (side.x * side.y + 0.001) / (0.01 + abs(there - here) / max(min(there, here), 1.0));
        fog += texelFetch(FogSampler, texel, 0) * weight;
        total += weight;
    }
    fragColor = fog / total;
}
