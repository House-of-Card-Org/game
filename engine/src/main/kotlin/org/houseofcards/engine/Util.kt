package org.houseofcards.engine

import org.houseofcards.engine.ecs.*
import org.joml.*
import java.nio.ByteBuffer

fun ByteBuffer.put(value: Vector2fc): ByteBuffer {
    putFloat(value[0])
    putFloat(value[1])
    return this
}

fun ByteBuffer.put(value: Vector3fc): ByteBuffer {
    putFloat(value[0])
    putFloat(value[1])
    putFloat(value[2])
    return this
}

fun ByteBuffer.put(value: Vector4fc): ByteBuffer {
    putFloat(value[0])
    putFloat(value[1])
    putFloat(value[2])
    putFloat(value[3])
    return this
}

fun ByteBuffer.put(value: Vector2ic): ByteBuffer {
    putInt(value[0])
    putInt(value[1])
    return this
}

fun ByteBuffer.put(value: Vector3ic): ByteBuffer {
    putInt(value[0])
    putInt(value[1])
    putInt(value[2])
    return this
}

fun ByteBuffer.put(value: Vector4ic): ByteBuffer {
    putInt(value[0])
    putInt(value[1])
    putInt(value[2])
    putInt(value[3])
    return this
}

fun Entity.button(
    text: UiValue<String>,
    font: Font? = null,
    scale: Float = 1.0f,
    layout: UiFlexLayout.() -> Unit = {},
    action: (Engine) -> Unit = {},
) {
    lateinit var button: UiButton

    component(::UiFlexLayout) {
        this.padding = UiInset(20.0f)
        this.layout()
    }
    component(::UiPanel) {
        this.background = {
            when {
                button.pressed -> Vector4f(0.3f)
                button.hovered -> Vector4f(0.5f)
                else -> Vector4f(0.2f)
            }
        }
    }
    component(::UiText) {
        this.text = text
        this.font = font
        this.scale = scale
    }
    button = component(::UiButton) {
        this.action = action
    }
}
