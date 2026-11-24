package org.houseofcards.entity

import org.houseofcards.SceneContext
import org.houseofcards.engine.Font
import org.houseofcards.engine.Sprite
import org.houseofcards.engine.ecs.*
import org.joml.Vector4f

fun Entity.hero(
    context: SceneContext,
    next: UiValue<Entity>,
    text: String,
    font: UiValue<Font>,
    sprite: UiValue<Sprite>,
) {
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.minHeight = UiDimension.Fixed(400.0f)
        this.padding = UiInset(20.0f)
        this.align = UiAlign.Center
        this.justify = UiAlign.Center
    }
    val button = component(::UiButton) {
        this.action = { engine ->
            println("select $text")

            context.active = next(engine)
        }
    }

    component(::UiPanel) {
        this.background = {
            when {
                button.pressed -> Vector4f(0.3f)
                button.hovered -> Vector4f(0.5f)
                else -> Vector4f(0.2f)
            }
        }
    }
    component(::UiSprite) {
        this.sprite = sprite
        this.frame = { engine -> engine.count / 4 }
        this.mode = UiSprite.Mode.Fit
        this.align = UiSprite.Axis(
            UiSprite.Align.Center,
            UiSprite.Align.End,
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
