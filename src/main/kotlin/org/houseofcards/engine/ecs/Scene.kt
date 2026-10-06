package org.houseofcards.engine.ecs

import kotlin.reflect.KClass

class Scene {

    val entities = mutableListOf<Entity>()

    fun entity(block: Entity.() -> Unit): Entity {
        val entity = Entity(this).apply(block)
        entities.add(entity)
        return entity
    }

    fun <T : Component> firstWith(klass: KClass<T>): Entity? {
        for (entity in entities) {
            return entity.firstWith(klass) ?: continue
        }
        return null
    }

    inline fun <reified T : Component> firstWith(): Entity? {
        return firstWith(T::class)
    }

    fun <T : Component> allWith(klass: KClass<T>): List<Entity> {
        val result = mutableListOf<Entity>()
        for (entity in entities) {
            result.addAll(entity.allWith(klass))
        }
        return result
    }

    inline fun <reified T : Component> allWith(): List<Entity> {
        return allWith(T::class)
    }
}

fun scene(block: Scene.() -> Unit): Scene {
    return Scene().apply(block)
}
