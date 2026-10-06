package org.houseofcards.engine.ecs

import kotlin.reflect.KClass

class Entity(
    val scene: Scene,
    val entity: Entity? = null,
) : Iterable<Entity> {

    var enable: Boolean = false
    var layer: Int = 0

    val components = mutableListOf<Component>()
    val entities = mutableListOf<Entity>()

    fun <T : Component> component(factory: (Scene, Entity) -> T, block: T.() -> Unit = {}): T {
        val component = factory(scene, this).apply(block)
        components += component
        return component
    }

    fun entity(block: Entity.() -> Unit): Entity {
        val entity = Entity(scene, this).apply(block)
        entities.add(entity)
        return entity
    }

    inline fun <reified T : Component> get(): T? {
        for (component in components)
            if (component is T)
                return component
        return null
    }

    inline fun <reified T : Component> getAll(): List<T> {
        val result = mutableListOf<T>()
        for (component in components)
            if (component is T)
                result += component
        return result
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

    override fun iterator(): Iterator<Entity> {
        return entities.iterator()
    }
}
