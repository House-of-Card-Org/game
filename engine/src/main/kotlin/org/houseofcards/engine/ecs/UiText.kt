package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
import org.joml.Vector2f
import org.joml.Vector4f
import org.joml.plus

class UiText(override val entity: EntityId) : UiDrawable {

    var text: UiValue<String>? = null
    var font: Font? = null
    var scale: Float = 1.0f
    val color: Vector4f = Vector4f(1.0f)

    override fun measure(
        engine: Engine,
        constraints: UiConstraints,
    ): UiMeasureResult {
        val text = text
        val font = font

        return when {
            text == null || font == null -> UiMeasureResult(
                constraints.minWidth,
                constraints.minHeight,
            )

            else -> {
                val size = font.measure(
                    text(engine),
                    scale,
                    constraints.maxWidth,
                    true,
                )

                UiMeasureResult(
                    size.x.coerceIn(constraints.minWidth, constraints.maxWidth),
                    size.y.coerceIn(constraints.minHeight, constraints.maxHeight),
                )
            }
        }
    }

    override fun draw(
        engine: Engine,
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    ) {
        val font = when (val font = font) {
            null -> return
            else -> font
        }
        val text = when (val text = text) {
            null -> return
            else -> text(engine)
        }

        font.draw(
            engine,
            text,
            position + padding.origin,
            scale,
            size.x - padding.horizontal,
            color,
            true,
        )
    }
}
