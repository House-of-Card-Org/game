package org.houseofcards.engine

import org.houseofcards.engine.gl.*
import org.joml.Matrix4f
import org.joml.Vector2f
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

class Font : AutoCloseable {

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
        val size: Vector2f,
        val bearing: Vector2f,
        val advance: Vector2f,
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

    private lateinit var program: GlProgram
    private lateinit var texture: GlTexture

    private var atlasWidth: Int = 0
    private var atlasHeight: Int = 0

    private var lineScale = 1.2f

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

    fun load(
        data: ByteBuffer,
        fontSize: Int,
        scale: Float = 1.0f,
        faceIndex: Long = 0L,
    ) {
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

        var maxBitmapWidth = 0
        var maxBitmapRows = 0

        val mapping = mutableMapOf<Int, Int>()
        for (cp in MIN_CP..MAX_CP) {
            val idx = FT_Get_Char_Index(face, cp.toLong())
            if (idx == 0)
                continue

            mapping[cp] = idx

            require(FT_Load_Glyph(face, idx, FT_LOAD_DEFAULT) == 0)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val bitmapWidth = glyph.bitmap().width()
            val bitmapRows = glyph.bitmap().rows()

            maxBitmapWidth = maxOf(maxBitmapWidth, bitmapWidth)
            maxBitmapRows = maxOf(maxBitmapRows, bitmapRows)
        }

        val tileCountRoot = ceil(sqrt(mapping.size.toFloat())).toInt()
        val tileDelta = 1.0f / tileCountRoot

        atlasWidth = tileCountRoot * maxBitmapWidth
        atlasHeight = tileCountRoot * maxBitmapRows

        val inv = 1.0f / 64.0f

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

        val invMaxBitmapWidth = 1.0f / maxBitmapWidth
        val invMaxBitmapRows = 1.0f / maxBitmapRows

        for ((slot, entry) in mapping.entries.withIndex()) {
            val (cp, idx) = entry

            require(FT_Load_Glyph(face, idx, FT_LOAD_DEFAULT or FT_LOAD_RENDER or FT_LOAD_FORCE_AUTOHINT) == 0)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val bitmap = glyph.bitmap()

            val bitmapWidth = bitmap.width()
            val bitmapRows = bitmap.rows()

            val i = slot % tileCountRoot
            val j = slot / tileCountRoot

            val tx = i * tileDelta
            val ty = j * tileDelta

            val r = tileDelta * bitmapWidth * invMaxBitmapWidth
            val b = tileDelta * bitmapRows * invMaxBitmapRows

            chars[cp] = CharData(
                Rect(tx, ty, tx + r, ty + b),
                Vector2f(
                    bitmapWidth.toFloat() * scale,
                    bitmapRows.toFloat() * scale,
                ),
                Vector2f(
                    glyph.bitmap_left().toFloat() * scale,
                    glyph.bitmap_top().toFloat() * scale,
                ),
                Vector2f(
                    glyph.advance().x() * inv * scale,
                    glyph.advance().y() * inv * scale,
                ),
            )

            val byteCount = bitmap.pitch() * bitmap.rows()
            if (byteCount == 0) continue

            val buffer = bitmap.buffer(byteCount)
                ?: continue

            val x = i * maxBitmapWidth
            val y = j * maxBitmapRows

            texture.subImage(
                0,
                x,
                y,
                bitmapWidth,
                bitmapRows,
                GlTexture.Format.R,
                GlTexture.Type.UnsignedByte,
                buffer,
            )
        }

        FT_Done_Face(face)
        FT_Done_FreeType(library)
    }

    fun load(
        stream: InputStream,
        fontSize: Int,
        scale: Float = 1.0f,
        faceIndex: Long = 0,
    ) {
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

        return load(data, fontSize, scale, faceIndex)
    }

    fun measure(
        text: String,
        scale: Float,
        wrap: Float = Float.POSITIVE_INFINITY,
    ): Vector2f {
        val lines = measureLines(text, wrap / scale)

        val size = Vector2f()
        for ((_, line) in lines) {
            size.x = maxOf(size.x, line.x)
            size.y += line.y * lineScale
        }

        return size.mul(scale)
    }

    fun measureLine(
        text: String,
    ): Vector2f {
        if (text.isEmpty()) return Vector2f()

        var lineWidth = 0.0f
        var lineHeight = 0.0f

        for (cp in text.codePoints()) {
            val str = String(intArrayOf(cp), 0, 1)

            val data = chars[cp]
                ?: error("missing char data for '$str'")

            lineWidth += data.advance.x
            lineHeight = maxOf(lineHeight, data.size.y, data.bearing.y)
        }

        return Vector2f(lineWidth, lineHeight)
    }

