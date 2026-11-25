package org.houseofcards.scene

import org.houseofcards.SceneContext
import org.houseofcards.engine.button
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneBuilder
import org.houseofcards.engine.ui.*
import org.joml.Vector4f

fun SceneBuilder.initialCards(context: SceneContext): EntityId = entity {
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
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.direction = UiDirection.Horizontal
            this.align = UiAlign.Center
            this.justify = UiAlign.SpaceBetween
        }

        entity {
            component(::UiFlexLayout)
            component(::UiText) {
                this.text = { "Your initial Cards" }
                this.font = { context.titleFont }
                this.scale = 2.0f
            }
        }

        entity {
            button({ "Back" }, { context.textFont }) {
                context.state.enable(context.exit!!, true)
            }
        }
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

            for (i in 0 until 16) {
                entity {
                    component(::UiFlexLayout) {
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                        this.minHeight = UiDimension.Fixed(400.0f)
                        this.align = UiAlign.Center
                        this.justify = UiAlign.Center
                    }
                    component(::UiPanel) {
                        this.background = { Vector4f(0.2f) }
                    }

                    entity {
                        component(::UiFlexLayout)
                        component(::UiText) {
                            this.text = { "Card ${i + 1}" }
                            this.font = { context.titleFont }
                            this.scale = 1.5f
                        }
                    }
                }
            }
        }
    }
}
