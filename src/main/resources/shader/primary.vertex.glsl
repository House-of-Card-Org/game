#version 460 core

uniform mat4 u_projection = mat4(1.0);
uniform mat4 u_view = mat4(1.0);
uniform mat4 u_model = mat4(1.0);

layout (location = 0) in vec3 i_position;
layout (location = 1) in vec2 i_texture;
layout (location = 2) in vec3 i_normal;

layout (location = 0) out vec2 o_texture;
layout (location = 1) out vec3 o_normal;

void main() {
    gl_Position = u_projection * u_view * u_model * vec4(i_position, 1.0);

    o_texture = i_texture;
    o_normal = inverse(transpose(mat3(u_model))) * i_normal;
}
