package org.houseofcards.engine

data class Rect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width
        get() = right - left
    val height
        get() = bottom - top
}
