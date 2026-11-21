package org.houseofcards.engine.ecs

import org.joml.*

class Transform(
    override val entity: EntityId,
    val translation: Vector3f = Vector3f(),
    val rotation: Quaternionf = Quaternionf(),
    val scale: Vector3f = Vector3f(),
) : Component {

    val matrix
        get() = Matrix4f()
            .translate(translation)
            .rotate(rotation)
            .scale(scale)

    fun translate(v: Vector3fc): Transform {
        translation += v
        return this
    }

    fun translate(x: Float, y: Float, z: Float): Transform {
        return translate(Vector3f(x, y, z))
    }

    fun scale(v: Vector3fc): Transform {
        scale *= v
        return this
    }

    fun scale(x: Float, y: Float, z: Float): Transform {
        return scale(Vector3f(x, y, z))
    }

    fun scale(v: Float): Transform {
        scale *= v
        return this
    }

    fun rotate(angle: Float, axis: Vector3fc): Transform {
        rotation.rotateAxis(angle, axis)
        return this
    }

    fun rotate(angle: Float, axisX: Float, axisY: Float, axisZ: Float): Transform {
        return rotate(angle, Vector3f(axisX, axisY, axisZ))
    }

    fun rotate(from: Vector3fc, to: Vector3fc): Transform {
        rotation.rotateTo(from, to)
        return this
    }
}
