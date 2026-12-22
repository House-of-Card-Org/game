package org.houseofcards.core.resource

import org.houseofcards.core.*
import org.houseofcards.core.data.Object

data class ObjectResource(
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

        val descriptor = when {
            name.endsWith(".obj") -> Descriptor(name)

            name.endsWith(".json") -> {
                val json = open { parseJson(it.bufferedReader().readText()) }

                json.fromJson<Descriptor>()
            }

            else -> error("invalid object $name")
        }

        val value = engine.open(descriptor.name) {
            Object.load(
                descriptor,
                it,
            )
        }
        cache = value
        return value
    }
}
