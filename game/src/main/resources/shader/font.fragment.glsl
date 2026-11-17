#version 410 core

uniform sampler2D s_texture;
uniform vec4 u_color = vec4(1.0);

layout (location = 0) in vec2 v_texture;

layout (location = 0) out vec4 o_color;

void main() {
    vec4 sample_color = vec4(1.0, 1.0, 1.0, texture(s_texture, v_texture).r);

    o_color = u_color * sample_color;
}
