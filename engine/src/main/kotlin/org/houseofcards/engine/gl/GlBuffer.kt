package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL15.*
import org.lwjgl.opengl.GL45.*
import java.nio.ByteBuffer

class GlBuffer : AutoCloseable {

    enum class Usage(val value: Int) {
        STREAM_DRAW(GL_STREAM_DRAW),
        STREAM_READ(GL_STREAM_READ),
        STREAM_COPY(GL_STREAM_COPY),
        STATIC_DRAW(GL_STATIC_DRAW),
        STATIC_READ(GL_STATIC_READ),
        STATIC_COPY(GL_STATIC_COPY),
        DYNAMIC_DRAW(GL_DYNAMIC_DRAW),
        DYNAMIC_READ(GL_DYNAMIC_READ),
        DYNAMIC_COPY(GL_DYNAMIC_COPY),
    }

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    init {
        glCreateBuffers(handles)
    }

    fun data(data: ByteBuffer, usage: Usage) {
        glNamedBufferData(handle, data, usage.value)
    }

    fun storage(size: Long, flags: Int) {
        glNamedBufferStorage(handle, size, flags)
    }

    fun map(access: Int): ByteBuffer? {
        return glMapNamedBuffer(handle, access)
    }

    fun mapRange(offset: Long, length: Long, access: Int): ByteBuffer? {
        return glMapNamedBufferRange(handle, offset, length, access)
    }

    fun unmap() {
        glUnmapNamedBuffer(handle)
    }

    override fun close() {
        glDeleteBuffers(handles)
    }
}

fun buffer(block: GlBuffer.() -> Unit = {}): GlBuffer {
    return GlBuffer().apply(block)
}
