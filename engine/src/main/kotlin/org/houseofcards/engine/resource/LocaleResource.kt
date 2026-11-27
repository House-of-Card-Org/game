package org.houseofcards.engine.resource

data class LocaleResource(
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "locale"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')
}
