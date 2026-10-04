package org.houseofcards.engine

import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL43.*

class Shader(type: Type) : AutoCloseable {

    enum class Type(val value: Int) {
        Compute(GL_COMPUTE_SHADER),
        Vertex(GL_VERTEX_SHADER),
        TessControl(GL_TESS_CONTROL_SHADER),
        TessEvaluation(GL_TESS_EVALUATION_SHADER),
        Geometry(GL_GEOMETRY_SHADER),
        Fragment(GL_FRAGMENT_SHADER),
    }

    val handle = glCreateShader(type.value)

    fun source(string: String) {
        glShaderSource(handle, string)
    }

    fun compile() {
        glCompileShader(handle)
    }

    override fun close() {
        glDeleteShader(handle)
    }
}
