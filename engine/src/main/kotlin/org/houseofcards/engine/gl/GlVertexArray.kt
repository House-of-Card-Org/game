package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL45.*

class GlVertexArray : AutoCloseable {

    enum class Type(val value: Int) {
        BYTE(GL_BYTE),
        SHORT(GL_SHORT),
        INT(GL_INT),
        FIXED(GL_FIXED),
        FLOAT(GL_FLOAT),
        HALF(GL_HALF_FLOAT),
        DOUBLE(GL_DOUBLE),
        UNSIGNED_BYTE(GL_UNSIGNED_BYTE),
        UNSIGNED_SHORT(GL_UNSIGNED_SHORT),
        UNSIGNED_INT(GL_UNSIGNED_INT),
        INT_2_10_10_10_REV(GL_INT_2_10_10_10_REV),
        UNSIGNED_INT_2_10_10_10_REV(GL_UNSIGNED_INT_2_10_10_10_REV),
        UNSIGNED_INT_10F_11F_11F_REV(GL_UNSIGNED_INT_10F_11F_11F_REV),
    }

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    init {
        glCreateVertexArrays(handles)
    }

    fun enable(attribute: Int) {
        glEnableVertexArrayAttrib(handle, attribute)
    }

    fun disable(attribute: Int) {
        glDisableVertexArrayAttrib(handle, attribute)
    }

    fun binding(attribute: Int, binding: Int) {
        glVertexArrayAttribBinding(handle, attribute, binding)
    }

    fun format(attribute: Int, size: Int, type: Int, normalized: Boolean, offset: Int) {
        glVertexArrayAttribFormat(handle, attribute, size, type, normalized, offset)
    }

    fun format(attribute: Int, size: Int, type: Type, normalized: Boolean, offset: Int) {
        format(attribute, size, type.value, normalized, offset)
    }

    fun vertices(binding: Int, buffer: GlBuffer, offset: Long, stride: Int) {
        glVertexArrayVertexBuffer(handle, binding, buffer.handle, offset, stride)
    }

    fun elements(buffer: GlBuffer) {
        glVertexArrayElementBuffer(handle, buffer.handle)
    }

    fun bind(block: (GlVertexArray) -> Unit) {
        glBindVertexArray(handle)
        block(this)
        glBindVertexArray(0)
    }

    override fun close() {
        glDeleteVertexArrays(handles)
    }
}

fun vertexArray(block: GlVertexArray.() -> Unit = {}): GlVertexArray {
    return GlVertexArray().apply(block)
}
