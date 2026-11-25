package org.houseofcards.engine.scene

import org.houseofcards.engine.ecs.Component
import org.houseofcards.engine.ecs.EntityId
import kotlin.reflect.KClass

class SceneData(
    private val enable: Map<EntityId, Boolean>,
    private val parent: Map<EntityId, EntityId>,
    private val children: Map<EntityId, List<EntityId>>,
    private val components: Map<EntityId, List<Component>>,
) : Iterable<Pair<EntityId, Boolean>> {

    override fun iterator(): Iterator<Pair<EntityId, Boolean>> {
        return enable.entries.map { it.key to it.value }.iterator()
    }

    fun enable(id: EntityId): Boolean {
        return enable[id] ?: false
    }

    fun parent(id: EntityId): EntityId? {
        return parent[id]
    }

    fun children(id: EntityId): List<EntityId> {
        return children[id].orEmpty()
    }

    fun components(id: EntityId): List<Component> {
        return components[id].orEmpty()
    }

    inline fun <reified T : Component> component(id: EntityId): T? {
        for (component in components(id))
            if (component is T)
                return component
        return null
    }

    fun with(vararg query: KClass<out Component>, pid: EntityId? = null): List<EntityId> =
        with(query.asList(), pid)

    fun with(query: List<KClass<out Component>>, pid: EntityId?): List<EntityId> {
        return buildList {
            for ((id, components) in components) {
                if (parent[id] != pid) continue
                if (query.all { k -> components.any { c -> k.isInstance(c) } }) {
                    add(id)
                }
            }
        }
    }
}
