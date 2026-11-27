package org.houseofcards.engine.resource

data class AudioResource(
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "audio"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')
}
