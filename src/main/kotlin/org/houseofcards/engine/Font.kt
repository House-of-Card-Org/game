package org.houseofcards.engine

import org.houseofcards.engine.gl.*
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector2i
import org.joml.Vector4f
import org.lwjgl.BufferUtils
import org.lwjgl.PointerBuffer
import org.lwjgl.opengl.GL11.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil.NULL
import org.lwjgl.util.freetype.FT_Face
import org.lwjgl.util.freetype.FreeType.*
import java.io.InputStream
import java.lang.ClassLoader.getSystemResourceAsStream
import java.nio.ByteBuffer
import java.nio.channels.Channels
import kotlin.math.ceil
import kotlin.math.sqrt

class Font(
    data: ByteBuffer,
    fontSize: Int,
    faceIndex: Long = 0L,
) : AutoCloseable {

    companion object {
        private const val MIN_CP = 0x0000
        private const val MAX_CP = 0xFFFF
    }

    data class Rect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) {

        val width
            get() = right - left

        val height
            get() = bottom - top
    }

    private data class CharData(
        val texture: Rect,
        val size: Vector2i,
        val bearing: Vector2i,
        val advance: Vector2i,
    )

    private data class CharVertex(
        val xy: Vector2f,
        val uv: Vector2f,
    ) {
        companion object {
            const val SIZE_BYTES = (2 + 2) * Float.SIZE_BYTES
        }
    }

    private fun ByteBuffer.put(vertex: CharVertex): ByteBuffer {
        put(vertex.xy)
        put(vertex.uv)
        return this
    }

    private val program: GlProgram
    private val texture: GlTexture

    private val atlasWidth: Int
    private val atlasHeight: Int

    private val chars = mutableMapOf<Int, CharData>()
    private val cache = mutableMapOf<String, Mesh>()

    private val charVertexLayout = layout(
        CharVertex.SIZE_BYTES,
        Layout.Attribute(
            0,
            2,
            GlVertexArray.Type.Float,
            false,
            0,
        ),
        Layout.Attribute(
            0,
            2,
            GlVertexArray.Type.Float,
            false,
            2 * Float.SIZE_BYTES,
        ),
    )

    init {
        val library = MemoryStack.stackPush().use { frame ->
            val libraryReference = frame.mallocPointer(1)
            FT_Init_FreeType(libraryReference)
            libraryReference.get()
        }

        program = program {
            attach(GlShader.Type.Vertex) {
                val string = getSystemResourceAsStream("shader/font.vertex.glsl")
                    ?.use { it.bufferedReader().readText() }
                    ?: error("failed to get shader resource")

                source(string)
                compile()
            }

            attach(GlShader.Type.Fragment) {
                val string = getSystemResourceAsStream("shader/font.fragment.glsl")
                    ?.use { it.bufferedReader().readText() }
                    ?: error("failed to get shader resource")

                source(string)
                compile()
            }

            link()
            validate()
        }

        val faceReference = PointerBuffer.allocateDirect(1)
        require(FT_New_Memory_Face(library, data, faceIndex, faceReference) == 0)

        val face = FT_Face.createSafe(faceReference[0])
        requireNotNull(face)

        require(FT_Set_Pixel_Sizes(face, 0, fontSize) == 0)

        var maxWidth = 0
        var maxHeight = 0

        var minCp = MAX_CP
        val mapping = mutableMapOf<Int, Int>()
        for (cp in MIN_CP..MAX_CP) {
            val idx = FT_Get_Char_Index(face, cp.toLong())
            if (idx == 0)
                continue

            mapping[cp] = idx

            require(FT_Load_Glyph(face, idx, FT_LOAD_DEFAULT) == 0)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val cWidth = glyph.bitmap().width()
            val cHeight = glyph.bitmap().rows()

            minCp = minOf(minCp, cp)
            maxWidth = maxOf(maxWidth, cWidth)
            maxHeight = maxOf(maxHeight, cHeight)
        }

        val tileCountRoot = ceil(sqrt(mapping.size.toFloat())).toInt()
        val tileDelta = 1.0f / tileCountRoot

        atlasWidth = tileCountRoot * maxWidth
        atlasHeight = tileCountRoot * maxHeight

        texture = texture(GlTexture.Target.Texture2D) {
            storage(
                1,
                GlTexture.InternalFormat.R32F,
                atlasWidth,
                atlasHeight,
            )

            wrapS(GlTexture.Wrap.ClampToEdge)
            wrapT(GlTexture.Wrap.ClampToEdge)
            minFilter(GlTexture.Filter.Nearest)
            magFilter(GlTexture.Filter.Linear)
        }

        glPixelStorei(GL_UNPACK_ALIGNMENT, 1)

        for ((cp, idx) in mapping) {
            require(FT_Load_Glyph(face, idx, FT_LOAD_DEFAULT or FT_LOAD_RENDER) == 0)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val cWidth = glyph.bitmap().width()
            val cHeight = glyph.bitmap().rows()

            val off = cp - minCp
            val i = off % tileCountRoot
            val j = off / tileCountRoot

            val tx = i * tileDelta
            val ty = j * tileDelta

            val dx = tileDelta * (cWidth.toFloat() / maxWidth.toFloat())
            val dy = tileDelta * (cHeight.toFloat() / maxHeight.toFloat())

            chars[cp] = CharData(
                Rect(tx, ty, tx + dx, ty + dy),
                Vector2i(cWidth, cHeight),
                Vector2i(glyph.bitmap_left(), glyph.bitmap_top()),
                Vector2i(glyph.advance().x().toInt(), glyph.advance().y().toInt()),
            )

            val count = glyph.bitmap().pitch() * glyph.bitmap().rows()
            if (count == 0)
                continue

            val buffer = glyph.bitmap().buffer(count)
                ?: continue

            val x = i * maxWidth
            val y = j * maxHeight

            texture.subImage(
                0,
                x,
                y,
                cWidth,
                cHeight,
                GlTexture.Format.R,
                GlTexture.Type.UnsignedByte,
                buffer,
            )
        }

        FT_Done_Face(face)
        FT_Done_FreeType(library)
    }

    fun measure(
        text: String,
        x: Float,
        y: Float,
        scale: Float,
    ): Rect {
        val widths = mutableListOf<Float>()
        val heights = mutableListOf<Float>()

        for (cp in text.codePoints()) {
            val data = chars[cp]
                ?: error("missing char data for '${String(intArrayOf(cp), 0, 1)}'")

            widths += data.size.x.toFloat()
            heights += data.size.y.toFloat()
        }

        val width = widths.reduce { acc, ent -> acc + ent }
        val height = heights.max()

        return Rect(
            x, y,
            x + width * scale, y + height * scale,
        )
    }

    fun draw(
        windowWidth: Int,
        windowHeight: Int,
        text: String,
        x: Float,
        y: Float,
        scale: Float,
        color: Vector4f? = null,
    ) {
        if (text !in cache) {
            val vertices = Array(text.length * 4) { CharVertex(Vector2f(), Vector2f()) }
            val elements = IntArray(text.length * 6)

            var offset = 0.0f
            for ((i, cp) in text.codePoints().iterator().withIndex()) {
                val data = chars[cp]
                    ?: error("missing char data for '${String(intArrayOf(cp), 0, 1)}'")

                val w = data.size.x.toFloat()
                val h = data.size.y.toFloat()

                val x = offset + data.bearing.x
                val y = data.bearing.y - h

                val base = i * 4
                val elementBase = i * 6

                vertices[base + 0] = CharVertex(
                    Vector2f(x, y),
                    Vector2f(data.texture.left, data.texture.bottom),
                )
                vertices[base + 1] = CharVertex(
                    Vector2f(x, y + h),
                    Vector2f(data.texture.left, data.texture.top),
                )
                vertices[base + 2] = CharVertex(
                    Vector2f(x + w, y + h),
                    Vector2f(data.texture.right, data.texture.top),
                )
                vertices[base + 3] = CharVertex(
                    Vector2f(x + w, y),
                    Vector2f(data.texture.right, data.texture.bottom),
                )

                elements[elementBase + 0] = base + 0
                elements[elementBase + 1] = base + 1
                elements[elementBase + 2] = base + 2
                elements[elementBase + 3] = base + 2
                elements[elementBase + 4] = base + 3
                elements[elementBase + 5] = base + 0

                offset += (data.advance.x / 64.0f)
            }

            val mesh = mesh(charVertexLayout) {
                vertexBuffer.apply {
                    val data = BufferUtils
                        .createByteBuffer(vertices.size * CharVertex.SIZE_BYTES)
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

            cache[text] = mesh
        }

        val mesh = cache[text]
        requireNotNull(mesh)

        program.bind {
            val model = Matrix4f()
            model.translate(x, y, 0.0f)
            model.scale(scale, scale, 1.0f)

            val projection = Matrix4f()
            projection.ortho2D(0.0f, windowWidth.toFloat(), 0.0f, windowHeight.toFloat())

            program.uniformU("s_texture", 0)
            if (color != null)
                program.uniform("u_color", color)
            program.uniform("u_model", false, model)
            program.uniform("u_projection", false, projection)

            texture.bind(0) {
                mesh.bind {
                    glDrawElements(GL_TRIANGLES, mesh.count, GL_UNSIGNED_INT, NULL)
                }
            }
        }
    }

    override fun close() {
        program.close()
        texture.close()
        chars.clear()

        for ((_, value) in cache)
            value.close()
        cache.clear()
    }
}

fun font(stream: InputStream, fontSize: Int, faceIndex: Long = 0): Font {
    val channel = Channels.newChannel(stream)
    requireNotNull(channel)

    val chunk = BufferUtils.createByteBuffer(8192)
    val bytes = mutableListOf<Byte>()

    while (true) {
        val read = channel.read(chunk)
        if (read < 0) break
        if (read == 0) continue
        chunk.flip()

        while (chunk.hasRemaining())
            bytes.add(chunk.get())
        chunk.clear()
    }

    val data = BufferUtils
        .createByteBuffer(bytes.size)
        .put(bytes.toByteArray())
        .flip()

    return Font(data, fontSize, faceIndex)
}
