package org.houseofcards.game.scene

import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.houseofcards.game.entity.header
import org.houseofcards.game.entity.hero
import org.joml.Vector4f

fun SceneBuilder.newGame(context: SceneContext): EntityId = entity {
    this.enable = false

    component(::UiRoot)
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.padding = UiInset(20.0f)
        this.direction = UiDirection.VERTICAL
        this.gap = 20.0f
    }
    component(::UiPanel) {
        this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
    }

    entity {
        header(
            context,
            { context.entry },
            { "Select your Hero" },
            { context.titleFont },
            { context.textFont },
        )
    }

    entity {
        component(::UiScrollLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Fill
            this.direction = UiDirection.VERTICAL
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
                        { context.initialCards },
                        "Hero ${i + 1}",
                        { context.titleFont },
                        { context.sprites[i % context.sprites.size] },
                    )
                }
            }
        }
    }
}
