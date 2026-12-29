package org.houseofcards.game.scene

import org.houseofcards.core.Engine
import org.houseofcards.core.button
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.joml.Vector4f

context(context: SceneContext)
fun SceneBuilder.menuMain(): EntityId = entity {
    this.enable = false

    component(::UiRoot)
    component(::UiFlexLayout) {
        this.padding = UiInset(20.0f)
        this.direction = UiDirection.VERTICAL
        this.gap = 20.0f
        this.align = UiAlign.CENTER
        this.justify = UiAlign.CENTER
    }
    component(::UiPanel) {
        this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
    }

    entity {
        component(::UiFlexLayout) {
            this.padding = UiInset(bottom = 20.0f)
        }
        component(::UiText) {
            this.text = { context.locale.menuTitle }
            this.font = { context.titleFont }
            this.scale = 2.5f
        }
    }

    entity {
        component(::UiFlexLayout) {
            this.padding = UiInset(bottom = 40.0f)
        }
        component(::UiText) {
            this.text = { "FPS: ${contextOf<Engine>().frequency}" }
            this.font = { context.textFont }
            this.scale = 0.5f
        }
    }

    entity {
        button(
            text = { context.locale.menuMainNewGame },
            font = { context.textFont },
            layout = { this.width = UiDimension.Fixed(400.0f) },
        ) { context.transitionMenu(context.menuNewGame) }
    }

    entity {
        button(
            text = { context.locale.menuMainSettings },
            font = { context.textFont },
            layout = { this.width = UiDimension.Fixed(400.0f) },
        ) { context.transitionMenu(context.menuSettings) }
    }

    entity {
        button(
            text = { context.locale.menuMainCredits },
            font = { context.textFont },
            layout = { this.width = UiDimension.Fixed(400.0f) },
        ) { context.transitionMenu(context.menuCredits) }
    }

    entity {
        button(
            text = { context.locale.menuMainExit },
            font = { context.textFont },
            layout = { this.width = UiDimension.Fixed(400.0f) },
        ) { contextOf<Engine>().interrupt() }
    }
}
