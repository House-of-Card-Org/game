package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
import org.joml.Vector4f
import org.joml.Vector4fc

class UiRoot(
    override val scene: Scene,
    override val entity: Entity,
) : Component

data class UiInset(
    var left: Float = 0.0f,
    var right: Float = 0.0f,
    var top: Float = 0.0f,
    var bottom: Float = 0.0f
) {
    val horizontal
        get() = left + right

    val vertical
        get() = top + bottom
}

enum class UiDirection {
    None,
    Horizontal,
    Vertical,
}

sealed interface UiDimension {

    data object Auto : UiDimension
    data object Fill : UiDimension

    data class Fixed(val size: Float) : UiDimension
}

data class UiLayout(
    override val scene: Scene,
    override val entity: Entity,

    var width: UiDimension = UiDimension.Auto,
    var height: UiDimension = UiDimension.Auto,

    var padding: UiInset = UiInset(),

    var direction: UiDirection = UiDirection.None,
    var gap: UiDimension = UiDimension.Auto,
) : Component

data class UiPanel(
    override val scene: Scene,
    override val entity: Entity,

    var background: Vector4fc = Vector4f(0.0f),
) : Component

data class UiText(
    override val scene: Scene,
    override val entity: Entity,

    var text: String = "",
    var font: Font? = null,
    var size: Float = 1.0f,
    var color: Vector4fc = Vector4f(0.0f),
) : Component

data class UiButton(
    override val scene: Scene,
    override val entity: Entity,

    var enabled: Boolean = true,
    var hovered: Boolean = false,
    var pressed: Boolean = false,

    var action: (Engine) -> Unit = {},
) : Component