package org.houseofcards.engine

@JvmInline
value class ResourceId<T : Any>(val handle: Int) {
    companion object {
        val NULL: ResourceId<Font> = ResourceId(0)
    }
}
