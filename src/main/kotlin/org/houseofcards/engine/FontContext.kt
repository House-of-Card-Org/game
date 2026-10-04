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
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.sqrt

class FontContext : AutoCloseable {

    companion object {
        private const val MIN_CP = 0x00
        private const val MAX_CP = 0xFF
        private const val CP_RANGE = MAX_CP - MIN_CP + 1
        private val TILE_COUNT_ROOT = ceil(sqrt(CP_RANGE.toFloat())).toInt()
        private val TILE_DELTA = 1.0f / TILE_COUNT_ROOT
    }

    private data class Rect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    )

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

    private val library: Long

    private val atlasProgram: GlProgram
    private val atlasMesh: Mesh
    private var atlasTexture = texture(GlTexture.Target.Texture2D)

    private var atlasWidth = 0
    private var atlasHeight = 0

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
        MemoryStack.stackPush().use { frame ->
            val libraryReference = frame.mallocPointer(1)
            FT_Init_FreeType(libraryReference)
            library = libraryReference.get()
        }

        atlasProgram = program {
            attach(GlShader.Type.Vertex) {
                val string = """
                    #version 460 core
                    
                    uniform mat4 u_model = mat4(1.0);
                    uniform mat4 u_view = mat4(1.0);
                    uniform mat4 u_projection = mat4(1.0);
                    
                    layout (location = 0) in vec2 i_position;
                    layout (location = 1) in vec2 i_texture;
                    
                    layout (location = 0) out vec2 o_texture;
                    
                    void main() {
                        gl_Position = u_projection * u_view * u_model * vec4(i_position, 0.0, 1.0);
                        
                        o_texture = i_texture;
                    }
                """.trimIndent()

                source(string)
                compile()
            }

            attach(GlShader.Type.Fragment) {
                val string = """
                    #version 460 core
                    
                    uniform sampler2D s_texture;
                    uniform vec4 u_color = vec4(1.0);
                    
                    layout (location = 0) in vec2 i_texture;
                    
                    layout (location = 0) out vec4 o_color;
                    
                    void main() {
                        vec4 sample_color = vec4(1.0, 1.0, 1.0, texture(s_texture, i_texture).r);
                        
                        o_color = u_color * sample_color;
                    }
                """.trimIndent()

                source(string)
                compile()
            }

            link()
            validate()
        }

        atlasMesh = mesh(charVertexLayout) {
            vertexBuffer.apply {
                val data = BufferUtils
                    .createByteBuffer(4 * CharVertex.SIZE_BYTES)
                    .putFloat(0.0f).putFloat(0.0f).putFloat(0.0f).putFloat(1.0f)
                    .putFloat(0.0f).putFloat(1.0f).putFloat(0.0f).putFloat(0.0f)
                    .putFloat(1.0f).putFloat(1.0f).putFloat(1.0f).putFloat(0.0f)
                    .putFloat(1.0f).putFloat(0.0f).putFloat(1.0f).putFloat(1.0f)
                    .flip()

                data(data, GlBuffer.Usage.StaticDraw)
            }

            elementBuffer.apply {
                val data = BufferUtils
                    .createByteBuffer(6 * Int.SIZE_BYTES)
                    .putInt(0).putInt(1).putInt(2)
                    .putInt(2).putInt(3).putInt(0)
                    .flip()

                data(data, GlBuffer.Usage.StaticDraw)
            }

            count = 6
        }
    }

    fun load(data: ByteBuffer, size: Int = 0, index: Long = 0L) {
        val faceReference = PointerBuffer.allocateDirect(1)
        require(FT_New_Memory_Face(library, data, index, faceReference) == 0)

        val face = FT_Face.createSafe(faceReference[0])
        requireNotNull(face)

        require(FT_Set_Pixel_Sizes(face, 0, size) == 0)

        var maxWidth = 0
        var maxHeight = 0

        for (c in MIN_CP..MAX_CP) {
            require(FT_Load_Char(face, c.toLong(), FT_LOAD_DEFAULT) == 0)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val cWidth = glyph.bitmap().width()
            val cHeight = glyph.bitmap().rows()

            maxWidth = maxOf(maxWidth, cWidth)
            maxHeight = maxOf(maxHeight, cHeight)
        }

        atlasWidth = TILE_COUNT_ROOT * maxWidth
        atlasHeight = TILE_COUNT_ROOT * maxHeight

        atlasTexture.close()
        atlasTexture = texture(GlTexture.Target.Texture2D) {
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

        chars.clear()
        cache.clear()

        glPixelStorei(GL_UNPACK_ALIGNMENT, 1)

        for (c in MIN_CP..MAX_CP) {
            require(FT_Load_Char(face, c.toLong(), FT_LOAD_DEFAULT or FT_LOAD_RENDER) == 0)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val cWidth = glyph.bitmap().width()
            val cHeight = glyph.bitmap().rows()

            val off = c - MIN_CP
            val i = off % TILE_COUNT_ROOT
            val j = off / TILE_COUNT_ROOT

            val tx = i * TILE_DELTA
            val ty = j * TILE_DELTA

            val dx = TILE_DELTA * (cWidth.toFloat() / maxWidth.toFloat())
            val dy = TILE_DELTA * (cHeight.toFloat() / maxHeight.toFloat())

            chars[c] = CharData(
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

            atlasTexture.subImage(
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

            var xoff = 0.0f
            for ((i, c) in text.codePoints().iterator().withIndex()) {
                val data = chars[c]
                    ?: error("missing char data for '${String(intArrayOf(c), 0, 1)}'")

                val w = data.size.x.toFloat()
                val h = data.size.y.toFloat()

                val x = xoff + data.bearing.x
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

                xoff += (data.advance.x / 64.0f)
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

        atlasProgram.bind {
            val model = Matrix4f()
            model.translate(x, y, 0.0f)
            model.scale(scale, scale, 1.0f)

            val projection = Matrix4f()
            projection.ortho2D(0.0f, windowWidth.toFloat(), 0.0f, windowHeight.toFloat())

            atlasProgram.uniformU("s_texture", 0)
            if (color != null)
                atlasProgram.uniform("u_color", color)
            atlasProgram.uniform("u_model", false, model)
            atlasProgram.uniform("u_projection", false, projection)

            atlasTexture.bind(0) {
                mesh.bind {
                    glDrawElements(GL_TRIANGLES, mesh.count, GL_UNSIGNED_INT, NULL)
                }
            }
        }
    }

    fun draw(
        windowWidth: Int,
        windowHeight: Int,
        x: Float,
        y: Float,
        scale: Float,
        color: Vector4f? = null,
    ) {
        atlasProgram.bind {
            val model = Matrix4f()
            model.translate(x, y, 0.0f)
            model.scale(atlasWidth * scale, atlasHeight * scale, 1.0f)

            val projection = Matrix4f()
            projection.ortho2D(0.0f, windowWidth.toFloat(), 0.0f, windowHeight.toFloat())

            atlasProgram.uniformU("s_texture", 0)
            if (color != null)
                atlasProgram.uniform("u_color", color)
            atlasProgram.uniform("u_model", false, model)
            atlasProgram.uniform("u_projection", false, projection)

            atlasTexture.bind(0) {
                atlasMesh.bind {
                    glDrawElements(GL_TRIANGLES, atlasMesh.count, GL_UNSIGNED_INT, NULL)
                }
            }
        }
    }

    override fun close() {
        FT_Done_FreeType(library)

        atlasProgram.close()
        atlasMesh.close()
        atlasTexture.close()
    }
}
