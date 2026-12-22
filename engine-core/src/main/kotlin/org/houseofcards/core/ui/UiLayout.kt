package org.houseofcards.core.ui

import org.houseofcards.core.Engine
import org.houseofcards.core.ecs.Component
import org.houseofcards.core.scene.SceneData
import org.houseofcards.core.scene.SceneState
import org.joml.Vector2f

interface UiLayout : Component {

    var width: UiDimension
    var height: UiDimension

    var minWidth: UiDimension
    var minHeight: UiDimension

    var maxWidth: UiDimension
    var maxHeight: UiDimension

    var padding: UiInset

    val desiredSize: Any
    val position: Any
    val size: Any

    context(state: SceneState)
    fun getDesiredSize(): Vector2f {
        return state[desiredSize, ::Vector2f]
    }

    context(state: SceneState)
    fun getPosition(): Vector2f {
        return state[position, ::Vector2f]
    }

    context(state: SceneState)
    fun getSize(): Vector2f {
        return state[size, ::Vector2f]
    }

    context(state: SceneState)
    fun getHorizontal(): ClosedFloatingPointRange<Float> {
        val position = getPosition()
        val size = getSize()
        return position.x..(position.x + size.x)
    }

    context(state: SceneState)
    fun getVertical(): ClosedFloatingPointRange<Float> {
        val position = getPosition()
        val size = getSize()
        return position.y..(position.y + size.y)
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun measure(
        layouts: List<UiLayout>,
        available: Vector2f,
    ): Vector2f

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun arrange(
        layouts: List<UiLayout>,
        innerPosition: Vector2f,
        innerAvailable: Vector2f,
    )
}
