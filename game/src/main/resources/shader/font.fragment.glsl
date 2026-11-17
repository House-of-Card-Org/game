#version 460 core

layout (binding = 0) uniform sampler2D s_texture;

uniform vec4 u_color = vec4(1.0);

layout (location = 0) in vec2 i_texture;

layout (location = 0) out vec4 o_color;

void main() {
    vec4 sample_color = vec4(1.0, 1.0, 1.0, texture(s_texture, i_texture).r);

    o_color = u_color * sample_color;
}
