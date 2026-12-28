package org.houseofcards.game.scene

import org.houseofcards.core.button
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.joml.Vector4f

context(context: SceneContext)
fun SceneBuilder.exit(
    cancel: UiValue<Unit>,
    confirm: UiValue<Unit>,
): EntityId = entity {
    this.enable = false

    component(::UiRoot)
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.align = UiAlign.CENTER
        this.justify = UiAlign.CENTER
    }
    component(::UiPanel) {
        this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
    }

    entity {
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Auto
            this.maxWidth = UiDimension.Fixed(600.0f)
            this.maxHeight = UiDimension.Fixed(600.0f)
            this.align = UiAlign.CENTER
            this.justify = UiAlign.CENTER
        }
        component(::UiPanel) {
            this.background = { Vector4f(0.1f, 0.1f, 0.1f, 1.0f) }
        }

        entity {
            component(::UiFlexLayout) {
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(50.0f)
                this.direction = UiDirection.VERTICAL
                this.align = UiAlign.CENTER
                this.justify = UiAlign.CENTER
                this.gap = 20.0f
            }

            entity {
                component(::UiFlexLayout)
                component(::UiText) {
                    this.text = { context.locale.menuExitTitle }
                    this.font = { context.titleFont }
                    this.scale = 2.0f
                }
            }

            entity {
                component(::UiScrollLayout) {
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                    this.direction = UiDirection.VERTICAL
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { context.locale.menuExitText }
                        this.font = { context.textFont }
                        this.scale = 1.0f
                    }
                }
            }

            entity {
                component(::UiFlexLayout) {
                    this.width = UiDimension.Fill
                    this.align = UiAlign.CENTER
                    this.justify = UiAlign.SPACE_BETWEEN
                }

                entity {
                    button(
                        text = { context.locale.menuExitCancel },
                        font = { context.textFont },
                        action = cancel,
                    )
                }

                entity {
                    button(
                        text = { context.locale.menuExitConfirm },
                        font = { context.textFont },
                        action = confirm,
                    )
                }
            }
        }
    }
}
