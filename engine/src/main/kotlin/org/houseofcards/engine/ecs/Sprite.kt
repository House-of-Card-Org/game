package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.gl.GlTexture
import org.joml.Vector2f

class Sprite(override val entity: EntityId) : UiDrawable {

    var atlas: GlTexture? = null
    var count: Int = 1
    var delay: Float = 0.0f

    override fun measure(
        engine: Engine,
        constraints: UiConstraints,
    ): UiMeasureResult {
        TODO()
    }

    override fun draw(
        engine: Engine,
        position: Vector2f,
        size: Vector2f,
        padding: UiInset,
    ) {
        TODO()
    }
}
