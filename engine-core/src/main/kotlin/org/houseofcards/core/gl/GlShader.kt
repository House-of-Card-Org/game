package org.houseofcards.core.gl

import org.houseofcards.core.data.Shader
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL43.*

class GlShader(type: Type) : AutoCloseable {

    enum class Type(val value: Int) {
        COMPUTE(GL_COMPUTE_SHADER),
        VERTEX(GL_VERTEX_SHADER),
        TESS_CONTROL(GL_TESS_CONTROL_SHADER),
        TESS_EVALUATION(GL_TESS_EVALUATION_SHADER),
        GEOMETRY(GL_GEOMETRY_SHADER),
        FRAGMENT(GL_FRAGMENT_SHADER),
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

fun shader(data: Shader): GlShader =
    shader(data.stage) {
        source(data.source)
        compile()
    }
