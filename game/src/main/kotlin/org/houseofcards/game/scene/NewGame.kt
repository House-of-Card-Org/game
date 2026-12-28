package org.houseofcards.game.scene

import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.houseofcards.game.entity.header
import org.houseofcards.game.entity.hero
import org.joml.Vector4f

context(context: SceneContext)
fun SceneBuilder.newGame(): EntityId = entity {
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
            prev = { context.entry },
            label = { context.locale.menuNewGameTitle },
            titleFont = { context.titleFont },
            textFont = { context.textFont },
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

            for (hero in context.heroes) {
                entity {
                    hero(
                        next = { context.initialCards },
                        text = context.locale.label(hero.id),
                        font = { context.titleFont },
                        symbol = { hero.symbol?.let(context.sprites::get) },
                        poster = { hero.poster?.let(context.sprites::get) },
                    )
                }
            }
        }
    }
}
