package org.houseofcards.core

import org.houseofcards.core.gl.*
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
import java.nio.ByteBuffer
import java.nio.channels.Channels
import kotlin.math.ceil
import kotlin.math.sqrt

class Font(
    data: ByteBuffer,
    fontSize: Int,
    scale: Float = 1.0f,
    faceIndex: Long = 0L,
) : AutoCloseable {

    companion object {
        private const val MIN_CP = 0x0000
        private const val MAX_CP = 0xFFFF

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

        private val fallback = mapOf(
            'Ä'.code to "Ae",
            'Ö'.code to "Oe",
            'Ü'.code to "Ue",
            'ä'.code to "ae",
            'ö'.code to "oe",
            'ü'.code to "ue",
            'ß'.code to "ss",
            '§'.code to "$$",
            'µ'.code to "mu",
            '@'.code to "at",
            '€'.code to "eu",
        )

        fun load(
            stream: InputStream,
            fontSize: Int,
            scale: Float = 1.0f,
            faceIndex: Long = 0L,
        ): Font {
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

            return Font(
                data,
                fontSize,
                scale,
                faceIndex,
            )
        }

        private fun ByteBuffer.put(vertex: Vertex): ByteBuffer {
            put(vertex.position)
            put(vertex.texture)
            return this
        }
    }

    private data class CharData(
        val texture: Rect,
        val size: Vector2f,
        val bearing: Vector2f,
        val advance: Vector2f,
    )

    private data class Vertex(
        val position: Vector2f,
        val texture: Vector2f,
    ) {
        companion object {
            const val SIZE_BYTES = (2 + 2) * Float.SIZE_BYTES

            const val OFFSET_POSITION = 0
            const val OFFSET_TEXTURE = 2 * Float.SIZE_BYTES
        }

        fun set(
            x: Float, y: Float,
            u: Float, v: Float,
        ) {
            position.x = x
            position.y = y
            texture.x = u
            texture.y = v
        }
    }

    private val texture: GlTexture

    private val atlasWidth: Int
    private val atlasHeight: Int

    private val lineHeight: Float

    private val chars = mutableMapOf<Int, CharData>()
    private val cache = mutableMapOf<String, Mesh>()

    private fun charData(cp: Int): List<CharData> {
        return when (val data = chars[cp]) {
            null -> {
                when (val mc = fallback[cp]) {
                    null -> error("missing char data for '${Char(cp)}'")
                    else -> buildList {
                        for (cp in mc.codePoints())
                            this += charData(cp)
                    }
                }
            }

            else -> listOf(data)
        }
    }

    init {
        val library = MemoryStack.stackPush().use { frame ->
            val libraryReference = frame.mallocPointer(1)
            FT_Init_FreeType(libraryReference)
            libraryReference.get()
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
            if (idx == 0) continue

            mapping[cp] = idx

            require(FT_Load_Glyph(face, idx, FT_LOAD_DEFAULT) == 0)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val bitmapWidth = glyph.bitmap().width()
            val bitmapRows = glyph.bitmap().rows()

            maxBitmapWidth = maxOf(maxBitmapWidth, bitmapWidth)
            maxBitmapRows = maxOf(maxBitmapRows, bitmapRows)
        }

        maxBitmapWidth *= 2
        maxBitmapRows *= 2

        val tileCountRoot = ceil(sqrt(mapping.size.toFloat())).toInt()
        val tileDelta = 1.0f / tileCountRoot

        atlasWidth = tileCountRoot * maxBitmapWidth
        atlasHeight = tileCountRoot * maxBitmapRows

        val inv = 1.0f / 64.0f

        texture = texture(GlTexture.Target.TEXTURE_2D) {
            storage(
                1,
                GlTexture.InternalFormat.R32F,
                atlasWidth,
                atlasHeight,
            )

            wrapS(GlTexture.Wrap.CLAMP_TO_EDGE)
            wrapT(GlTexture.Wrap.CLAMP_TO_EDGE)
            minFilter(GlTexture.Filter.NEAREST)
            magFilter(GlTexture.Filter.NEAREST)
        }

        glPixelStorei(GL_UNPACK_ALIGNMENT, 1)

        val invMaxBitmapWidth = 1.0f / maxBitmapWidth
        val invMaxBitmapRows = 1.0f / maxBitmapRows

        for ((slot, entry) in mapping.entries.withIndex()) {
            val (cp, idx) = entry

            require(
                FT_Load_Glyph(
                    face,
                    idx,
                    FT_LOAD_DEFAULT or FT_LOAD_RENDER or FT_LOAD_NO_HINTING or FT_LOAD_NO_AUTOHINT,
                ) == 0
            )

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
                GlTexture.Format.RED,
                GlTexture.Type.UNSIGNED_BYTE,
                buffer,
            )
        }

        val metrics = face.size()?.metrics()

        lineHeight = (metrics?.height() ?: 0) * inv * scale

        FT_Done_Face(face)
        FT_Done_FreeType(library)
    }

    fun measure(
        text: String,
        scale: Float,
        wrap: Float = Float.POSITIVE_INFINITY,
    ): Vector2f {
        val lines = measureLines(
            text,
            wrap / scale,
        )

        val size = Vector2f()

        for ((index, entry) in lines.withIndex()) {
            val (_, line) = entry

            size.x = maxOf(size.x, line.x)
            size.y += when {
                index == lines.lastIndex -> line.y
                else -> maxOf(line.y, lineHeight)
            }
        }

        return size.mul(scale)
    }

    private fun measureLine(text: String): Vector2f {
        if (text.isEmpty()) {
            return Vector2f(0.0f, lineHeight)
        }

        val bounds = measureLineBounds(text)

        return Vector2f(
            bounds.width,
            bounds.height,
        )
    }

    private fun measureLines(
        text: String,
        wrap: Float = Float.POSITIVE_INFINITY,
    ): List<Pair<String, Vector2f>> {
        if (text.isEmpty())
            return emptyList()

        val lines = mutableListOf<Pair<String, Vector2f>>()

        val paragraphs = text.split('\n')

        for (paragraph in paragraphs) {
            var line = ""

            val words = "\\S+"
                .toRegex()
                .findAll(paragraph)
                .map { it.value }

            for (word in words) {
                val candidate = when {
                    line.isEmpty() -> word
                    else -> "$line $word"
                }

                if (textAdvance(candidate) <= wrap) {
                    line = candidate
                    continue
                }

                if (line.isNotEmpty()) {
                    lines += line to measureLine(line)
                }

                if (textAdvance(word) <= wrap) {
                    line = word
                    continue
                }

                val fragments = splitWord(word, wrap)

                for (i in 0 until fragments.lastIndex) {
                    val fragment = fragments[i]
                    lines += fragment to measureLine(fragment)
                }

                line = fragments.last()
            }

            lines += line to measureLine(line)
        }

        return lines
    }

    private fun measureLineBounds(text: String): Rect {
        var offsetX = 0.0f

        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        for (cp in text.codePoints()) {
            for (data in charData(cp)) {
                val left = offsetX + data.bearing.x
                val right = left + data.size.x
                val top = -data.bearing.y
                val bottom = top + data.size.y

                if (data.size.x > 0.0f && data.size.y > 0.0f) {
                    minX = minOf(minX, left)
                    minY = minOf(minY, top)
                    maxX = maxOf(maxX, right)
                    maxY = maxOf(maxY, bottom)
                }

                offsetX += data.advance.x
            }
        }

        if (minX == Float.POSITIVE_INFINITY)
            return Rect(
                0.0f,
                0.0f,
                offsetX,
                0.0f,
            )

        return Rect(
            minOf(minX, 0.0f),
            minOf(minY, 0.0f),
            maxOf(maxX, offsetX),
            maxY,
        )
    }

    private fun textAdvance(text: String): Float {
        var advance = 0.0f

        for (cp in text.codePoints()) {
            for (data in charData(cp)) {
                advance += data.advance.x
            }
        }

        return advance
    }

    private fun splitWord(
        word: String,
        maxWidth: Float,
    ): List<String> {
        val codePoints = word.codePoints().toArray()
        val hyphen = "-"

        val hyphenWidth = textAdvance(hyphen)
        val result = mutableListOf<String>()

        var offset = 0

        while (offset < codePoints.size) {
            var end = offset
            var width = 0.0f

            while (end < codePoints.size) {
                val str = String(codePoints, end, 1)
                val nextWidth = width + textAdvance(str)

                val isLast = end == codePoints.lastIndex
                val requiredWidth = nextWidth + if (isLast) 0.0f else hyphenWidth

                if (requiredWidth > maxWidth)
                    break

                width = nextWidth
                ++end
            }

            if (end == offset)
                ++end

            val fragment = String(codePoints, offset, end - offset)
            val isLast = end == codePoints.size

            result += if (isLast) fragment else "$fragment$hyphen"

            offset = end
        }

        return result
    }

    fun draw(
        engine: Engine,
        text: String,
        position: Vector2f,
        scale: Float,
        wrap: Float = Float.POSITIVE_INFINITY,
        color: Vector4f = Vector4f(1.0f),
    ) {
        val lines = measureLines(
            text,
            wrap / scale,
        )

        var offsetY = 0.0f

        for ((index, entry) in lines.withIndex()) {
            val (text, line) = entry

            drawLine(
                engine,
                text,
                Vector2f(
                    position.x,
                    position.y + offsetY,
                ),
                scale,
                color,
            )

            offsetY += when {
                index == lines.lastIndex -> line.y
                else -> maxOf(line.y, lineHeight)
            } * scale
        }
    }

    private fun drawLine(
        engine: Engine,
        text: String,
        position: Vector2f,
        scale: Float,
        color: Vector4f = Vector4f(1.0f),
    ) {
        var mesh = cache[text]

        if (mesh == null) {
            val bounds = measureLineBounds(text)

            val vertices = mutableListOf<Vertex>()
            val elements = mutableListOf<Int>()

            var offsetX = 0.0f

            for (cp in text.codePoints()) {
                for (data in charData(cp)) {
                    val left = offsetX + data.bearing.x - bounds.left
                    val right = left + data.size.x

                    val top = -data.bearing.y - bounds.top
                    val bottom = top + data.size.y

                    val base = vertices.size
                    val elementBase = elements.size

                    repeat(4) { vertices.add(Vertex(Vector2f(), Vector2f())) }

                    vertices[base + 0].set(
                        left, top,
                        data.texture.left, data.texture.top,
                    )
                    vertices[base + 1].set(
                        left, bottom,
                        data.texture.left, data.texture.bottom,
                    )
                    vertices[base + 2].set(
                        right, bottom,
                        data.texture.right, data.texture.bottom,
                    )
                    vertices[base + 3].set(
                        right, top,
                        data.texture.right, data.texture.top,
                    )

                    repeat(6) { elements.add(0) }

                    elements[elementBase + 0] = base + 0
                    elements[elementBase + 1] = base + 1
                    elements[elementBase + 2] = base + 2
                    elements[elementBase + 3] = base + 2
                    elements[elementBase + 4] = base + 3
                    elements[elementBase + 5] = base + 0

                    offsetX += data.advance.x
                }
            }

            mesh = mesh(layout) {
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

            cache[text] = mesh
        }

        engine.program.font.bind { program ->
            program.uniform(
                "u_model",
                false,
                Matrix4f()
                    .translate(position.x, position.y, 0.0f)
                    .scale(scale, scale, 1.0f),
            )
            program.uniform(
                "u_projection",
                false,
                engine.window.viewportProjection,
            )

            program.uniform("u_color", color)

            texture.bind(0) {
                mesh.bind { _, mesh ->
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
        texture.close()
        chars.clear()

        for ((_, value) in cache)
            value.close()
        cache.clear()
    }
}
