package org.houseofcards.engine

import org.lwjgl.opengl.GL20.*

class Program : AutoCloseable {

    val handle = glCreateProgram()

    fun attach(shader: Int) {
        glAttachShader(handle, shader)
    }

    fun attach(shader: Shader) {
        attach(shader.handle)
    }

    fun attach(type: Shader.Type, block: Shader.() -> Unit) {
        Shader(type).apply(block).use(this::attach)
    }

    fun link() {
        glLinkProgram(handle)
    }

    fun validate() {
        glValidateProgram(handle)
    }

    fun bind(block: () -> Unit) {
        glUseProgram(handle)
        block()
        glUseProgram(0)
    }

    override fun close() {
        glDeleteProgram(handle)
    }
}

fun program(block: Program.() -> Unit): Program {
    return Program().apply(block)
}
