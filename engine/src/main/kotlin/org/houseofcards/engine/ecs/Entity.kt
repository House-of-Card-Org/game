package org.houseofcards.engine.ecs

class Entity(
    val scene: Scene,
    val id: Int,
) {
    var enable: Boolean
        get() = scene.enable(id)
        set(value) = scene.enable(id, value)

    val children get() = scene.children(id)
    val parent get() = scene.parent(id)

    val transform: Transform?
        get() = component()

    fun entity(block: Entity.() -> Unit): Entity {
        return scene.entity(id, block)
    }

    fun <T : Component> component(factory: (Entity) -> T, block: T.() -> Unit = {}): T {
        return scene.component(id, factory, block)
    }

    inline fun <reified T : Component> component(): T? {
        return scene.component(id)
    }
}
