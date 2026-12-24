package org.houseofcards.core.resource

import org.houseofcards.core.JsonNode
import org.houseofcards.core.parseJson

data class DataResource(
    override val loader: ClassLoader,
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "data"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')

    private var cache: JsonNode? = null

    fun raw(): JsonNode =
        when (val value = cache) {
            null ->
                open { it.bufferedReader().readText() }
                    .let(::parseJson)
                    .also { cache = it }

            else -> value
        }

    fun <T> raw(block: (JsonNode) -> T): T = raw().let(block)

    override fun close() = Unit
}
