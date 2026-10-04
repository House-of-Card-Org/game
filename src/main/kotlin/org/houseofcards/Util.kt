package org.houseofcards

import org.joml.*
import java.nio.ByteBuffer

fun ByteBuffer.put(v: Vector2ic): ByteBuffer {
    putInt(v.x())
    putInt(v.y())
    return this
}

fun ByteBuffer.put(v: Vector2fc): ByteBuffer {
    putFloat(v.x())
    putFloat(v.y())
    return this
}

fun ByteBuffer.put(v: Vector3ic): ByteBuffer {
    putInt(v.x())
    putInt(v.y())
    putInt(v.z())
    return this
}

fun ByteBuffer.put(v: Vector3fc): ByteBuffer {
    putFloat(v.x())
    putFloat(v.y())
    putFloat(v.z())
    return this
}

fun ByteBuffer.put(v: Vector4ic): ByteBuffer {
    putInt(v.x())
    putInt(v.y())
    putInt(v.z())
    putInt(v.w())
    return this
}

fun ByteBuffer.put(v: Vector4fc): ByteBuffer {
    putFloat(v.x())
    putFloat(v.y())
    putFloat(v.z())
    putFloat(v.w())
    return this
}
