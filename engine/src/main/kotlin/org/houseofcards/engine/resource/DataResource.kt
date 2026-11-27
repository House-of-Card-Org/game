package org.houseofcards.engine.resource

data class DataResource(
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "data"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')
}
