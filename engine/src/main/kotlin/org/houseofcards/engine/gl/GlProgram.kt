package org.houseofcards.engine.gl

import org.joml.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL41.*

class GlProgram : AutoCloseable {

    val handle = glCreateProgram()

    private val deleteAfterLink = mutableListOf<GlShader>()

    fun attach(shader: GlShader) {
        glAttachShader(handle, shader.handle)
    }

    fun attach(type: GlShader.Type, block: GlShader.() -> Unit = {}) {
        val shader = shader(type, block).apply(this::attach)
        deleteAfterLink += shader
    }

    fun link() {
        glLinkProgram(handle)

        val status = IntArray(1)
        glGetProgramiv(handle, GL_LINK_STATUS, status)
        if (status[0] != GL_TRUE) {
            val message = glGetProgramInfoLog(handle)
            error(message)
        }

        for (shader in deleteAfterLink)
            shader.close()
        deleteAfterLink.clear()
    }

    fun validate() {
        glValidateProgram(handle)

        val status = IntArray(1)
        glGetProgramiv(handle, GL_VALIDATE_STATUS, status)
        if (status[0] != GL_TRUE) {
            val message = glGetProgramInfoLog(handle)
            error(message)
        }
    }

    fun bind(block: (GlProgram) -> Unit) {
        glUseProgram(handle)
        block(this)
        glUseProgram(0)
    }

    fun uniform(name: String, block: (Int) -> Unit) {
        val location = glGetUniformLocation(handle, name)
        block(location)
    }

    fun uniform(name: String, v0: Float) {
        uniform(name) { glProgramUniform1f(handle, it, v0) }
    }

    fun uniform(name: String, v0: Float, v1: Float) {
        uniform(name) { glProgramUniform2f(handle, it, v0, v1) }
    }

    fun uniform(name: String, v: Vector2fc) {
        uniform(name) { glProgramUniform2f(handle, it, v[0], v[1]) }
    }

    fun uniform(name: String, v0: Float, v1: Float, v2: Float) {
        uniform(name) { glProgramUniform3f(handle, it, v0, v1, v2) }
    }

    fun uniform(name: String, v: Vector3fc) {
        uniform(name) { glProgramUniform3f(handle, it, v[0], v[1], v[2]) }
    }

    fun uniform(name: String, v0: Float, v1: Float, v2: Float, v3: Float) {
        uniform(name) { glProgramUniform4f(handle, it, v0, v1, v2, v3) }
    }

    fun uniform(name: String, v: Vector4fc) {
        uniform(name) { glProgramUniform4f(handle, it, v[0], v[1], v[2], v[3]) }
    }

    fun uniform(name: String, v0: Int) {
        uniform(name) { glProgramUniform1i(handle, it, v0) }
    }

    fun uniform(name: String, v0: Int, v1: Int) {
        uniform(name) { glProgramUniform2i(handle, it, v0, v1) }
    }

    fun uniform(name: String, v: Vector2ic) {
        uniform(name) { glProgramUniform2i(handle, it, v[0], v[1]) }
    }

    fun uniform(name: String, v0: Int, v1: Int, v2: Int) {
        uniform(name) { glProgramUniform3i(handle, it, v0, v1, v2) }
    }

    fun uniform(name: String, v: Vector3ic) {
        uniform(name) { glProgramUniform3i(handle, it, v[0], v[1], v[2]) }
    }

    fun uniform(name: String, v0: Int, v1: Int, v2: Int, v3: Int) {
        uniform(name) { glProgramUniform4i(handle, it, v0, v1, v2, v3) }
    }

    fun uniform(name: String, v: Vector4ic) {
        uniform(name) { glProgramUniform4i(handle, it, v[0], v[1], v[2], v[3]) }
    }

    fun uniformU(name: String, v0: Int) {
        uniform(name) { glProgramUniform1ui(handle, it, v0) }
    }

    fun uniformU(name: String, v0: Int, v1: Int) {
        uniform(name) { glProgramUniform2ui(handle, it, v0, v1) }
    }

    fun uniformU(name: String, v: Vector2ic) {
        uniform(name) { glProgramUniform2ui(handle, it, v[0], v[1]) }
    }

    fun uniformU(name: String, v0: Int, v1: Int, v2: Int) {
        uniform(name) { glProgramUniform3ui(handle, it, v0, v1, v2) }
    }

    fun uniformU(name: String, v: Vector3ic) {
        uniform(name) { glProgramUniform3ui(handle, it, v[0], v[1], v[2]) }
    }

