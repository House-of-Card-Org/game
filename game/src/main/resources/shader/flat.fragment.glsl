#version 460 core

layout (binding = 0) uniform sampler2D s_texture;

uniform bool u_bound = false;
uniform vec4 u_color = vec4(1.0);

layout (location = 0) in vec2 i_texture;

layout (location = 0) out vec4 o_color;

void main() {
    vec4 sample_color = vec4(1.0);
    if (u_bound)
        sample_color = texture(s_texture, i_texture);

    o_color = sample_color * u_color;
}
