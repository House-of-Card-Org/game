package org.houseofcards.engine

import org.joml.*
import java.nio.ByteBuffer

fun ByteBuffer.put(value: Vector2fc): ByteBuffer {
    putFloat(value[0])
    putFloat(value[1])
    return this
}

fun ByteBuffer.put(value: Vector3fc): ByteBuffer {
    putFloat(value[0])
    putFloat(value[1])
    putFloat(value[2])
    return this
}

fun ByteBuffer.put(value: Vector4fc): ByteBuffer {
    putFloat(value[0])
    putFloat(value[1])
    putFloat(value[2])
    putFloat(value[3])
    return this
}

fun ByteBuffer.put(value: Vector2ic): ByteBuffer {
    putInt(value[0])
    putInt(value[1])
    return this
}

fun ByteBuffer.put(value: Vector3ic): ByteBuffer {
    putInt(value[0])
    putInt(value[1])
    putInt(value[2])
    return this
}

fun ByteBuffer.put(value: Vector4ic): ByteBuffer {
    putInt(value[0])
    putInt(value[1])
    putInt(value[2])
    putInt(value[3])
    return this
}
