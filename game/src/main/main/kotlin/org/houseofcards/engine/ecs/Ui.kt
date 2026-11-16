package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
import org.joml.Vector2f
import org.joml.Vector4f

interface Getter<T> {
    val value: T
}

fun <T> getter(value: T): Getter<T> =
    object : Getter<T> {
        override val value: T = value
    }

fun <T> getter(block: () -> T): Getter<T> =
    object : Getter<T> {
        override val value: T
            get() = block()
    }

class UiConstraints(
    val minWidth: Float = 0.0f,
    val minHeight: Float = 0.0f,
    val maxWidth: Float = Float.POSITIVE_INFINITY,
    val maxHeight: Float = Float.POSITIVE_INFINITY,
)

class UiMeasureResult(
    val width: Float,
    val height: Float,
)

interface UiMeasurable {

    fun measure(constraints: UiConstraints): UiMeasureResult
}

class UiRoot(
    override val entity: Entity,
) : Component

class UiInset(
    var left: Float = 0.0f,
    var right: Float = 0.0f,
    var top: Float = 0.0f,
    var bottom: Float = 0.0f
) {
    val horizontal
        get() = left + right

    val vertical
        get() = top + bottom

    constructor(inset: Float)
            : this(inset, inset, inset, inset)

    constructor(horizontal: Float, vertical: Float)
            : this(horizontal, horizontal, vertical, vertical)
}

enum class UiDirection {
    Horizontal,
    Vertical,
}

enum class UiAlign {
    Start,
    Center,
    End,
    SpaceBetween,
}

sealed interface UiDimension {

    object Auto : UiDimension
    object Fill : UiDimension

    class Fixed(val size: Float) : UiDimension
    class Ratio(val ratio: Float) : UiDimension
}

class UiLayout(
    override val entity: Entity,
) : Component {

    var width: UiDimension = UiDimension.Auto
    var height: UiDimension = UiDimension.Auto

    var minWidth: UiDimension = UiDimension.Auto
    var minHeight: UiDimension = UiDimension.Auto

    var maxWidth: UiDimension = UiDimension.Fill
    var maxHeight: UiDimension = UiDimension.Fill

    var padding: UiInset = UiInset()

    var direction: UiDirection = UiDirection.Horizontal
    var gap: Float = 0.0f

    var align: UiAlign = UiAlign.Start
    var justify: UiAlign = UiAlign.Start

    val desiredSize = Vector2f()
    val position = Vector2f()
    val size = Vector2f()

    val horizontal get() = position.x..position.x + size.x
    val vertical get() = position.y..position.y + size.y
}

class UiPanel(
    override val entity: Entity,
) : Component {

    var background: Getter<Vector4f>? = null
}

class UiText(
    override val entity: Entity,
) : Component, UiMeasurable {

    var text: Getter<String>? = null
    var font: Font? = null
    var scale: Float = 1.0f
    val color: Vector4f = Vector4f(1.0f)

    override fun measure(constraints: UiConstraints): UiMeasureResult {
        val text = text
        val font = font

        return when {
            text == null || font == null -> UiMeasureResult(
                constraints.minWidth,
                constraints.minHeight,
            )

            else -> {
                val size = font.measure(text.value, scale, constraints.maxWidth)

                UiMeasureResult(
                    size.x.coerceIn(constraints.minWidth, constraints.maxWidth),
                    size.y.coerceIn(constraints.minHeight, constraints.maxHeight),
                )
            }
        }
    }
}

class UiButton(
    override val entity: Entity,
) : Component {

    var enabled: Boolean = true
    var hovered: Boolean = false
    var pressed: Boolean = false

    var action: (Engine) -> Unit = {}
}
