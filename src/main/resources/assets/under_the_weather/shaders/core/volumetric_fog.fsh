#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D DepthSampler;
uniform sampler2D FieldColors;
uniform sampler2D FieldHeights;
uniform sampler2D FarFieldColors;
uniform sampler2D FarFieldHeights;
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

#define CameraY NoiseOrigin.w
#define FieldOrigin Field.xy
#define FieldScale Field.z
#define FarFieldScale Field.w
#define FarFieldOrigin FarField.xy
#define MaxDistance FarField.z
#define FarDistance FarField.w
#define Drift March.xy
#define Extinction Range.z

const float GLOW_LIMIT = 0.45;

vec4 cellColor;
float cellLift;
float transmittance = 1.0;
float covered = 0.0;
vec3 light = vec3(0.0);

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

float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x),
                   mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x),
                   mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float patches(vec3 world, float detail) {
    if (detail <= 0.0) return 0.5;
    vec3 drift = vec3(Drift.x, 0.0, Drift.y);
    float large = noise((world - drift) * vec3(0.018, 0.05, 0.018));
    float small = noise((world - drift * 1.6) * vec3(0.07, 0.12, 0.07) + 11.3);
    return mix(0.5, clamp(large * 0.7 + small * 0.45 - 0.08, 0.0, 1.0), detail);
}

float edgeFade(vec2 uv) {
    return smoothstep(0.0, 0.08, min(min(uv.x, uv.y), min(1.0 - uv.x, 1.0 - uv.y)));
}

float density(vec3 position, float dist) {
    vec2 uv = (position.xz - FieldOrigin) * FieldScale;
    float edge = edgeFade(uv);
    float coverage = edge;
    vec4 color = vec4(0.0);
    vec4 heights = vec4(0.0);
    if (edge > 0.0) {
        color = texture(FieldColors, uv);
        heights = texture(FieldHeights, uv);
    }
    if (edge < 1.0 && FarDistance > 0.0) {
        vec2 farUv = (position.xz - FarFieldOrigin) * FarFieldScale;
        float farEdge = edgeFade(farUv);
        if (farEdge > 0.0) {
            color = mix(texture(FarFieldColors, farUv), color, edge);
            heights = mix(texture(FarFieldHeights, farUv), heights, edge);
            coverage = mix(farEdge, 1.0, edge);
        }
    }
    if (coverage <= 0.0) return 0.0;

    float y = position.y + CameraY;
    float top = Range.x + heights.r * Range.y;
    float bottom = Range.x + heights.g * Range.y;
    float fade = max(heights.b * 32.0, 1.0);
    float layer = (1.0 - smoothstep(top - fade, top, y)) * smoothstep(bottom - 6.0, bottom, y);
    float amount = color.a * 2.0 * layer * coverage;
    if (amount <= 0.0) return 0.0;
    cellLift = clamp((y - bottom) / max(top - bottom, 1.0), 0.0, 1.0);
    cellColor = color;
    float detail = FarDistance > 0.0 ? 1.0 - smoothstep(MaxDistance, MaxDistance * 2.0, dist) : 1.0;
    return amount * mix(0.35, 1.0, patches(position + NoiseOrigin.xyz, detail));
}

float phase(float cosTheta, float g) {
    float g2 = g * g;
    return (1.0 - g2) / pow(1.0 + g2 - 2.0 * g * cosTheta, 1.5) * 0.0795775;
}

void march(vec3 dir, float from, float to, vec2 layer, float steps, float jitter, vec3 glow) {
    float low = layer.x - CameraY;
    float high = layer.y - CameraY;
    if (high <= low) return;
    if (abs(dir.y) > 0.0001) {
        from = max(from, min(low / dir.y, high / dir.y));
        to = min(to, max(low / dir.y, high / dir.y));
    } else if (low > 0.0 || high < 0.0) {
        return;
    }
    if (to <= from) return;

    float stepLength = (to - from) / steps;
    for (int i = 0; i < int(steps); i++) {
        if (transmittance < 0.01) break;
        float dist = from + (float(i) + jitter) * stepLength;
        float amount = density(dir * dist, dist);
        if (amount <= 0.0) continue;
        float absorbed = 1.0 - exp(-amount * Extinction * stepLength);
        vec3 tint = cellColor.rgb;
        vec3 color = Ambient.rgb * tint * mix(0.82, 1.08, cellLift) + glow * max(tint.r, max(tint.g, tint.b)) + Ambient.a;
        light += transmittance * absorbed * color;
        covered += transmittance * absorbed;
        transmittance *= 1.0 - absorbed;
    }
}

void main() {
    float dist = sceneDistance(texCoord);
    vec3 nearPoint = unproject(InvViewProjMat, texCoord, 0.5, DepthMode.y > 0.5);
    vec3 farPoint = unproject(InvViewProjMat, texCoord, mix(0.5, DepthMode.x, 0.5), DepthMode.y > 0.5);
    vec3 dir = normalize(farPoint - nearPoint);
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));

    float cosSun = dot(dir, Sun.xyz);
    vec3 glow = SunColor.rgb * (Sun.w * phase(cosSun, 0.72) * 6.0 + SunColor.w * phase(cosSun, 0.35) * 3.0);
    glow *= GLOW_LIMIT / (GLOW_LIMIT + max(glow.r, max(glow.g, glow.b)));

    march(dir, 0.0, min(dist, MaxDistance), Layers.xy, March.z, jitter, glow);
    if (FarDistance > MaxDistance) march(dir, MaxDistance, min(dist, FarDistance), Layers.zw, March.w, jitter, glow);
    fragColor = covered > 0.0 ? vec4(light, covered) + (jitter - 0.5) / 255.0 : vec4(0.0);
}
