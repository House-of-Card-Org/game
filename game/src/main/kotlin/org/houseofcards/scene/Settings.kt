package org.houseofcards.scene

import org.houseofcards.SceneContext
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneBuilder
import org.houseofcards.engine.ui.*
import org.houseofcards.entity.header
import org.joml.Vector4f

fun SceneBuilder.settings(context: SceneContext): EntityId = entity {
    this.enable = false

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
        header(
            context,
            { context.entry!! },
            { "Settings" },
            { context.titleFont },
            { context.textFont },
        )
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
