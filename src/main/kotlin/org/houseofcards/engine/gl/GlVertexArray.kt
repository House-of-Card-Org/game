package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL45.*

class GlVertexArray : AutoCloseable {

    enum class Type(val value: Int) {
        Byte(GL_BYTE),
        Short(GL_SHORT),
        Int(GL_INT),
        Fixed(GL_FIXED),
        Float(GL_FLOAT),
        Half(GL_HALF_FLOAT),
        Double(GL_DOUBLE),
        UnsignedByte(GL_UNSIGNED_BYTE),
        UnsignedShort(GL_UNSIGNED_SHORT),
        UnsignedInt(GL_UNSIGNED_INT),
        Int2101010Rev(GL_INT_2_10_10_10_REV),
        UnsignedInt2101010Rev(GL_UNSIGNED_INT_2_10_10_10_REV),
        UnsignedInt10F11F11FRev(GL_UNSIGNED_INT_10F_11F_11F_REV),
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
