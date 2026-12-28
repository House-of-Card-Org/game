package org.houseofcards.game.entity

import org.houseofcards.core.Engine
import org.houseofcards.core.Font
import org.houseofcards.core.Sprite
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.joml.Vector4f

context(context: SceneContext)
fun SceneBuilder.EntityBuilder.hero(
    next: UiValue<EntityId>,
    text: String,
    font: UiValue<Font>,
    sprite: UiValue<Sprite>,
) {
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.minHeight = UiDimension.Fixed(400.0f)
        this.padding = UiInset(20.0f)
        this.align = UiAlign.CENTER
        this.justify = UiAlign.CENTER
    }
    val button = component(::UiButton) {
        this.action = {
            println("select $text")

            context.active(next())
        }
    }

    component(::UiPanel) {
        this.background = {
            when {
                button.getPressed() -> Vector4f(0.3f)
                button.getHovered() -> Vector4f(0.5f)
                else -> Vector4f(0.2f)
            }
        }
    }
    component(::UiSprite) {
        this.sprite = sprite
        this.frame = {
            val engine = contextOf<Engine>()

            (engine.time.inWholeMilliseconds / 80L).toInt()
        }
        this.mode = UiSprite.Mode.FIT
        this.align = UiSprite.Axis(
            UiSprite.Align.CENTER,
            UiSprite.Align.END,
        )
    }

    entity {
        component(::UiFlexLayout)
        component(::UiText) {
            this.text = { text }
            this.font = font
            this.scale = 1.5f
        }
    }
}