    fun measureLines(
        text: String,
        wrap: Float = Float.POSITIVE_INFINITY,
    ): MutableList<Pair<String, Vector2f>> {
        val lines = mutableListOf<Pair<String, Vector2f>>()

        var lineText = ""
        var lineWidth = 0.0f
        var lineHeight = 0.0f

        for (cp in text.codePoints()) {
            if (cp == '\n'.code) {
                lines += lineText to Vector2f(
                    lineWidth,
                    lineHeight,
                )

                lineText = ""
                lineWidth = 0.0f
                lineHeight = 0.0f

                continue
            }

            val str = String(intArrayOf(cp), 0, 1)

            val data = chars[cp]
                ?: error("missing char data for '$str'")

            val next = lineWidth + data.advance.x

            if (next > wrap) {
                lines += lineText to Vector2f(
                    lineWidth,
                    lineHeight,
                )

                lineText = str
                lineWidth = data.advance.x
                lineHeight = maxOf(data.size.y, data.bearing.y)
            } else {
                lineText += str
                lineWidth = next
                lineHeight = maxOf(lineHeight, data.size.y, data.bearing.y)
            }
        }

        if (lineWidth != 0.0f) {
            lines += lineText to Vector2f(
                lineWidth,
                lineHeight,
            )
        }

        return lines
    }

    fun draw(
        windowWidth: Float,
        windowHeight: Float,
        text: String,
        x: Float,
        y: Float,
        scale: Float,
        wrap: Float = Float.POSITIVE_INFINITY,
        color: Vector4f = Vector4f(1.0f),
    ) {
        val lines = measureLines(text, wrap / scale)

        var offsetY = 0.0f

        for ((text, line) in lines) {
            drawLine(
                windowWidth,
                windowHeight,
                text,
                x,
                y + offsetY,
                scale,
                color,
            )

            offsetY += line.y * lineScale * scale
        }
    }

    fun drawLine(
        windowWidth: Float,
        windowHeight: Float,
        text: String,
        x: Float,
        y: Float,
        scale: Float,
        color: Vector4f = Vector4f(1.0f),
    ) {
        var mesh = cache[text]

        if (mesh == null) {
            val line = measureLine(text)

            val vertices = Array(text.length * 4) { CharVertex(Vector2f(), Vector2f()) }
            val elements = IntArray(text.length * 6)

            var i = 0
            var offsetX = 0.0f

            for (cp in text.codePoints()) {
                val str = String(intArrayOf(cp), 0, 1)

                val data = chars[cp]
                    ?: error("missing char data for '$str'")

                val l = offsetX + data.bearing.x
                val r = l + data.size.x

                val t = line.y * lineScale - data.bearing.y
                val b = t + data.size.y

                val base = i * 4
                val elementBase = i * 6

                ++i

                vertices[base + 0] = CharVertex(
                    Vector2f(l, t),
                    Vector2f(data.texture.left, data.texture.top),
                )
                vertices[base + 1] = CharVertex(
                    Vector2f(l, b),
                    Vector2f(data.texture.left, data.texture.bottom),
                )
                vertices[base + 2] = CharVertex(
                    Vector2f(r, b),
                    Vector2f(data.texture.right, data.texture.bottom),
                )
                vertices[base + 3] = CharVertex(
                    Vector2f(r, t),
                    Vector2f(data.texture.right, data.texture.top),
                )

                elements[elementBase + 0] = base + 0
                elements[elementBase + 1] = base + 1
                elements[elementBase + 2] = base + 2
                elements[elementBase + 3] = base + 2
                elements[elementBase + 4] = base + 3
                elements[elementBase + 5] = base + 0

                offsetX += data.advance.x
            }

            mesh = mesh(charVertexLayout) {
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

        program.bind {
            val model = Matrix4f()
            model.translate(x, y, 0.0f)
            model.scale(scale, scale, 1.0f)

            val projection = Matrix4f()
            projection.ortho2D(0.0f, windowWidth, windowHeight, 0.0f)

            program.uniform("u_model", false, model)
            program.uniform("u_projection", false, projection)

            program.uniform("u_color", color)

            texture.bind(0) {
                mesh.bind {
                    glDrawElements(
                        GL_TRIANGLES,
                        mesh.count,
                        GL_UNSIGNED_INT,
                        NULL,
                    )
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
