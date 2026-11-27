package org.houseofcards.engine.resource

import org.houseofcards.engine.*
import org.houseofcards.engine.data.Drawable

data class DrawableResource(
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

    var cache: Drawable? = null

    context(engine: Engine)
    fun load(): Drawable {
        when (val value = cache) {
            null -> Unit
            else -> return value
        }

        val descriptor = when {
            name.endsWith(".png") -> Descriptor(name)

            name.endsWith(".json") -> {
                val json = open { parseJson(it.bufferedReader().readText()) }

                json.fromJson<Descriptor>()
            }

            else -> error("invalid drawable $name")
        }

        val value = engine.open(descriptor.name) {
            Drawable.load(
                descriptor,
                it,
            )
        }
        cache = value
        return value
    }

    context(engine: Engine)
    fun <T> load(block: (Drawable) -> T): T = load().let(block)
}
