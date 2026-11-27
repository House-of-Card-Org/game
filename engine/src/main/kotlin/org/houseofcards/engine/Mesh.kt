package org.houseofcards.engine

import org.houseofcards.engine.data.Object
import org.houseofcards.engine.gl.*
import org.joml.Vector2f
import org.joml.Vector3f
import org.lwjgl.BufferUtils

class Mesh(layout: GlVertexLayout) : AutoCloseable {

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

fun mesh(layout: GlVertexLayout, block: Mesh.() -> Unit): Mesh {
    return Mesh(layout).apply(block)
}

fun mesh(stride: Int, vararg attributes: GlVertexLayout.Attribute, block: Mesh.() -> Unit): Mesh {
    return Mesh(layout(stride, *attributes)).apply(block)
}

private val layout = layout(Object.Vertex.SIZE_BYTES) {
    attribute(
        size = 3,
        type = GlVertexArray.Type.FLOAT,
        offset = Object.Vertex.OFFSET_POSITION,
    )
    attribute(
        size = 2,
        type = GlVertexArray.Type.FLOAT,
        offset = Object.Vertex.OFFSET_TEXTURE,
    )
    attribute(
        size = 3,
        type = GlVertexArray.Type.FLOAT,
        offset = Object.Vertex.OFFSET_NORMAL,
    )
}

fun mesh(data: Object): Mesh = mesh(layout) {
    val vertices = mutableListOf<Float>()
    val elements = mutableListOf<Int>()

    var offset = 0
    for (face in data.faces) {
        for (i in 1 until face.vertices.size - 1) {
            elements += offset
            elements += offset + i
            elements += offset + i + 1
        }

        for (vertex in face.vertices) {
            val position =
                if (vertex.position > 0) data.positions[vertex.position - 1]
                else if (vertex.position < 0) data.positions[data.positions.size + vertex.position]
                else Vector3f()

            val texture =
                if (vertex.texture > 0) data.textures[vertex.texture - 1]
                else if (vertex.texture < 0) data.textures[data.textures.size + vertex.texture]
                else Vector2f()

            val normal =
                if (vertex.normal > 0) data.normals[vertex.normal - 1]
                else if (vertex.normal < 0) data.normals[data.normals.size + vertex.normal]
                else Vector3f()

            vertices += position[0]
            vertices += position[1]
            vertices += position[2]

            vertices += texture[0]
            vertices += texture[1]

            vertices += normal[0]
            vertices += normal[1]
            vertices += normal[2]

            ++offset
        }
    }

    vertexBuffer.apply {
        val data = BufferUtils
            .createByteBuffer(vertices.size * Float.SIZE_BYTES)
            .apply {
                for (vertex in vertices) {
                    putFloat(vertex)
                }
            }
            .flip()

        data(data, GlBuffer.Usage.STATIC_DRAW)
    }

    elementBuffer.apply {
        val data = BufferUtils
            .createByteBuffer(elements.size * Int.SIZE_BYTES)
            .apply {
                for (element in elements) {
                    putInt(element)
                }
            }
            .flip()

        data(data, GlBuffer.Usage.STATIC_DRAW)
    }

    count = elements.size
}
