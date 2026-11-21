package org.houseofcards.engine.ecs

import org.joml.Vector2f

sealed interface UiLayout : Component {

    var width: UiDimension
    var height: UiDimension

    var minWidth: UiDimension
    var minHeight: UiDimension

    var maxWidth: UiDimension
    var maxHeight: UiDimension

    var padding: UiInset

    val desiredSize: Vector2f
    val position: Vector2f
    val size: Vector2f

    val horizontal get() = position.x..position.x + size.x
    val vertical get() = position.y..position.y + size.y
}
