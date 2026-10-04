package org.houseofcards.engine

import org.joml.Vector2i
import org.joml.Vector2ic
import org.lwjgl.PointerBuffer
import org.lwjgl.util.freetype.FT_Face
import org.lwjgl.util.freetype.FreeType.*
import java.nio.ByteBuffer
import kotlin.math.ceil
import kotlin.math.sqrt

class FreeTypeContext : AutoCloseable {

    companion object {
        private const val MIN_CHAR = 0x020
        private const val MAX_CHAR = 0x50C
        private const val CHAR_RANGE = MAX_CHAR - MIN_CHAR + 1
        private val NUM_TILES_RT = ceil(sqrt(CHAR_RANGE.toFloat())).toInt()
        private val TILE_DELTA = 1.0f / NUM_TILES_RT
    }

    private data class Rect(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
    )

    private data class Character(
        val texture: Rect,
        val size: Vector2ic,
        val bearing: Vector2ic,
        val advance: Vector2ic,
    )

    private val libraryReference = PointerBuffer.allocateDirect(1)
    private val library
        get() = libraryReference.get()

    private val chars = mutableMapOf<Int, Character>()

    private var atlasWidth = 0
    private var atlasHeight = 0

    private var atlas = Texture(Texture.Target.Texture2D)

    init {
        FT_Init_FreeType(libraryReference)
    }

    fun load(data: ByteBuffer, index: Long, width: Int, height: Int) {
        val faceReference = PointerBuffer.allocateDirect(1)
        FT_New_Memory_Face(library, data, index, faceReference)

        val face = FT_Face.createSafe(faceReference.get())
        requireNotNull(face)

        FT_Set_Pixel_Sizes(face, width, height)

        var maxWidth = 0
        var maxHeight = 0

        for (c in MIN_CHAR..MAX_CHAR) {
            FT_Load_Char(face, c.toLong(), FT_LOAD_DEFAULT)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val cWidth = glyph.bitmap().width()
            val cHeight = glyph.bitmap().rows()

            maxWidth = maxOf(maxWidth, cWidth)
            maxHeight = maxOf(maxHeight, cHeight)
        }

        atlasWidth = NUM_TILES_RT * maxWidth
        atlasHeight = NUM_TILES_RT * maxHeight

        atlas = Texture(Texture.Target.Texture2D)

        for (c in MIN_CHAR..MAX_CHAR) {
            FT_Load_Char(face, c.toLong(), FT_LOAD_DEFAULT or FT_LOAD_RENDER)

            val glyph = face.glyph()
            requireNotNull(glyph)

            val cWidth = glyph.bitmap().width()
            val cHeight = glyph.bitmap().rows()

            if (
                cWidth == 0 || cHeight == 0
                || glyph.bitmap().buffer(0) == null
            )
                continue

            val off = c - MIN_CHAR
            val i = off % NUM_TILES_RT
            val j = off / NUM_TILES_RT

            val tx = i * TILE_DELTA
            val ty = j * TILE_DELTA

            val dx = TILE_DELTA * (cWidth.toFloat() / maxWidth.toFloat())
            val dy = TILE_DELTA * (cHeight.toFloat() / maxHeight.toFloat())

            chars[c] = Character(
                Rect(tx, ty, tx + dx, ty + dy),
                Vector2i(cWidth, cHeight),
                Vector2i(glyph.bitmap_left(), glyph.bitmap_top()),
                Vector2i(glyph.advance().x().toInt(), glyph.advance().y().toInt()),
            )

            val x = i * maxWidth
            val y = j * maxHeight

            val count = glyph.bitmap().pitch() * glyph.bitmap().rows()
            val buffer = glyph.bitmap().buffer(count)
            requireNotNull(buffer)

            atlas.subImage(
                0,
                x,
                y,
                cWidth,
                cHeight,
                Texture.Format.Red,
                Texture.Type.UnsignedByte,
                buffer,
            )
        }

        FT_Done_Face(face)
    }

    fun draw(text: String) {}

    override fun close() {
        FT_Done_FreeType(library)
        libraryReference.free()
    }
}
