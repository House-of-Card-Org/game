package org.houseofcards.engine.scene

import org.houseofcards.engine.ecs.Component
import org.houseofcards.engine.ecs.EntityId

class SceneBuilder {

    class EntityBuilder(
        val scene: SceneBuilder,
        val id: EntityId,
    ) {
        var enable: Boolean
            get() = scene.enable(id)
            set(value) = scene.enable(id, value)

        fun entity(block: EntityBuilder.() -> Unit): EntityId {
            return scene.entity(id, block)
        }

        fun <T : Component> component(factory: (EntityId) -> T, block: T.() -> Unit = {}): T {
            return scene.component(id, factory, block)
        }
    }

    private var id = 0

    private val enable = mutableMapOf<EntityId, Boolean>()
    private val parent = mutableMapOf<EntityId, EntityId>()
    private val children = mutableMapOf<EntityId, MutableList<EntityId>>()
    private val components = mutableMapOf<EntityId, MutableList<Component>>()

    fun enable(id: EntityId): Boolean {
        return enable[id] ?: false
    }

    fun enable(id: EntityId, value: Boolean) {
        enable[id] = value
    }

    fun entity(pid: EntityId? = null, block: EntityBuilder.() -> Unit): EntityId {
        val id = EntityId(id++)

        if (pid != null) {
            parent[id] = pid
            children.getOrPut(pid, ::mutableListOf).add(id)
        }

        EntityBuilder(this, id).apply(block)

        return id
    }

    fun <T : Component> component(id: EntityId, factory: (EntityId) -> T, block: T.() -> Unit): T {
        val component = factory(id)
        components.getOrPut(id, ::mutableListOf).add(component)
        return component.apply(block)
    }

    fun build(): SceneData =
        SceneData(
            enable.toMap(),
            parent.toMap(),
            children.toMap(),
            components.toMap(),
        )
}

fun scene(block: SceneBuilder.() -> Unit): SceneData {
    return SceneBuilder().apply(block).build()
}