    fun uniformU(name: String, v0: Int, v1: Int, v2: Int, v3: Int) {
        uniform(name) { glProgramUniform4ui(handle, it, v0, v1, v2, v3) }
    }

    fun uniformU(name: String, v: Vector4ic) {
        uniform(name) { glProgramUniform4ui(handle, it, v[0], v[1], v[2], v[3]) }
    }

    fun uniform(name: String, vararg value: Float) {
        uniform(name) {
            when {
                value.size % 4 == 0 -> glProgramUniform4fv(handle, it, value)
                value.size % 3 == 0 -> glProgramUniform3fv(handle, it, value)
                value.size % 2 == 0 -> glProgramUniform2fv(handle, it, value)
                else -> glProgramUniform1fv(handle, it, value)
            }
        }
    }

    fun uniform1(name: String, vararg value: Float) {
        uniform(name) { glProgramUniform1fv(handle, it, value) }
    }

    fun uniform2(name: String, vararg value: Float) {
        require(value.size % 2 == 0)
        uniform(name) { glProgramUniform2fv(handle, it, value) }
    }

    fun uniform3(name: String, vararg value: Float) {
        require(value.size % 3 == 0)
        uniform(name) { glProgramUniform3fv(handle, it, value) }
    }

    fun uniform4(name: String, vararg value: Float) {
        require(value.size % 4 == 0)
        uniform(name) { glProgramUniform4fv(handle, it, value) }
    }

    fun uniform(name: String, vararg value: Vector2fc) {
        uniform(name) { location ->
            glProgramUniform2fv(
                handle,
                location,
                value.flatMap { it.get(FloatArray(2)).asIterable() }.toFloatArray(),
            )
        }
    }

    fun uniform(name: String, vararg value: Vector3fc) {
        uniform(name) { location ->
            glProgramUniform3fv(
                handle,
                location,
                value.flatMap { it.get(FloatArray(3)).asIterable() }.toFloatArray(),
            )
        }
    }

    fun uniform(name: String, vararg value: Vector4fc) {
        uniform(name) { location ->
            glProgramUniform4fv(
                handle,
                location,
                value.flatMap { it.get(FloatArray(4)).asIterable() }.toFloatArray(),
            )
        }
    }

    fun uniform(name: String, vararg value: Int) {
        uniform(name) {
            when {
                value.size % 4 == 0 -> glProgramUniform4iv(handle, it, value)
                value.size % 3 == 0 -> glProgramUniform3iv(handle, it, value)
                value.size % 2 == 0 -> glProgramUniform2iv(handle, it, value)
                else -> glProgramUniform1iv(handle, it, value)
            }
        }
    }

    fun uniform1(name: String, vararg value: Int) {
        uniform(name) { glProgramUniform1iv(handle, it, value) }
    }

    fun uniform2(name: String, vararg value: Int) {
        require(value.size % 2 == 0)
        uniform(name) { glProgramUniform2iv(handle, it, value) }
    }

    fun uniform3(name: String, vararg value: Int) {
        require(value.size % 3 == 0)
        uniform(name) { glProgramUniform3iv(handle, it, value) }
    }

    fun uniform4(name: String, vararg value: Int) {
        require(value.size % 4 == 0)
        uniform(name) { glProgramUniform4iv(handle, it, value) }
    }

    fun uniform(name: String, vararg value: Vector2ic) {
        uniform(name) { location ->
            glProgramUniform2iv(
                handle,
                location,
                value.flatMap { it.get(IntArray(2)).asIterable() }.toIntArray(),
            )
        }
    }

    fun uniform(name: String, vararg value: Vector3ic) {
        uniform(name) { location ->
            glProgramUniform3iv(
                handle,
                location,
                value.flatMap { it.get(IntArray(3)).asIterable() }.toIntArray(),
            )
        }
    }

    fun uniform(name: String, vararg value: Vector4ic) {
        uniform(name) { location ->
            glProgramUniform4iv(
                handle,
                location,
                value.flatMap { it.get(IntArray(4)).asIterable() }.toIntArray(),
            )
        }
    }

    fun uniformU(name: String, vararg value: Int) {
        uniform(name) {
            when {
                value.size % 4 == 0 -> glProgramUniform4uiv(handle, it, value)
                value.size % 3 == 0 -> glProgramUniform3uiv(handle, it, value)
                value.size % 2 == 0 -> glProgramUniform2uiv(handle, it, value)
                else -> glProgramUniform1uiv(handle, it, value)
            }
        }
    }

    fun uniform1U(name: String, vararg value: Int) {
        uniform(name) { glProgramUniform1uiv(handle, it, value) }
    }

