package org.houseofcards.core.resource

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

    override fun close() = Unit
}
