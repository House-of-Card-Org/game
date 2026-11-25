package org.houseofcards.engine.ui

import org.houseofcards.engine.Engine
import org.houseofcards.engine.ecs.Component
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState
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
