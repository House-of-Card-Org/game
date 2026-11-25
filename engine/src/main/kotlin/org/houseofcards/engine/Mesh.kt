package org.houseofcards.engine

import org.houseofcards.engine.gl.GlVertexArray
import org.houseofcards.engine.gl.buffer
import org.houseofcards.engine.gl.vertexArray

class Mesh(layout: VertexLayout) : AutoCloseable {

    val vertexBuffer = buffer {}
    val elementBuffer = buffer {}

    val vertexArray = vertexArray {
        for ((index, attribute) in layout.attributes.withIndex()) {
            enable(index)
            binding(index, attribute.binding)
            format(index, attribute.size, attribute.type, attribute.normalized, attribute.offset)
        }

        vertices(0, vertexBuffer, 0L, layout.stride)
        elements(elementBuffer)
    }

    var count = 0

    fun bind(block: (GlVertexArray, Mesh) -> Unit) {
        vertexArray.bind { vertexArray ->
            block(vertexArray, this)
        }
    }

    override fun close() {
        vertexBuffer.close()
        elementBuffer.close()
        vertexArray.close()
    }
}

fun mesh(layout: VertexLayout, block: Mesh.() -> Unit): Mesh {
    return Mesh(layout).apply(block)
}

fun mesh(stride: Int, vararg attributes: VertexLayout.Attribute, block: Mesh.() -> Unit): Mesh {
    return Mesh(layout(stride, *attributes)).apply(block)
}
