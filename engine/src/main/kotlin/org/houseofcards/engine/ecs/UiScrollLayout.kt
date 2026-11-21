package org.houseofcards.engine.ecs

import org.joml.Vector2f

class UiScrollLayout(
    override val entity: EntityId,
) : UiLayout {

    override var width: UiDimension = UiDimension.Auto
    override var height: UiDimension = UiDimension.Auto
    override var minWidth: UiDimension = UiDimension.Auto
    override var minHeight: UiDimension = UiDimension.Auto
    override var maxWidth: UiDimension = UiDimension.Fill
    override var maxHeight: UiDimension = UiDimension.Fill
    override var padding: UiInset = UiInset()

    var direction: UiDirection = UiDirection.Horizontal
    var scroll: Float = 0.0f

    override val desiredSize: Vector2f = Vector2f()
    override val position: Vector2f = Vector2f()
    override val size: Vector2f = Vector2f()

    val contentSize: Vector2f = Vector2f()

    val maxScroll
        get() = when (direction) {
            UiDirection.Horizontal -> (contentSize.x - size.x).coerceAtLeast(0.0f)
            UiDirection.Vertical -> (contentSize.y - size.y).coerceAtLeast(0.0f)
        }
}
