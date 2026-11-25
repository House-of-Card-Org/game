package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.joml.Vector2f

interface UiDrawable : Component {

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun measure(
        constraints: UiConstraints,
    ): UiMeasureResult

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun draw(
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    )
}
