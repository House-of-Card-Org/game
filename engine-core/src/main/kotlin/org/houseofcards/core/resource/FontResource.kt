package org.houseofcards.core.resource

import org.houseofcards.core.*

data class FontResource(
    override val loader: ClassLoader,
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

        val json = open { parseJson(it.bufferedReader().readText()) }

        val descriptor = json.fromJson<Descriptor>()

        val value = engine.open(loader, descriptor.name) {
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

    override fun close() {
        cache?.close()
    }
}
