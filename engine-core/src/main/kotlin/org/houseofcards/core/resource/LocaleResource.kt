package org.houseofcards.core.resource

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable
import org.houseofcards.core.fromJson
import org.houseofcards.core.parseJson

data class LocaleResource(
    override val loader: ClassLoader,
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "locale"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')

    @JsonSerializable
    data class Descriptor(
        @all:JsonProperty
        val id: String,
        @all:JsonProperty
        val label: String,
        @all:JsonProperty
        val country: String,
        @all:JsonProperty
        val values: Map<String, String> = emptyMap(),
    )

    fun descriptor(): Descriptor {
        val json = open { parseJson(it.bufferedReader().readText()) }

        return json.fromJson<Descriptor>()
    }

    fun <T> descriptor(block: (Descriptor) -> T): T = descriptor().let(block)

    override fun close() = Unit
}
