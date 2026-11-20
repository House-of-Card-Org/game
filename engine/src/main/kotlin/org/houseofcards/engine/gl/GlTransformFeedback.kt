package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL40.glDeleteTransformFeedbacks
import org.lwjgl.opengl.GL45.glCreateTransformFeedbacks

class GlTransformFeedback : AutoCloseable {

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    init {
        glCreateTransformFeedbacks(handles)
    }

    override fun close() {
        glDeleteTransformFeedbacks(handles)
    }
}

fun transformFeedback(block: GlTransformFeedback.() -> Unit = {}): GlTransformFeedback {
    return GlTransformFeedback().apply(block)
}
