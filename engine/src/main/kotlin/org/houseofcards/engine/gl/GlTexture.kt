package org.houseofcards.engine.gl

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

class GlTexture(target: Target) : AutoCloseable {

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
        R(GL_RED),
        RG(GL_RG),
        RGB(GL_RGB),
        BGR(GL_BGR),
        RGBA(GL_RGBA),
        BGRA(GL_BGRA),
        RInteger(GL_RED_INTEGER),
        RGInteger(GL_RG_INTEGER),
        RGBInteger(GL_RGB_INTEGER),
        BGRInteger(GL_BGR_INTEGER),
        RGBAInteger(GL_RGBA_INTEGER),
        BGRAInteger(GL_BGRA_INTEGER),
        StencilIndex(GL_STENCIL_INDEX),
        DepthComponent(GL_DEPTH_COMPONENT),
        DepthStencil(GL_DEPTH_STENCIL),
    }

    enum class InternalFormat(val value: Int) {
        RGBA32F(GL_RGBA32F),
        RGBA16F(GL_RGBA16F),
        RG32F(GL_RG32F),
        RG16F(GL_RG16F),
        R11FG11FB10F(GL_R11F_G11F_B10F),
        R32F(GL_R32F),
        R16F(GL_R16F),
        RGBA32UI(GL_RGBA32UI),
        RGBA16UI(GL_RGBA16UI),
        RGB10A2UI(GL_RGB10_A2UI),
        RGBA8UI(GL_RGBA8UI),
        RG32UI(GL_RG32UI),
        RG16UI(GL_RG16UI),
        RG8UI(GL_RG8UI),
        R32UI(GL_R32UI),
        R16UI(GL_R16UI),
        R8UI(GL_R8UI),
        RGBA32I(GL_RGBA32I),
        RGBA16I(GL_RGBA16I),
        RGBA8I(GL_RGBA8I),
        RG32I(GL_RG32I),
        RG16I(GL_RG16I),
        RG8I(GL_RG8I),
        R32I(GL_R32I),
        R16I(GL_R16I),
        R8I(GL_R8I),
        RGBA16(GL_RGBA16),
        RGB10A2(GL_RGB10_A2),
        RGBA8(GL_RGBA8),
        RG16(GL_RG16),
        RG8(GL_RG8),
        R16(GL_R16),
        R8(GL_R8),
        RGBA16SNorm(GL_RGBA16_SNORM),
        RGBA8SNorm(GL_RGBA8_SNORM),
        RG16SNorm(GL_RG16_SNORM),
        RG8SNorm(GL_RG8_SNORM),
        R16SNorm(GL_R16_SNORM),
        R8SNorm(GL_R8_SNORM),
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

    enum class Wrap(val value: Int) {
        ClampToEdge(GL_CLAMP_TO_EDGE),
    }

    enum class Filter(val value: Int) {
        Nearest(GL_NEAREST),
        Linear(GL_LINEAR),
    }

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

    val width: Int
        get() = glGetTextureParameteri(handle, GL_TEXTURE_WIDTH)
    val height: Int
        get() = glGetTextureParameteri(handle, GL_TEXTURE_HEIGHT)

    init {
        glCreateTextures(target.value, handles)
    }

    fun storage(
        levels: Int,
        internalFormat: InternalFormat,
        width: Int,
    ) {
        glTextureStorage1D(
            handle,
            levels,
            internalFormat.value,
            width,
        )
    }

    fun storage(
        levels: Int,
        internalFormat: InternalFormat,
        width: Int,
        height: Int,
    ) {
        glTextureStorage2D(
            handle,
            levels,
            internalFormat.value,
            width,
            height,
        )
    }

    fun storage(
        levels: Int,
        internalFormat: InternalFormat,
        width: Int,
        height: Int,
        depth: Int,
    ) {
        glTextureStorage3D(
            handle,
            levels,
            internalFormat.value,
            width,
            height,
            depth,
        )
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

    fun wrapS(value: Wrap) {
        glTextureParameteri(handle, GL_TEXTURE_WRAP_S, value.value)
    }

    fun wrapT(value: Wrap) {
        glTextureParameteri(handle, GL_TEXTURE_WRAP_T, value.value)
    }

    fun minFilter(value: Filter) {
        glTextureParameteri(handle, GL_TEXTURE_MIN_FILTER, value.value)
    }

    fun magFilter(value: Filter) {
        glTextureParameteri(handle, GL_TEXTURE_MAG_FILTER, value.value)
    }

    fun bind(
        unit: Int,
        block: (GlTexture) -> Unit,
    ) {
        glBindTextureUnit(
            unit,
            handle,
        )
        block(this)
        glBindTextureUnit(
            unit,
            0,
        )
    }

    fun bind(
        unit: Int,
        level: Int,
        layered: Boolean,
        layer: Int,
        access: Int,
        format: InternalFormat,
        block: (GlTexture) -> Unit,
    ) {
        glBindImageTexture(
            unit,
            handle,
            level,
            layered,
            layer,
            access,
            format.value,
        )
        block(this)
        glBindTextureUnit(
            unit,
            0,
        )
    }

    override fun close() {
        glDeleteTextures(handles)
    }
}

fun texture(target: GlTexture.Target, block: GlTexture.() -> Unit = {}): GlTexture {
    return GlTexture(target).apply(block)
}
