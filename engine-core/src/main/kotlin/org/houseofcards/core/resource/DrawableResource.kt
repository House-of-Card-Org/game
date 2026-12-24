package org.houseofcards.core.resource

import org.houseofcards.core.*
import org.houseofcards.core.data.Drawable

data class DrawableResource(
    override val loader: ClassLoader,
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "drawable"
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
        val cols: Int = 1,
        @all:JsonProperty
        val rows: Int = 1,
    )

    fun descriptor(): Descriptor {
        val json = open { parseJson(it.bufferedReader().readText()) }

        return json.fromJson<Descriptor>()
    }

    fun <T> descriptor(block: (Descriptor) -> T): T = descriptor().let(block)

    private var cache: Drawable? = null

    context(engine: Engine)
    fun load(): Drawable =
        when (val value = cache) {
            null -> descriptor { descriptor ->
                engine.open(loader, descriptor.name) {
                    Drawable.load(
                        descriptor,
                        it,
                    )
                }.also { cache = it }
            }

            else -> value
        }

    context(engine: Engine)
    fun <T> load(block: (Drawable) -> T): T = load().let(block)

    override fun close() = Unit
}
