package org.houseofcards.engine.resource

import org.houseofcards.engine.*

data class FontResource(
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "font"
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
        val size: Int = 32,
        @all:JsonProperty
        val scale: Float = 1.0f,
        @all:JsonProperty
        val face: Long = 0L,
    )

    var cache: Font? = null

    context(engine: Engine)
    fun load(): Font {
        when (val value = cache) {
            null -> Unit
            else -> return value
        }

        val descriptor = when {
            name.endsWith(".ttf") -> Descriptor(name)

            name.endsWith(".json") -> {
                val json = open { parseJson(it.bufferedReader().readText()) }

                json.fromJson<Descriptor>()
            }

            else -> error("invalid font $name")
        }

        val value = engine.open(name) {
            Font.load(
                it,
                descriptor.size,
                descriptor.scale,
                descriptor.face,
            )
        }
        cache = value
        return value
    }

    context(engine: Engine)
    fun <T> load(block: (Font) -> T): T = load().let(block)
}
