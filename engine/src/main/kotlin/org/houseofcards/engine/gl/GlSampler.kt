package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL33.glDeleteSamplers
import org.lwjgl.opengl.GL45.glCreateSamplers

class GlSampler : AutoCloseable {

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    init {
        glCreateSamplers(handles)
    }

    override fun close() {
        glDeleteSamplers(handles)
    }
}

fun sampler(block: GlSampler.() -> Unit = {}): GlSampler {
    return GlSampler().apply(block)
}
