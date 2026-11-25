package org.houseofcards.engine

import org.houseofcards.engine.scene.SceneBuilder
import org.houseofcards.engine.ui.UiAlign
import org.houseofcards.engine.ui.UiButton
import org.houseofcards.engine.ui.UiFlexLayout
import org.houseofcards.engine.ui.UiInset
import org.houseofcards.engine.ui.UiPanel
import org.houseofcards.engine.ui.UiText
import org.houseofcards.engine.ui.UiValue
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

fun SceneBuilder.EntityBuilder.button(
    text: UiValue<String>,
    font: UiValue<Font>,
    scale: Float = 1.0f,
    layout: UiFlexLayout.() -> Unit = {},
    action: UiValue<Unit> = {},
) {
    component(::UiFlexLayout) {
        this.padding = UiInset(20.0f)
        this.align = UiAlign.Center
        this.justify = UiAlign.Center
        this.layout()
    }
    val button = component(::UiButton) {
        this.action = action
    }
    component(::UiPanel) {
        this.background = {
            when {
                button.getPressed() -> Vector4f(0.3f)
                button.getHovered() -> Vector4f(0.5f)
                else -> Vector4f(0.2f)
            }
        }
    }

    entity {
        component(::UiFlexLayout)
        component(::UiText) {
            this.text = text
            this.font = font
            this.scale = scale
        }
    }
}
