#version 410 core

uniform mat4 u_model = mat4(1.0);
uniform mat4 u_view = mat4(1.0);
uniform mat4 u_projection = mat4(1.0);

layout (location = 0) in vec2 i_position;
layout (location = 1) in vec2 i_texture;

layout (location = 0) out vec2 v_texture;

void main() {
    gl_Position = u_projection * u_view * u_model * vec4(i_position, 0.0, 1.0);

    v_texture = i_texture;
}
