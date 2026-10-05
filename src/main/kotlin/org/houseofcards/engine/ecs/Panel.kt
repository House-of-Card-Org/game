package org.houseofcards.engine.ecs

import org.houseofcards.engine.Font
import org.joml.Vector4fc

class UiParent(
    val panels: MutableList<UiPanel> = mutableListOf(),
    val texts: MutableList<UiText> = mutableListOf(),
    val buttons: MutableList<UiButton> = mutableListOf(),
) : Component

data class UiInset(
    var left: Float = 0f,
    var right: Float = 0f,
    var top: Float = 0f,
    var bottom: Float = 0f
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

enum class UiSize {
    Auto,
    Fill,
}

data class UiDimension(
    var size: UiSize = UiSize.Auto,
    var fixed: Float = 0f,
) {
    companion object {
        fun auto() = UiDimension(UiSize.Auto)
        fun fill() = UiDimension(UiSize.Fill)
        fun fixed(value: Float) = UiDimension(UiSize.Auto, value)
    }
}

data class UiLayout(
    var width: UiDimension = UiDimension.auto(),
    var height: UiDimension = UiDimension.auto(),

    var padding: UiInset = UiInset(),

    var direction: UiDirection = UiDirection.None,
    var gap: Float = 0f
)

data class UiPosition(
    var x: Float = 0f,
    var y: Float = 0f,
)

data class UiComputed(
    var x: Float = 0f,
    var y: Float = 0f,
    var width: Float = 0f,
    var height: Float = 0f,
)

data class UiPanel(
    var background: Vector4fc,
)

data class UiText(
    var text: String,
    var font: Font,
    var size: Float,
    var color: Vector4fc,
)

data class UiButton(
    var enabled: Boolean = true,
    var hovered: Boolean = false,
    var pressed: Boolean = false,
)