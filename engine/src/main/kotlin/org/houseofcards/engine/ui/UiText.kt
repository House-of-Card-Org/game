package org.houseofcards.engine.ui

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState
import org.joml.Vector2f
import org.joml.Vector4f
import org.joml.plus

class UiText(override val entity: EntityId) : UiDrawable {

    lateinit var text: UiValue<String>
    lateinit var font: UiValue<Font>

    var scale: Float = 1.0f
    val color: Vector4f = Vector4f(1.0f)

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun measure(
        constraints: UiConstraints,
    ): UiMeasureResult {
        val size = font().measure(
            text(),
            scale,
            constraints.maxWidth,
        )

        return UiMeasureResult(
            size.x.coerceIn(constraints.minWidth, constraints.maxWidth),
            size.y.coerceIn(constraints.minHeight, constraints.maxHeight),
        )
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun draw(
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    ) {
        font().draw(
            engine,
            text(),
            position + padding.origin,
            scale,
            size.x - padding.horizontal,
            color,
        )
    }
}
