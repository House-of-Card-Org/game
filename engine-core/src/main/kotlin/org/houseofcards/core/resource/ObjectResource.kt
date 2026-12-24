package org.houseofcards.core.resource

import org.houseofcards.core.*
import org.houseofcards.core.data.Object

data class ObjectResource(
    override val loader: ClassLoader,
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "object"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')

    @JsonSerializable
    data class Descriptor(
        @all:JsonProperty
        val name: String,
        @all:JsonProperty
        val static: Boolean = true,
    )

    var cache: Object? = null

    context(engine: Engine)
    fun load(): Object {
        when (val value = cache) {
            null -> Unit
            else -> return value
        }

        val json = open { parseJson(it.bufferedReader().readText()) }

        val descriptor = json.fromJson<Descriptor>()

        val value = engine.open(loader, descriptor.name) {
            Object.load(
                descriptor,
                it,
            )
        }
        cache = value
        return value
    }

    context(engine: Engine)
    fun <T> load(block: (Object) -> T): T = load().let(block)

    override fun close() = Unit
}
