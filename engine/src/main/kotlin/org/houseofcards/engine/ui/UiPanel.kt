package org.houseofcards.engine.ui

import org.houseofcards.engine.Engine
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector4f
import org.lwjgl.opengl.GL11.*
import org.lwjgl.system.MemoryUtil.NULL

class UiPanel(override val entity: EntityId) : UiDrawable {

    var background: UiValue<Vector4f>? = null

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun measure(
        constraints: UiConstraints,
    ): UiMeasureResult {
        return UiMeasureResult(constraints.minWidth, constraints.minHeight)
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
        val color = when (val background = background) {
            null -> return
            else -> background()
        }

        engine.program.flat.bind { program ->
            program.uniform(
                "u_model",
                false,
                Matrix4f()
                    .translate(
                        position.x,
                        position.y,
                        0.0f,
                    )
                    .scale(size.x, size.y, 1.0f),
            )
            program.uniform(
                "u_projection",
                false,
                engine.window.viewportProjection,
            )

            program.uniform("u_bound", 0)
            program.uniform("u_color", color)

            engine.mesh.plane.bind { _, mesh ->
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
