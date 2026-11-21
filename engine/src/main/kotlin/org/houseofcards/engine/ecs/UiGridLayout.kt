package org.houseofcards.engine.ecs

import org.joml.Vector2f

class UiGridLayout(
    override val entity: EntityId,
) : UiLayout {

    override var width: UiDimension = UiDimension.Auto
    override var height: UiDimension = UiDimension.Auto

    override var minWidth: UiDimension = UiDimension.Auto
    override var minHeight: UiDimension = UiDimension.Auto

    override var maxWidth: UiDimension = UiDimension.Fill
    override var maxHeight: UiDimension = UiDimension.Fill

    override var padding: UiInset = UiInset()

    lateinit var columns: UiGridColumns
    val gap: Vector2f = Vector2f()

    var align: UiAlign = UiAlign.Start
    var justify: UiAlign = UiAlign.Start

    override val desiredSize: Vector2f = Vector2f()
    override val position: Vector2f = Vector2f()
    override val size: Vector2f = Vector2f()
}
