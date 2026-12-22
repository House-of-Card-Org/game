package org.houseofcards.core.data

import org.houseofcards.core.gl.GlShader
import org.houseofcards.core.resource.ShaderResource
import java.io.InputStream

data class Shader(
    val source: String,
    val stage: GlShader.Type,
) {
    companion object {
        fun load(
            descriptor: ShaderResource.Descriptor,
            stream: InputStream,
        ): Shader {
            val source = stream.bufferedReader().readText()

            return Shader(
                source,
                descriptor.stage,
            )
        }
    }
}
