#version 460 core

layout (binding = 0) uniform sampler2D s_texture;

uniform bool u_bound = false;
uniform vec4 u_color = vec4(1.0);

layout (location = 0) in vec2 i_texture;
layout (location = 1) in vec3 i_normal;

layout (location = 0) out vec4 o_color;

void main() {
    vec4 sample_color;
    if (u_bound)
        sample_color = texture(s_texture, i_texture);
    else
        sample_color = u_color;

    vec3 direction = vec3(0.0, 0.0, 1.0);
    float t = dot(normalize(i_normal), normalize(direction));

    // o_color = sample_color * vec4(t, t, t, 1.0);
    o_color = sample_color;
}
