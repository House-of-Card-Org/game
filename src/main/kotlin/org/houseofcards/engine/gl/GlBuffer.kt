package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL15.*
import org.lwjgl.opengl.GL45.*
import java.nio.ByteBuffer

class GlBuffer : AutoCloseable {

    enum class Usage(val value: Int) {
        StreamDraw(GL_STREAM_DRAW),
        StreamRead(GL_STREAM_READ),
        StreamCopy(GL_STREAM_COPY),
        StaticDraw(GL_STATIC_DRAW),
        StaticRead(GL_STATIC_READ),
        StaticCopy(GL_STATIC_COPY),
        DynamicDraw(GL_DYNAMIC_DRAW),
        DynamicRead(GL_DYNAMIC_READ),
        DynamicCopy(GL_DYNAMIC_COPY),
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
