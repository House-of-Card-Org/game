package org.houseofcards.entity

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
import org.houseofcards.engine.button
import org.houseofcards.engine.ecs.*
import org.joml.Vector4f

fun Entity.exit(
    titleFont: UiValue<Font>,
    textFont: UiValue<Font>,
    cancel: (Engine) -> Unit,
    confirm: (Engine) -> Unit,
) {
    component(::UiRoot)
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.align = UiAlign.Center
        this.justify = UiAlign.Center
    }
    component(::UiPanel) {
        this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
    }

    entity {
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Auto
            this.maxWidth = UiDimension.Fixed(600.0f)
            this.maxHeight = UiDimension.Fixed(400.0f)
            this.align = UiAlign.Center
            this.justify = UiAlign.Center
        }
        component(::UiPanel) {
            this.background = { Vector4f(0.1f, 0.1f, 0.1f, 1.0f) }
        }

        entity {
            component(::UiFlexLayout) {
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(50.0f)
                this.direction = UiDirection.Vertical
                this.align = UiAlign.Center
                this.justify = UiAlign.Center
                this.gap = 20.0f
            }

            entity {
                component(::UiFlexLayout)
                component(::UiText) {
                    this.text = { "Exit to Menu" }
                    this.font = titleFont
                    this.scale = 2.0f
                }
            }

            entity {
                component(::UiScrollLayout) {
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                    this.direction = UiDirection.Vertical
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "Do you really want to exit? All unsaved progress will be lost FOREVER." }
                        this.font = textFont
                        this.scale = 1.0f
                    }
                }
            }

            entity {
                component(::UiFlexLayout) {
                    this.width = UiDimension.Fill
                    this.align = UiAlign.Center
                    this.justify = UiAlign.SpaceBetween
                }

                entity {
                    button({ "Cancel" }, textFont, action = cancel)
                }

                entity {
                    button({ "Confirm" }, textFont, action = confirm)
                }
            }
        }
    }
}
