package org.houseofcards.core.resource

import org.houseofcards.core.*
import org.houseofcards.core.data.Shader
import org.houseofcards.core.gl.GlShader

data class ShaderResource(
    override val loader: ClassLoader,
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "shader"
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
        val stage: GlShader.Type = GlShader.Type.COMPUTE,
    )

    fun descriptor(): Descriptor {
        val json = open { parseJson(it.bufferedReader().readText()) }

        return json.fromJson<Descriptor>()
    }

    fun <T> descriptor(block: (Descriptor) -> T): T = descriptor().let(block)

    private var cache: Shader? = null

    context(engine: Engine)
    fun load(): Shader =
        when (val value = cache) {
            null -> descriptor { descriptor ->
                engine.open(loader, descriptor.name) {
                    Shader.load(
                        descriptor,
                        it,
                    )
                }.also { cache = it }
            }

            else -> value
        }

    context(engine: Engine)
    fun <T> load(block: (Shader) -> T): T = load().let(block)

    override fun close() = Unit
}
