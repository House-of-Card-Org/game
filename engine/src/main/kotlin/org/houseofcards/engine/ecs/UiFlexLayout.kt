package org.houseofcards.engine.ecs

class UiFlexLayout(override val entity: EntityId) : UiLayout {

    override var width: UiDimension = UiDimension.Auto
    override var height: UiDimension = UiDimension.Auto

    override var minWidth: UiDimension = UiDimension.Auto
    override var minHeight: UiDimension = UiDimension.Auto

    override var maxWidth: UiDimension = UiDimension.Fill
    override var maxHeight: UiDimension = UiDimension.Fill

    override var padding: UiInset = UiInset()

    var direction: UiDirection = UiDirection.Horizontal
    var gap: Float = 0.0f

    var align: UiAlign = UiAlign.Start
    var justify: UiAlign = UiAlign.Start

    override val desiredSize = listOf(this, "desiredSize")
    override val position = listOf(this, "position")
    override val size = listOf(this, "size")
}
