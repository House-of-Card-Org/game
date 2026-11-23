package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine

fun interface UiValue<T> : (Engine) -> T {

    fun invalidate() {}

    data class Constant<T>(val value: T) : UiValue<T> {
        override fun invoke(engine: Engine): T = value
    }

    data class Compute<T : Any>(val initializer: UiValue<T>) : UiValue<T> {
        var cache: T? = null

        override fun invoke(engine: Engine): T {
            if (cache == null) {
                cache = initializer.invoke(engine)
            }
            return cache!!
        }

        override fun invalidate() {
            cache = null
        }
    }
}