    fun uniform2U(name: String, vararg value: Int) {
        require(value.size % 2 == 0)
        uniform(name) { glProgramUniform2uiv(handle, it, value) }
    }

    fun uniform3U(name: String, vararg value: Int) {
        require(value.size % 3 == 0)
        uniform(name) { glProgramUniform3uiv(handle, it, value) }
    }

    fun uniform4U(name: String, vararg value: Int) {
        require(value.size % 4 == 0)
        uniform(name) { glProgramUniform4uiv(handle, it, value) }
    }

    fun uniformU(name: String, vararg value: Vector2ic) {
        uniform(name) { location ->
            glProgramUniform2uiv(
                handle,
                location,
                value.flatMap { it.get(IntArray(2)).asIterable() }.toIntArray(),
            )
        }
    }

    fun uniformU(name: String, vararg value: Vector3ic) {
        uniform(name) { location ->
            glProgramUniform3uiv(
                handle,
                location,
                value.flatMap { it.get(IntArray(3)).asIterable() }.toIntArray(),
            )
        }
    }

    fun uniformU(name: String, vararg value: Vector4ic) {
        uniform(name) { location ->
            glProgramUniform4uiv(
                handle,
                location,
                value.flatMap { it.get(IntArray(4)).asIterable() }.toIntArray(),
            )
        }
    }

    fun uniform(name: String, transpose: Boolean, vararg value: Float) {
        uniform(name) { location ->
            when {
                value.size % (4 * 4) == 0 ->
                    glProgramUniformMatrix4fv(
                        handle,
                        location,
                        transpose,
                        value,
                    )

                value.size % (3 * 3) == 0 ->
                    glProgramUniformMatrix3fv(
                        handle,
                        location,
                        transpose,
                        value,
                    )

                value.size % (2 * 2) == 0 ->
                    glProgramUniformMatrix2fv(
                        handle,
                        location,
                        transpose,
                        value,
                    )

                else -> error("invalid matrix uniform value: size must be multiple of 16, 9 or 4 to fit square matrices")
            }
        }
    }

    fun uniform2(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (2 * 2) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix2fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform2x3(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (2 * 3) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix2x3fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform2x4(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (2 * 4) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix2x4fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform3(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (3 * 3) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix3fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform3x2(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (3 * 2) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix3x2fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform3x4(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (3 * 4) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix3x4fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform4(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (4 * 4) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix4fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform4x2(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (4 * 2) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix4x2fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform4x3(name: String, transpose: Boolean, vararg value: Float) {
        require(value.size % (4 * 3) == 0)
        uniform(name) { location ->
            glProgramUniformMatrix4x3fv(
                handle,
                location,
                transpose,
                value,
            )
        }
    }

    fun uniform(name: String, transpose: Boolean, vararg value: Matrix2fc) {
        uniform(name) { location ->
            glProgramUniformMatrix2fv(
                handle,
                location,
                transpose,
                value.flatMap { it.get(FloatArray(2 * 2)).asIterable() }.toFloatArray(),
            )
        }
    }

    fun uniform(name: String, transpose: Boolean, vararg value: Matrix3fc) {
        uniform(name) { location ->
            glProgramUniformMatrix3fv(
                handle,
                location,
                transpose,
                value.flatMap { it.get(FloatArray(3 * 3)).asIterable() }.toFloatArray(),
            )
        }
    }

    fun uniform(name: String, transpose: Boolean, vararg value: Matrix4fc) {
        uniform(name) { location ->
            glProgramUniformMatrix4fv(
                handle,
                location,
                transpose,
                value.flatMap { it.get(FloatArray(4 * 4)).asIterable() }.toFloatArray(),
            )
        }
    }

    fun uniform(name: String, transpose: Boolean, vararg value: Matrix3x2fc) {
        uniform(name) { location ->
            glProgramUniformMatrix3x2fv(
                handle,
                location,
                transpose,
                value.flatMap { it.get(FloatArray(3 * 2)).asIterable() }.toFloatArray(),
            )
        }
    }

    fun uniform(name: String, transpose: Boolean, vararg value: Matrix4x3fc) {
        uniform(name) { location ->
            glProgramUniformMatrix4x3fv(
                handle,
                location,
                transpose,
                value.flatMap { it.get(FloatArray(4 * 3)).asIterable() }.toFloatArray(),
            )
        }
    }

    override fun close() {
        glDeleteProgram(handle)
    }
}

fun program(block: GlProgram.() -> Unit = {}): GlProgram {
    return GlProgram().apply(block)
}
