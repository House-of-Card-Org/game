package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL30.glDeleteFramebuffers
import org.lwjgl.opengl.GL45.glCreateFramebuffers

class GlFramebuffer : AutoCloseable {

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    init {
        glCreateFramebuffers(handles)
    }

    override fun close() {
        glDeleteFramebuffers(handles)
    }
}

fun framebuffer(block: GlFramebuffer.() -> Unit = {}): GlFramebuffer {
    return GlFramebuffer().apply(block)
}
