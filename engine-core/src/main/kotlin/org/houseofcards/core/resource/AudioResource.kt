package org.houseofcards.core.resource

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable
import org.houseofcards.core.fromJson
import org.houseofcards.core.parseJson

data class AudioResource(
    override val loader: ClassLoader,
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "audio"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')

    @JsonSerializable
    data class Descriptor(
        @all:JsonProperty
        val name: String,
    )

    fun descriptor(): Descriptor {
        val json = open { parseJson(it.bufferedReader().readText()) }

        return json.fromJson<Descriptor>()
    }

    fun <T> descriptor(block: (Descriptor) -> T): T = descriptor().let(block)

    override fun close() = Unit
}
