package org.houseofcards.engine

import org.houseofcards.core.Engine
import org.houseofcards.core.gl.program
import org.houseofcards.core.gl.shader
import org.houseofcards.core.mesh
import org.houseofcards.core.resource.ObjectResource
import org.houseofcards.core.resource.ShaderResource

fun main(args: Array<String>) {
    val injectedPlugins = mutableListOf<String>()

    var i = 0
    while (i < args.size) {
        when (args[i++]) {
            "--plugin" -> {
                require(i < args.size)
                injectedPlugins += args[i++]
            }

            else -> Unit
        }
    }

    Engine(injectedPlugins).apply {
        onStart {
            mesh.plane = resource<ObjectResource>("plane").load(::mesh)

            val flatVertexShader = resource<ShaderResource>("flat-vertex").load(::shader)
            val flatFragmentShader = resource<ShaderResource>("flat-fragment").load(::shader)

            program.flat = program {
                attach(flatVertexShader)
                attach(flatFragmentShader)

                link()
                validate()
            }

            flatVertexShader.close()
            flatFragmentShader.close()

            val fontVertexShader = resource<ShaderResource>("font-vertex").load(::shader)
            val fontFragmentShader = resource<ShaderResource>("font-fragment").load(::shader)

            program.font = program {
                attach(fontVertexShader)
                attach(fontFragmentShader)

                link()
                validate()
            }

            fontVertexShader.close()
            fontFragmentShader.close()
        }

        onStop {
            mesh.plane.close()

            program.flat.close()
            program.font.close()
        }
    }.use(Engine::run)
}
