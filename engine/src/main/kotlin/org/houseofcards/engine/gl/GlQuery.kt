package org.houseofcards.engine.gl

import org.lwjgl.opengl.GL15.GL_SAMPLES_PASSED
import org.lwjgl.opengl.GL15.glDeleteQueries
import org.lwjgl.opengl.GL30.GL_PRIMITIVES_GENERATED
import org.lwjgl.opengl.GL30.GL_TRANSFORM_FEEDBACK_PRIMITIVES_WRITTEN
import org.lwjgl.opengl.GL33.GL_ANY_SAMPLES_PASSED
import org.lwjgl.opengl.GL33.GL_TIMESTAMP
import org.lwjgl.opengl.GL33.GL_TIME_ELAPSED
import org.lwjgl.opengl.GL43.GL_ANY_SAMPLES_PASSED_CONSERVATIVE
import org.lwjgl.opengl.GL45.glCreateQueries

class GlQuery(target: Target) : AutoCloseable {

    enum class Target(val value: Int) {
        SAMPLES_PASSED(GL_SAMPLES_PASSED),
        ANY_SAMPLES_PASSED(GL_ANY_SAMPLES_PASSED),
        ANY_SAMPLES_PASSED_CONSERVATIVE(GL_ANY_SAMPLES_PASSED_CONSERVATIVE),
        TIME_ELAPSED(GL_TIME_ELAPSED),
        TIMESTAMP(GL_TIMESTAMP),
        PRIMITIVES_GENERATED(GL_PRIMITIVES_GENERATED),
        TRANSFORM_FEEDBACK_PRIMITIVES_WRITTEN(GL_TRANSFORM_FEEDBACK_PRIMITIVES_WRITTEN),
    }

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    init {
        glCreateQueries(target.value, handles)
    }

    override fun close() {
        glDeleteQueries(handles)
    }
}

fun query(target: GlQuery.Target, block: GlQuery.() -> Unit = {}): GlQuery {
    return GlQuery(target).apply(block)
}
