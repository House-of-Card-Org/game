package org.houseofcards.engine.resource

import org.houseofcards.engine.*
import org.houseofcards.engine.data.Shader
import org.houseofcards.engine.gl.GlShader

data class ShaderResource(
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

    var cache: Shader? = null

    context(engine: Engine)
    fun load(): Shader {
        when (val value = cache) {
            null -> Unit
            else -> return value
        }

        val descriptor = when {
            name.endsWith(".glsl") -> Descriptor(name)

            name.endsWith(".json") -> {
                val json = open { parseJson(it.bufferedReader().readText()) }

                json.fromJson<Descriptor>()
            }

            else -> error("invalid shader $name")
        }

        val value = engine.open(descriptor.name) {
            Shader.load(
                descriptor,
                it,
            )
        }
        cache = value
        return value
    }

    context(engine: Engine)
    fun <T> load(block: (Shader) -> T): T = load().let(block)
}
