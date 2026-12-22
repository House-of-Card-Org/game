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

    enum class Flag(val value: Int) {
        DYNAMIC_STORAGE(GL_DYNAMIC_STORAGE_BIT),
        MAP_READ(GL_MAP_READ_BIT),
        MAP_WRITE(GL_MAP_WRITE_BIT),
        MAP_PERSISTENT(GL_MAP_PERSISTENT_BIT),
        MAP_COHERENT(GL_MAP_COHERENT_BIT),
        CLIENT_STORAGE(GL_CLIENT_STORAGE_BIT);

        @JvmInline
        value class Mask(val value: Int) {
            infix fun or(other: Flag): Mask = Mask(value or other.value)
            infix fun or(other: Mask): Mask = Mask(value or other.value)
        }

        infix fun or(other: Flag): Mask = Mask(value or other.value)
        infix fun or(other: Mask): Mask = Mask(value or other.value)
    }

    enum class Access(val value: Int) {
        READ_ONLY(GL_READ_ONLY),
        WRITE_ONLY(GL_WRITE_ONLY),
        READ_WRITE(GL_READ_WRITE),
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

    fun storage(size: Long, flags: Flag.Mask) {
        glNamedBufferStorage(handle, size, flags.value)
    }

    fun map(access: Access): ByteBuffer? {
        return glMapNamedBuffer(handle, access.value)
    }

    fun mapRange(offset: Long, length: Long, access: Access): ByteBuffer? {
        return glMapNamedBufferRange(handle, offset, length, access.value)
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
