package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Mesh
import org.houseofcards.engine.gl.GlTexture
import org.joml.Matrix4f
import org.joml.Vector2f
import org.lwjgl.opengl.GL11.*
import org.lwjgl.system.MemoryUtil.NULL

class UiSprite(override val entity: EntityId) : UiDrawable {

    lateinit var atlas: GlTexture
    lateinit var frames: List<Mesh>

    var frameWidth: Int = 0
    var frameHeight: Int = 0

    var frame: Int = 0
    var scale: Float = 1.0f

    override fun measure(
        engine: Engine,
        constraints: UiConstraints,
    ): UiMeasureResult {
        return UiMeasureResult(
            (scale * frameWidth)
                .coerceAtLeast(constraints.minWidth)
                .coerceAtMost(constraints.maxWidth),
            (scale * frameHeight)
                .coerceAtLeast(constraints.minHeight)
                .coerceAtMost(constraints.maxHeight),
        )
    }

    override fun draw(
        engine: Engine,
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    ) {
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

            program.uniform("u_bound", 1)

            atlas.bind(0) {
                frames[frame % frames.size].bind { _, mesh ->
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
