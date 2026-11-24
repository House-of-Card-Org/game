package org.houseofcards.engine.ecs

import kotlin.reflect.KClass
import kotlin.reflect.cast

class SceneStack {

    private val stack = mutableListOf<MutableMap<Any, Any>>()

    operator fun <K : Any, T : Any> get(key: K, klass: KClass<out T>, compute: (key: K) -> T): T {
        if (stack.isEmpty())
            error("stack is empty")

        for (i in stack.indices.reversed()) {
            val frame = stack[i]

            when (val value = frame[key]) {
                null -> Unit
                else -> return klass.cast(value)
            }
        }

        val frame = stack.last()

        val value = compute(key)
        frame[key] = value
        return value
    }

    inline operator fun <K : Any, reified T : Any> get(key: K, noinline compute: (key: K) -> T): T {
        return get(key, T::class, compute)
    }

    operator fun <K : Any, T : Any> get(key: K, klass: KClass<out T>): T? {
        if (stack.isEmpty())
            error("stack is empty")

        for (i in stack.indices.reversed()) {
            val frame = stack[i]

            when (val value = frame[key]) {
                null -> Unit
                else -> return klass.cast(value)
            }
        }

        return null
    }

    inline operator fun <K : Any, reified T : Any> get(key: K): T? {
        return get(key, T::class)
    }

    fun push() {
        stack.add(mutableMapOf())
    }

    fun pop() {
        stack.removeLast()
    }
}
