package org.houseofcards.engine.ui

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Layout
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState
import org.joml.Vector2f
import org.joml.Vector4f

class UiScrollLayout(override val entity: EntityId) : UiLayout {

    override var width: UiDimension = UiDimension.Auto
    override var height: UiDimension = UiDimension.Auto
    override var minWidth: UiDimension = UiDimension.Auto
    override var minHeight: UiDimension = UiDimension.Auto
    override var maxWidth: UiDimension = UiDimension.Fill
    override var maxHeight: UiDimension = UiDimension.Fill
    override var padding: UiInset = UiInset()

    var direction: UiDirection = UiDirection.Horizontal

    var indicatorVisible = true
    var indicatorSize = 20.0f

    val indicatorColor = Vector4f(0.3f, 0.3f, 0.3f, 0.8f)
    val indicatorBackground = Vector4f(0.1f, 0.1f, 0.1f, 0.3f)

    override val desiredSize = listOf(this, "desiredSize")
    override val position = listOf(this, "position")
    override val size = listOf(this, "size")

    val contentSize = listOf(this, "contentSize")
    val scroll = listOf(this, "scroll")

    context(state: SceneState)
    fun getContentSize(): Vector2f {
        return state[contentSize, ::Vector2f]
    }

    context(state: SceneState)
    fun getScroll(): Float {
        return state[scroll, { 0.0f }]
    }

    context(state: SceneState)
    fun setScroll(value: Float) {
        state[scroll] = value
    }

    context(state: SceneState)
    fun getMaxScroll(): Float = when (direction) {
        UiDirection.Horizontal -> (getContentSize().x - getSize().x).coerceAtLeast(0.0f)
        UiDirection.Vertical -> (getContentSize().y - getSize().y).coerceAtLeast(0.0f)
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun measure(
        layouts: List<UiLayout>,
        available: Vector2f,
    ): Vector2f {
        require(layouts.size == 1) { "scroll layout only allows for a single child layout" }

        val layout = layouts.first()

        return layout.getDesiredSize()
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun arrange(
        layouts: List<UiLayout>,
        innerPosition: Vector2f,
        innerAvailable: Vector2f,
    ) {
        if (layouts.isEmpty()) return

        require(layouts.size == 1)
        val layout = layouts.first()

        val position = when (direction) {
            UiDirection.Horizontal -> Vector2f(
                innerPosition.x - getScroll(),
                innerPosition.y,
            )

            UiDirection.Vertical -> Vector2f(
                innerPosition.x,
                innerPosition.y - getScroll(),
            )
        }

        val available = when (direction) {
            UiDirection.Horizontal -> Vector2f(
                layout.getDesiredSize().x,
                innerAvailable.y,
            )

            UiDirection.Vertical -> Vector2f(
                innerAvailable.x,
                layout.getDesiredSize().y,
            )
        }

        Layout.arrange(
            layout.entity,
            position,
            available,
        )

        getContentSize().set(layout.getSize())

        setScroll(getScroll().coerceIn(0.0f, getMaxScroll()))
    }
}
