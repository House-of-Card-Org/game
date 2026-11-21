package org.houseofcards.engine.ecs

sealed interface UiGridColumns {

    data class Fixed(
        val count: UiValue<Int>,
    ) : UiGridColumns

    data class Adaptive(
        val minWidth: Float,
        val maxWidth: Float = Float.POSITIVE_INFINITY,
    ) : UiGridColumns
}
