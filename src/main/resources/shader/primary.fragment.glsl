#version 460 core

uniform sampler2D s_texture;

layout (location = 0) in vec2 i_texture;
layout (location = 1) in vec3 i_normal;

layout (location = 0) out vec4 o_color;

void main() {
    vec4 sample_color;
    if (s_texture) {
        sample_color = texture(s_texture, i_texture);
    } else {
        sample_color = vec4(1.0, 1.0, 1.0, 1.0);
    }

    vec3 direction = vec3(0.0, 0.0, 1.0);
    float t = dot(normalize(i_normal), normalize(direction));

    o_color = sample_color * vec4(t, t, t, 1.0);
}
