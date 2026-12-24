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

    fun descriptor(): Descriptor {
        val json = open { parseJson(it.bufferedReader().readText()) }

        return json.fromJson<Descriptor>()
    }

    fun <T> descriptor(block: (Descriptor) -> T): T = descriptor().let(block)

    private var cache: Font? = null

    context(engine: Engine)
    fun load(): Font =
        when (val value = cache) {
            null -> descriptor { descriptor ->
                engine.open(loader, descriptor.name) {
                    Font.load(
                        it,
                        descriptor.size,
                        descriptor.scale,
                        descriptor.face,
                    )
                }.also { cache = it }
            }

            else -> value
        }

    context(engine: Engine)
    fun <T> load(block: (Font) -> T): T = load().let(block)

    override fun close() {
        cache?.close()
    }
}
