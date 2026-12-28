package org.houseofcards.core

import org.houseofcards.core.data.Drawable
import org.houseofcards.core.gl.*
import org.joml.Vector2f
import org.lwjgl.BufferUtils
import java.awt.image.DataBufferByte
import java.nio.ByteBuffer

private data class Vertex(
    val position: Vector2f,
    val texture: Vector2f,
) {
    companion object {
        const val SIZE_BYTES = (2 + 2) * Float.SIZE_BYTES

        const val OFFSET_POSITION = 0
        const val OFFSET_TEXTURE = 2 * Float.SIZE_BYTES
    }
}

private fun ByteBuffer.put(vertex: Vertex): ByteBuffer {
    put(vertex.position)
    put(vertex.texture)
    return this
}

private val layout = layout(Vertex.SIZE_BYTES) {
    attribute(
        size = 2,
        type = GlVertexArray.Type.FLOAT,
        offset = Vertex.OFFSET_POSITION,
    )
    attribute(
        size = 2,
        type = GlVertexArray.Type.FLOAT,
        offset = Vertex.OFFSET_TEXTURE,
    )
}

data class Sprite(
    val atlas: GlTexture,
    val frames: List<Mesh>,
    val frameWidth: Int,
    val frameHeight: Int,
) : AutoCloseable {

    override fun close() {
        atlas.close()
        for (frame in frames)
            frame.close()
    }
}

fun spriteAlpha(drawable: Drawable): Sprite =
    sprite(drawable, onlyAlpha = true)

fun sprite(drawable: Drawable, onlyAlpha: Boolean = false): Sprite {
    val image = drawable.image
    val cols = drawable.cols
    val rows = drawable.rows

    val frameWidth = image.width / cols.coerceAtLeast(1)
    val frameHeight = image.height / rows.coerceAtLeast(1)

    val frameU = frameWidth.toFloat() / image.width.toFloat()
    val frameV = frameHeight.toFloat() / image.height.toFloat()

    val atlas = texture(GlTexture.Target.TEXTURE_2D) {
        storage(
            1,
            GlTexture.InternalFormat.RGBA32F,
            image.width,
            image.height,
        )

        wrapS(GlTexture.Wrap.CLAMP_TO_EDGE)
        wrapT(GlTexture.Wrap.CLAMP_TO_EDGE)
        minFilter(GlTexture.Filter.NEAREST)
        magFilter(GlTexture.Filter.NEAREST)

        val data = image.raster.dataBuffer as DataBufferByte
        val buffer = BufferUtils
            .createByteBuffer(data.data.size)
            .apply {
                for (i in data.data.indices step 4) {
                    when {
                        onlyAlpha -> {
                            put(data.data[i + 0])
                            put(data.data[i + 0])
                            put(data.data[i + 0])
                            put(data.data[i + 0])
                        }

                        else -> {
                            put(data.data[i + 3])
                            put(data.data[i + 2])
                            put(data.data[i + 1])
                            put(data.data[i + 0])
                        }
                    }
                }
            }
            .flip()

        subImage(
            0,
            0,
            0,
            image.width,
            image.height,
            GlTexture.Format.RGBA,
            GlTexture.Type.UNSIGNED_BYTE,
            buffer,
        )
    }

    val frames = buildList {
        for (col in 0 until cols) {
            for (row in 0 until rows) {
                val left = col * frameU
                val top = row * frameV
                val right = left + frameU
                val bottom = top + frameV

                val vertices = arrayOf(
                    Vertex(
                        Vector2f(0.0f, 0.0f),
                        Vector2f(left, top),
                    ),
                    Vertex(
                        Vector2f(0.0f, 1.0f),
                        Vector2f(left, bottom),
                    ),
                    Vertex(
                        Vector2f(1.0f, 1.0f),
                        Vector2f(right, bottom),
                    ),
                    Vertex(
                        Vector2f(1.0f, 0.0f),
                        Vector2f(right, top),
                    ),
                )

                val elements = intArrayOf(
                    0, 1, 2,
                    2, 3, 0,
                )

                val mesh = mesh(layout) {
                    vertexBuffer.apply {
                        val data = BufferUtils
                            .createByteBuffer(vertices.size * Vertex.SIZE_BYTES)
                            .apply {
                                for (vertex in vertices)
                                    put(vertex)
                            }
                            .flip()

                        data(data, GlBuffer.Usage.STATIC_DRAW)
                    }

                    elementBuffer.apply {
                        val data = BufferUtils
                            .createByteBuffer(elements.size * Int.SIZE_BYTES)
                            .apply {
                                for (element in elements)
                                    putInt(element)
                            }
                            .flip()

                        data(data, GlBuffer.Usage.STATIC_DRAW)
                    }

                    count = elements.size
                }

                add(mesh)
            }
        }
    }

    return Sprite(
        atlas,
        frames,
        frameWidth,
        frameHeight,
    )
}
