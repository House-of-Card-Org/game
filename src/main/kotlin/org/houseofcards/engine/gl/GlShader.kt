package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL43.*

class GlShader(type: Type) : AutoCloseable {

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

        val status = IntArray(1)
        glGetShaderiv(handle, GL_COMPILE_STATUS, status)
        if (status[0] != GL_TRUE) {
            val message = glGetShaderInfoLog(handle)
            error(message)
        }
    }

    override fun close() {
        glDeleteShader(handle)
    }
}

fun shader(type: GlShader.Type, block: GlShader.() -> Unit = {}): GlShader {
    return GlShader(type).apply(block)
}
