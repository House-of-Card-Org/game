package org.houseofcards.engine

import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL12.GL_BGR
import org.lwjgl.opengl.GL12.GL_BGRA
import org.lwjgl.opengl.GL13.GL_TEXTURE_3D
import org.lwjgl.opengl.GL13.GL_TEXTURE_CUBE_MAP
import org.lwjgl.opengl.GL30.*
import org.lwjgl.opengl.GL31.GL_TEXTURE_BUFFER
import org.lwjgl.opengl.GL31.GL_TEXTURE_RECTANGLE
import org.lwjgl.opengl.GL32.GL_TEXTURE_2D_MULTISAMPLE
import org.lwjgl.opengl.GL32.GL_TEXTURE_2D_MULTISAMPLE_ARRAY
import org.lwjgl.opengl.GL40.GL_TEXTURE_CUBE_MAP_ARRAY
import org.lwjgl.opengl.GL45.*
import java.nio.ByteBuffer

class Texture(target: Target) : AutoCloseable {

    enum class Target(val value: Int) {
        Texture1D(GL_TEXTURE_1D),
        Texture2D(GL_TEXTURE_2D),
        Texture3D(GL_TEXTURE_3D),
        Texture1DArray(GL_TEXTURE_1D_ARRAY),
        Texture2DArray(GL_TEXTURE_2D_ARRAY),
        TextureRectangle(GL_TEXTURE_RECTANGLE),
        TextureCubeMap(GL_TEXTURE_CUBE_MAP),
        TextureCubeMapArray(GL_TEXTURE_CUBE_MAP_ARRAY),
        TextureBuffer(GL_TEXTURE_BUFFER),
        Texture2DMultisample(GL_TEXTURE_2D_MULTISAMPLE),
        Texture2DMultisampleArray(GL_TEXTURE_2D_MULTISAMPLE_ARRAY),
    }

    enum class Format(val value: Int) {
        Red(GL_RED),
        RedGreen(GL_RG),
        RedGreenBlue(GL_RGB),
        BlueGreenRed(GL_BGR),
        RedGreenBlueAlpha(GL_RGBA),
        BlueGreenRedAlpha(GL_BGRA),
        RedInteger(GL_RED_INTEGER),
        RedGreenInteger(GL_RG_INTEGER),
        RedGreenBlueInteger(GL_RGB_INTEGER),
        BlueGreenRedInteger(GL_BGR_INTEGER),
        RedGreenBlueAlphaInteger(GL_RGBA_INTEGER),
        BlueGreenRedAlphaInteger(GL_BGRA_INTEGER),
        StencilIndex(GL_STENCIL_INDEX),
        DepthComponent(GL_DEPTH_COMPONENT),
        DepthStencil(GL_DEPTH_STENCIL),
    }

    enum class Type(val value: Int) {
        UnsignedByte(GL_UNSIGNED_BYTE),
        Byte(GL_BYTE),
        UnsignedShort(GL_UNSIGNED_SHORT),
        Short(GL_SHORT),
        UnsignedInt(GL_UNSIGNED_INT),
        Int(GL_INT),
        Float(GL_FLOAT),
        UnsignedByte332(GL_UNSIGNED_BYTE_3_3_2),
        UnsignedByte233Rev(GL_UNSIGNED_BYTE_2_3_3_REV),
        UnsignedShort565(GL_UNSIGNED_SHORT_5_6_5),
        UnsignedShort565Rev(GL_UNSIGNED_SHORT_5_6_5_REV),
        UnsignedShort4444(GL_UNSIGNED_SHORT_4_4_4_4),
        UnsignedShort4444Rev(GL_UNSIGNED_SHORT_4_4_4_4_REV),
        UnsignedShort5551(GL_UNSIGNED_SHORT_5_5_5_1),
        UnsignedShort1555Rev(GL_UNSIGNED_SHORT_1_5_5_5_REV),
        UnsignedInt8888(GL_UNSIGNED_INT_8_8_8_8),
        UnsignedInt8888Rev(GL_UNSIGNED_INT_8_8_8_8_REV),
        UnsignedInt1010102(GL_UNSIGNED_INT_10_10_10_2),
        UnsignedInt2101010Rev(GL_UNSIGNED_INT_2_10_10_10_REV),
    }

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    init {
        glCreateTextures(target.value, handles)
    }

    fun storage(levels: Int, internalFormat: Format, width: Int) {
        glTextureStorage1D(handle, levels, internalFormat.value, width)
    }

    fun storage(levels: Int, internalFormat: Format, width: Int, height: Int) {
        glTextureStorage2D(handle, levels, internalFormat.value, width, height)
    }

    fun storage(levels: Int, internalFormat: Format, width: Int, height: Int, depth: Int) {
        glTextureStorage3D(handle, levels, internalFormat.value, width, height, depth)
    }

    fun subImage(
        level: Int,
        xOffset: Int,
        width: Int,
        format: Format,
        type: Type,
        pixels: ByteBuffer,
    ) {
        glTextureSubImage1D(
            handle,
            level,
            xOffset,
            width,
            format.value,
            type.value,
            pixels,
        )
    }

    fun subImage(
        level: Int,
        xOffset: Int,
        yOffset: Int,
        width: Int,
        height: Int,
        format: Format,
        type: Type,
        pixels: ByteBuffer
    ) {
        glTextureSubImage2D(
            handle,
            level,
            xOffset,
            yOffset,
            width,
            height,
            format.value,
            type.value,
            pixels,
        )
    }

    fun subImage(
        level: Int,
        xOffset: Int,
        yOffset: Int,
        zOffset: Int,
        width: Int,
        height: Int,
        depth: Int,
        format: Format,
        type: Type,
        pixels: ByteBuffer
    ) {
        glTextureSubImage3D(
            handle,
            level,
            xOffset,
            yOffset,
            zOffset,
            width,
            height,
            depth,
            format.value,
            type.value,
            pixels,
        )
    }

    override fun close() {
        glDeleteTextures(handles)
    }
}
