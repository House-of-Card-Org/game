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
        TEXTURE_1D(GL_TEXTURE_1D),
        TEXTURE_2D(GL_TEXTURE_2D),
        TEXTURE_3D(GL_TEXTURE_3D),
        TEXTURE_1D_ARRAY(GL_TEXTURE_1D_ARRAY),
        TEXTURE_2D_ARRAY(GL_TEXTURE_2D_ARRAY),
        TEXTURE_RECTANGLE(GL_TEXTURE_RECTANGLE),
        TEXTURE_CUBE_MAP(GL_TEXTURE_CUBE_MAP),
        TEXTURE_CUBE_MAP_ARRAY(GL_TEXTURE_CUBE_MAP_ARRAY),
        TEXTURE_BUFFER(GL_TEXTURE_BUFFER),
        TEXTURE_2D_MULTISAMPLE(GL_TEXTURE_2D_MULTISAMPLE),
        TEXTURE_2D_MULTISAMPLE_ARRAY(GL_TEXTURE_2D_MULTISAMPLE_ARRAY),
    }

    enum class Format(val value: Int) {
        RED(GL_RED),
        RG(GL_RG),
        RGB(GL_RGB),
        BGR(GL_BGR),
        RGBA(GL_RGBA),
        BGRA(GL_BGRA),
        RED_INTEGER(GL_RED_INTEGER),
        RG_INTEGER(GL_RG_INTEGER),
        RGB_INTEGER(GL_RGB_INTEGER),
        BGR_INTEGER(GL_BGR_INTEGER),
        RGBA_INTEGER(GL_RGBA_INTEGER),
        BGRA_INTEGER(GL_BGRA_INTEGER),
        STENCIL_INDEX(GL_STENCIL_INDEX),
        DEPTH_COMPONENT(GL_DEPTH_COMPONENT),
        DEPTH_STENCIL(GL_DEPTH_STENCIL),
    }

    enum class InternalFormat(val value: Int) {
        RGBA32F(GL_RGBA32F),
        RGBA16F(GL_RGBA16F),
        RG32F(GL_RG32F),
        RG16F(GL_RG16F),
        R11F_G11F_B10F(GL_R11F_G11F_B10F),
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
        RGBA16_SNORM(GL_RGBA16_SNORM),
        RGBA8_SNORM(GL_RGBA8_SNORM),
        RG16_SNORM(GL_RG16_SNORM),
        RG8_SNORM(GL_RG8_SNORM),
        R16_SNORM(GL_R16_SNORM),
        R8_SNORM(GL_R8_SNORM),
    }

    enum class Type(val value: Int) {
        UNSIGNED_BYTE(GL_UNSIGNED_BYTE),
        BYTE(GL_BYTE),
        UNSIGNED_SHORT(GL_UNSIGNED_SHORT),
        SHORT(GL_SHORT),
        UNSIGNED_INT(GL_UNSIGNED_INT),
        INT(GL_INT),
        FLOAT(GL_FLOAT),
        UNSIGNED_BYTE_3_3_2(GL_UNSIGNED_BYTE_3_3_2),
        UNSIGNED_BYTE_2_3_3_REV(GL_UNSIGNED_BYTE_2_3_3_REV),
        UNSIGNED_SHORT_5_6_5(GL_UNSIGNED_SHORT_5_6_5),
        UNSIGNED_SHORT_5_6_5_REV(GL_UNSIGNED_SHORT_5_6_5_REV),
        UNSIGNED_SHORT_4_4_4_4(GL_UNSIGNED_SHORT_4_4_4_4),
        UNSIGNED_SHORT_4_4_4_4_REV(GL_UNSIGNED_SHORT_4_4_4_4_REV),
        UNSIGNED_SHORT_5_5_5_1(GL_UNSIGNED_SHORT_5_5_5_1),
        UNSIGNED_SHORT_1_5_5_5_REV(GL_UNSIGNED_SHORT_1_5_5_5_REV),
        UNSIGNED_INT_8_8_8_8(GL_UNSIGNED_INT_8_8_8_8),
        UNSIGNED_INT_8_8_8_8_REV(GL_UNSIGNED_INT_8_8_8_8_REV),
        UNSIGNED_INT_10_10_10_2(GL_UNSIGNED_INT_10_10_10_2),
        UNSIGNED_INT_2_10_10_10_REV(GL_UNSIGNED_INT_2_10_10_10_REV),
    }

    enum class Wrap(val value: Int) {
        CLAMP_TO_EDGE(GL_CLAMP_TO_EDGE),
    }

    enum class Filter(val value: Int) {
        NEAREST(GL_NEAREST),
        LINEAR(GL_LINEAR),
    }

    private val handles = IntArray(1)

    val handle
        get() = handles[0]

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
