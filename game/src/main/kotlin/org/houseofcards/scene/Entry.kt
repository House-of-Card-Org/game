package org.houseofcards.scene

import org.houseofcards.SceneContext
import org.houseofcards.engine.button
import org.houseofcards.engine.ecs.*
import org.joml.Vector4f

fun Scene.entry(context: SceneContext): Entity = entity {
    val self = this

    component(::UiRoot)
    component(::UiFlexLayout) {
        this.padding = UiInset(20.0f)
        this.direction = UiDirection.Vertical
        this.gap = 20.0f
        this.align = UiAlign.Center
        this.justify = UiAlign.Center
    }
    component(::UiPanel) {
        this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
    }

    entity {
        component(::UiFlexLayout) {
            this.padding = UiInset(bottom = 20.0f)
        }
        component(::UiText) {
            this.text = { "House of Cards" }
            this.font = { context.titleFont }
            this.scale = 2.5f
        }
    }

    entity {
        component(::UiFlexLayout) {
            this.padding = UiInset(bottom = 40.0f)
        }
        component(::UiText) {
            this.text = { engine -> "FPS: ${engine.frequency}" }
            this.font = { context.textFont }
            this.scale = 0.5f
        }
    }

    entity {
        button({ "New Game" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
            self.enable = false
            context.newGame.enable = true
        }
    }

    entity {
        button({ "Settings" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
            self.enable = false
            context.settings.enable = true
        }
    }

    entity {
        button({ "Credits" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
            self.enable = false
            context.credits.enable = true
        }
    }

    entity {
        button({ "Exit Game" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) { engine ->
            engine.interrupt()
        }
    }
}
