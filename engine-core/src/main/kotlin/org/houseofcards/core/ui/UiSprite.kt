package org.houseofcards.core.ui

import org.houseofcards.core.Engine
import org.houseofcards.core.Sprite
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneData
import org.houseofcards.core.scene.SceneState
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector4f
import org.lwjgl.opengl.GL11.*
import org.lwjgl.system.MemoryUtil.NULL

class UiSprite(override val entity: EntityId) : UiDrawable {

    enum class Mode {
        FIT,
        FILL,
        STRETCH,
    }

    enum class Align {
        START,
        CENTER,
        END,
    }

    data class Axis(val x: Align, val y: Align)

    lateinit var sprite: UiValue<Sprite?>

    var frame: UiValue<Int> = { 0 }
    var scale: Float = 1.0f
    var mode: Mode = Mode.FIT
    var align: Axis = Axis(Align.CENTER, Align.CENTER)

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun measure(
        constraints: UiConstraints,
    ): UiMeasureResult {
        return when (val sprite = sprite()) {
            null -> UiMeasureResult(
                constraints.minWidth,
                constraints.minHeight,
            )

            else -> UiMeasureResult(
                (scale * sprite.frameWidth)
                    .coerceAtLeast(constraints.minWidth)
                    .coerceAtMost(constraints.maxWidth),
                (scale * sprite.frameHeight)
                    .coerceAtLeast(constraints.minHeight)
                    .coerceAtMost(constraints.maxHeight),
            )
        }
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun draw(
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    ) {
        val sprite = sprite() ?: return
        val frame = frame()

        val aspect = sprite.frameWidth.toFloat() / sprite.frameHeight.toFloat()
        val target = size.x / size.y

        val (width, height) = when (mode) {
            Mode.STRETCH -> size.x to size.y

            Mode.FIT -> when {
                aspect > target -> size.x to (size.x / aspect)
                else -> (size.y * aspect) to size.y
            }

            Mode.FILL -> when {
                aspect > target -> (size.y * aspect) to size.y
                else -> size.x to (size.x / aspect)
            }
        }

        val offsetX = when (align.x) {
            Align.START -> 0.0f
            Align.CENTER -> (size.x - width) * 0.5f
            Align.END -> (size.x - width)
        }
        val offsetY = when (align.y) {
            Align.START -> 0.0f
            Align.CENTER -> (size.y - height) * 0.5f
            Align.END -> (size.y - height)
        }

        engine.program.flat.bind { program ->
            program.uniform(
                "u_model",
                false,
                Matrix4f()
                    .translate(
                        position.x + offsetX,
                        position.y + offsetY,
                        0.0f,
                    )
                    .scale(
                        width,
                        height,
                        1.0f,
                    ),
            )
            program.uniform(
                "u_projection",
                false,
                engine.window.viewportProjection,
            )

            program.uniform("u_bound", 1)
            program.uniform("u_color", Vector4f(1.0f))

            sprite.atlas.bind(0) {
                sprite.frames[frame % sprite.frames.size].bind { _, mesh ->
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
}
