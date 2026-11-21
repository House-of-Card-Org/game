package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
import org.joml.Vector2f
import org.joml.Vector4f
import org.joml.plus

class UiText(override val entity: EntityId) : UiDrawable {

    lateinit var text: UiValue<String>
    lateinit var font: Font

    var scale: Float = 1.0f
    val color: Vector4f = Vector4f(1.0f)

    override fun measure(
        engine: Engine,
        constraints: UiConstraints,
    ): UiMeasureResult {
        val size = font.measure(
            text(engine),
            scale,
            constraints.maxWidth,
            true,
        )

        return UiMeasureResult(
            size.x.coerceIn(constraints.minWidth, constraints.maxWidth),
            size.y.coerceIn(constraints.minHeight, constraints.maxHeight),
        )
    }

    override fun draw(
        engine: Engine,
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    ) {
        font.draw(
            engine,
            text(engine),
            position + padding.origin,
            scale,
            size.x - padding.horizontal,
            color,
            true,
        )
    }
}
