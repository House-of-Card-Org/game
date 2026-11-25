package org.houseofcards.scene

import org.houseofcards.SceneContext
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneBuilder
import org.houseofcards.engine.ui.*
import org.houseofcards.entity.header
import org.houseofcards.entity.hero
import org.joml.Vector4f

fun SceneBuilder.newGame(context: SceneContext): EntityId = entity {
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
            { "Select your Hero" },
            { context.titleFont },
            { context.textFont },
        )
    }

    entity {
        component(::UiScrollLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Fill
            this.direction = UiDirection.Vertical
        }

        entity {
            component(::UiGridLayout) {
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.columns = UiGridColumns.Adaptive(300.0f)
                this.gap.set(20.0f)
            }

            for (i in 0 until 24) {
                entity {
                    hero(
                        context,
                        { context.initialCards!! },
                        "Hero ${i + 1}",
                        { context.titleFont },
                        { context.sprites[i % context.sprites.size] },
                    )
                }
            }
        }
    }
}
