package org.houseofcards.engine.data

import org.houseofcards.engine.resource.ObjectResource
import org.joml.Vector2f
import org.joml.Vector2fc
import org.joml.Vector3f
import org.joml.Vector3fc
import java.io.InputStream

private fun parse(
    positions: MutableList<Vector3fc>,
    textures: MutableList<Vector2fc>,
    normals: MutableList<Vector3fc>,
    faces: MutableList<Object.Face>,
    line: String,
) {
    if (line.isEmpty())
        return

    if (line.startsWith('#'))
        return

    val parts = line.split("\\s+".toRegex())
    when (parts[0]) {
        "v" -> {
            require(parts.size == 4)

            val v0 = parts[1].toFloat()
            val v1 = parts[2].toFloat()
            val v2 = parts[3].toFloat()

            positions += Vector3f(v0, v1, v2)
        }

        "vt" -> {
            require(parts.size == 3)

            val v0 = parts[1].toFloat()
            val v1 = parts[2].toFloat()

            textures += Vector2f(v0, v1)
        }

        "vn" -> {
            require(parts.size == 4)

            val v0 = parts[1].toFloat()
            val v1 = parts[2].toFloat()
            val v2 = parts[3].toFloat()

            normals += Vector3f(v0, v1, v2)
        }

        "f" -> {
            require(parts.size >= 4)

            val vertices = parts
                .subList(1, parts.size)
                .map {
                    val segments = it
                        .split('/')
                        .map(String::toInt)
                    require(segments.size in 1..3)

                    val position: Int
                    val texture: Int
                    val normal: Int

                    when (segments.size) {
                        1 -> {
                            position = segments[0]
                            texture = 0
                            normal = 0
                        }

                        2 -> {
                            position = segments[0]
                            texture = segments[1]
                            normal = 0
                        }

                        3 -> {
                            position = segments[0]
                            texture = segments[1]
                            normal = segments[2]
                        }

                        else -> error("dead code")
                    }

                    Object.Vertex(
                        position,
                        texture,
                        normal,
                    )
                }

            faces += Object.Face(vertices)
        }

        else -> Unit
    }
}

data class Object(
    val positions: List<Vector3fc>,
    val textures: List<Vector2fc>,
    val normals: List<Vector3fc>,
    val faces: List<Face>,
    val static: Boolean,
) {
    data class Vertex(
        val position: Int,
        val texture: Int,
        val normal: Int,
    ) {
        companion object {
            const val SIZE_BYTES = (3 + 2 + 3) * Float.SIZE_BYTES

            const val OFFSET_POSITION = 0
            const val OFFSET_TEXTURE = 3 * Float.SIZE_BYTES
            const val OFFSET_NORMAL = (3 + 2) * Float.SIZE_BYTES
        }
    }

    data class Face(
        val vertices: List<Vertex>,
    )

    companion object {
        fun load(
            descriptor: ObjectResource.Descriptor,
            stream: InputStream,
        ): Object {
            val positions = mutableListOf<Vector3fc>()
            val textures = mutableListOf<Vector2fc>()
            val normals = mutableListOf<Vector3fc>()
            val faces = mutableListOf<Face>()

            stream.bufferedReader().forEachLine { line ->
                parse(
                    positions,
                    textures,
                    normals,
                    faces,
                    line.trim(),
                )
            }

            return Object(
                positions,
                textures,
                normals,
                faces,
                descriptor.static,
            )
        }
    }
}
