package org.houseofcards.game.scene

import org.houseofcards.core.button
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.joml.Vector4f

context(context: SceneContext)
fun SceneBuilder.initialCards(): EntityId = entity {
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
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.direction = UiDirection.HORIZONTAL
            this.align = UiAlign.CENTER
            this.justify = UiAlign.SPACE_BETWEEN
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
            button(
                text = { context.locale.menuBack },
                font = { context.textFont },
            ) {
                context.state.enable(context.exit, true)
            }
        }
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

            for (i in 0 until 16) {
                entity {
                    component(::UiFlexLayout) {
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                        this.minHeight = UiDimension.Fixed(400.0f)
                        this.align = UiAlign.CENTER
                        this.justify = UiAlign.CENTER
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
