package org.houseofcards.engine.ecs

@JvmInline
value class EntityId(val value: Int)

class Entity(
    val scene: Scene,
    val id: EntityId,
) {
    var enable: Boolean
        get() = scene.enable(id)
        set(value) = scene.enable(id, value)

    fun entity(block: Entity.() -> Unit): Entity {
        return scene.entity(id, block)
    }

    fun <T : Component> component(factory: (EntityId) -> T, block: T.() -> Unit = {}): T {
        return scene.component(id, factory, block)
    }

    inline fun <reified T : Component> component(): T? {
        return scene.component(id)
    }
}
