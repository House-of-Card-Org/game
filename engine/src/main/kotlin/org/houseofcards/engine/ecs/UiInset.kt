package org.houseofcards.engine.ecs

import org.joml.Vector2f

class UiInset(
    var left: Float = 0.0f,
    var right: Float = 0.0f,
    var top: Float = 0.0f,
    var bottom: Float = 0.0f
) {
    val horizontal
        get() = left + right

    val vertical
        get() = top + bottom

    val origin
        get() = Vector2f(left, top)

    constructor(inset: Float)
            : this(inset, inset, inset, inset)

    constructor(horizontal: Float, vertical: Float)
            : this(horizontal, horizontal, vertical, vertical)
}
