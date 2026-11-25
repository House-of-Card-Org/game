package org.houseofcards.scene

import org.houseofcards.SceneContext
import org.houseofcards.engine.Engine
import org.houseofcards.engine.button
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneBuilder
import org.houseofcards.engine.ui.*
import org.joml.Vector4f

fun SceneBuilder.entry(context: SceneContext): EntityId = entity {
    this.enable = false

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
            this.text = {
                val engine = contextOf<Engine>()

                "FPS: ${engine.frequency}"
            }
            this.font = { context.textFont }
            this.scale = 0.5f
        }
    }

    entity {
        button({ "New Game" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
            context.active(context.newGame)
        }
    }

    entity {
        button({ "Settings" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
            context.active(context.settings)
        }
    }

    entity {
        button({ "Credits" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
            context.active(context.credits)
        }
    }

    entity {
        button({ "Exit Game" }, { context.textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
            val engine = contextOf<Engine>()

            engine.interrupt()
        }
    }
}
