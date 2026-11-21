package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.joml.Vector2f

interface UiDrawable : Component {

    fun measure(
        engine: Engine,
        constraints: UiConstraints,
    ): UiMeasureResult

    fun draw(
        engine: Engine,
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    )
}
