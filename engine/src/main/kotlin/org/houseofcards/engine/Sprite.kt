package org.houseofcards.engine

import org.houseofcards.engine.gl.GlBuffer
import org.houseofcards.engine.gl.GlTexture
import org.houseofcards.engine.gl.GlVertexArray
import org.houseofcards.engine.gl.texture
import org.joml.Vector2f
import org.lwjgl.BufferUtils
import java.awt.image.DataBufferByte
import java.nio.ByteBuffer
import javax.imageio.ImageIO

@JsonSerializable
data class SpriteMetadata(
    @all:JsonProperty
    val name: String,
    @all:JsonProperty
    val cols: Int,
    @all:JsonProperty
    val rows: Int,
)

class Sprite(
    val atlas: GlTexture,
    val frames: List<Mesh>,
    val frameWidth: Int,
    val frameHeight: Int,
) : AutoCloseable {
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

    companion object {
        private val layout = layout(Vertex.SIZE_BYTES) {
            attribute(
                size = 2,
                type = GlVertexArray.Type.Float,
                offset = Vertex.OFFSET_POSITION,
            )
            attribute(
                size = 2,
                type = GlVertexArray.Type.Float,
                offset = Vertex.OFFSET_TEXTURE,
            )
        }

        fun load(
            engine: Engine,
            drawable: String,
        ): Sprite {
            val resource = engine.resource("drawable.$drawable")

            val metadata: SpriteMetadata
            when {
                resource.name.endsWith(".png") -> {
                    metadata = SpriteMetadata(
                        resource.name,
                        1,
                        1,
                    )
                }

                resource.name.endsWith(".json") -> {
                    val json = resource
                        .open()
                        .use { parseJson(it.bufferedReader().readText()) }

                    metadata = json.fromJson<SpriteMetadata>()
                }

                else -> error("invalid drawable $drawable")
            }

            val image = engine
                .open(metadata.name)
                .use { ImageIO.read(it) }

            val frameWidth = image.width / metadata.cols.coerceAtLeast(1)
            val frameHeight = image.height / metadata.rows.coerceAtLeast(1)

            val frameU = frameWidth.toFloat() / image.width.toFloat()
            val frameV = frameHeight.toFloat() / image.height.toFloat()

            val atlas = texture(GlTexture.Target.Texture2D) {
                storage(
                    1,
                    GlTexture.InternalFormat.RGBA32F,
                    image.width,
                    image.height,
                )

                wrapS(GlTexture.Wrap.ClampToEdge)
                wrapT(GlTexture.Wrap.ClampToEdge)
                minFilter(GlTexture.Filter.Nearest)
                magFilter(GlTexture.Filter.Nearest)

                val data = image.raster.dataBuffer as DataBufferByte
                val buffer = BufferUtils
                    .createByteBuffer(data.data.size)
                    .apply {
                        for (i in data.data.indices step 4) {
                            put(data.data[i + 3])
                            put(data.data[i + 2])
                            put(data.data[i + 1])
                            put(data.data[i + 0])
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
                    GlTexture.Type.UnsignedByte,
                    buffer,
                )
            }

            val frames = buildList {
                for (col in 0 until metadata.cols) {
                    for (row in 0 until metadata.rows) {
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

                                data(data, GlBuffer.Usage.StaticDraw)
                            }

                            elementBuffer.apply {
                                val data = BufferUtils
                                    .createByteBuffer(elements.size * Int.SIZE_BYTES)
                                    .apply {
                                        for (element in elements)
                                            putInt(element)
                                    }
                                    .flip()

                                data(data, GlBuffer.Usage.StaticDraw)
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

        private fun ByteBuffer.put(vertex: Vertex): ByteBuffer {
            put(vertex.position)
            put(vertex.texture)
            return this
        }
    }

    override fun close() {
        atlas.close()
        for (frame in frames)
            frame.close()
    }
}
