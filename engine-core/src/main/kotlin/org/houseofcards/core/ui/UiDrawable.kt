package org.houseofcards.core.ui

import org.houseofcards.core.Engine
import org.houseofcards.core.ecs.Component
import org.houseofcards.core.scene.SceneData
import org.houseofcards.core.scene.SceneState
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
