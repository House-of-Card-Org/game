package org.houseofcards.engine.ecs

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
}
