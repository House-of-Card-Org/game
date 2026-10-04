package org.houseofcards.engine

import org.lwjgl.opengl.GL45.*

class VertexArray : AutoCloseable {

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

    fun vertices(binding: Int, buffer: Int, offset: Long, stride: Int) {
        glVertexArrayVertexBuffer(handle, binding, buffer, offset, stride)
    }

    fun vertices(binding: Int, buffer: Buffer, offset: Long, stride: Int) {
        vertices(binding, buffer.handle, offset, stride)
    }

    fun elements(buffer: Int) {
        glVertexArrayElementBuffer(handle, buffer)
    }

    fun elements(buffer: Buffer) {
        elements(buffer.handle)
    }

    fun bind(block: () -> Unit) {
        glBindVertexArray(handle)
        block()
        glBindVertexArray(0)
    }

    override fun close() {
        glDeleteVertexArrays(handles)
    }
}

fun vertexArray(block: VertexArray.() -> Unit): VertexArray {
    return VertexArray().apply(block)
}
