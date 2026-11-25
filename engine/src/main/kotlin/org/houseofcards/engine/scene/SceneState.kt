package org.houseofcards.engine.scene

import org.houseofcards.engine.ecs.EntityId
import kotlin.reflect.KClass
import kotlin.reflect.cast

class SceneState {

    private val enable = mutableMapOf<EntityId, Boolean>()
    private val frame = mutableMapOf<Any, Any>()

    fun enable(id: EntityId): Boolean {
        return enable.getOrPut(id) { true }
    }

    fun enable(id: EntityId, value: Boolean) {
        enable[id] = value
    }

    operator fun <K : Any, T : Any> get(key: K, klass: KClass<out T>, compute: () -> T): T {
        return when (val value = frame[key]) {
            null -> {
                val next = compute()
                frame[key] = next
                next
            }

            else -> klass.cast(value)
        }
    }

    inline operator fun <K : Any, reified T : Any> get(key: K, noinline compute: () -> T): T {
        return get(key, T::class, compute)
    }

    operator fun <K : Any, T : Any> set(key: K, value: T) {
        frame[key] = value
    }

    fun reset(data: SceneData) {
        enable.clear()
        frame.clear()

        for ((id, value) in data)
            enable[id] = value
    }
}
