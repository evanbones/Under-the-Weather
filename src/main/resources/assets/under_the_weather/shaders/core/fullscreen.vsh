#version 330
#extension GL_ARB_separate_shader_objects : require

#ifdef USES_VERTEX_INDEX
#define VERTEX gl_VertexIndex
#else
#define VERTEX gl_VertexID
#endif

layout(location = 0) out vec2 texCoord;

void main() {
    texCoord = vec2((VERTEX << 1) & 2, VERTEX & 2);
    gl_Position = vec4(texCoord * 2.0 - 1.0, 0.0, 1.0);
}
