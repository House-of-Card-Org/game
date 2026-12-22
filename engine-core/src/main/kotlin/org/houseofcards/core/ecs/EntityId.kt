package org.houseofcards.core.ecs

@JvmInline
value class EntityId(val value: Int) {
    companion object {
        val NULL = EntityId(-1)
    }
}
