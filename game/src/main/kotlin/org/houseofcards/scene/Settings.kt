package org.houseofcards.scene

import org.houseofcards.SceneContext
import org.houseofcards.engine.button
import org.houseofcards.engine.ecs.*
import org.joml.Vector4f

fun Scene.settings(context: SceneContext): Entity = entity {
    val self = this
    self.enable = false

    component(::UiRoot)
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.padding = UiInset(20.0f)
        this.direction = UiDirection.Vertical
        this.gap = 20.0f
    }
    component(::UiPanel) {
        this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
    }

    entity {
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.direction = UiDirection.Horizontal
            this.align = UiAlign.Center
            this.justify = UiAlign.SpaceBetween
        }

        entity {
            component(::UiFlexLayout)
            component(::UiText) {
                this.text = { "Settings" }
                this.font = { context.titleFont }
                this.scale = 2.0f
            }
        }

        entity {
            button({ "Back" }, { context.textFont }) {
                context.entry.enable = true
                self.enable = false
            }
        }
    }

    entity {
        component(::UiFlexLayout)
        component(::UiText) {
            this.text = { engine -> "FPS: ${engine.frequency}" }
            this.font = { context.textFont }
            this.scale = 0.5f
        }
    }

    entity {
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Fill
            this.direction = UiDirection.Vertical
            this.gap = 20.0f
        }

        entity {
            component(::UiFlexLayout)
            component(::UiText) {
                this.text = { "TODO" }
                this.font = { context.textFont }
            }
        }
    }
}
