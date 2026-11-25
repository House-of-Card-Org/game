package org.houseofcards.engine.ui

import org.houseofcards.engine.Engine
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState

fun interface UiValue<T> {

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    operator fun invoke(): T

    fun invalidate() {}

    data class Constant<T>(val value: T) : UiValue<T> {
        context(
            engine: Engine,
            data: SceneData,
            state: SceneState,
        )
        override fun invoke(): T = value
    }

    data class Compute<T : Any>(val initializer: UiValue<T>) : UiValue<T> {
        var cache: T? = null

        context(
            engine: Engine,
            data: SceneData,
            state: SceneState,
        )
        override fun invoke(): T {
            if (cache == null) {
                cache = initializer()
            }
            return cache!!
        }

        override fun invalidate() {
            cache = null
        }
    }
}
