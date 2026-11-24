package org.houseofcards.entity

import org.houseofcards.engine.Font
import org.houseofcards.engine.button
import org.houseofcards.engine.ecs.*

fun Entity.header(
    self: Entity,
    prev: Entity,
    label: UiValue<String>,
    titleFont: UiValue<Font>,
    textFont: UiValue<Font>,
) {
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.direction = UiDirection.Horizontal
        this.align = UiAlign.Center
        this.justify = UiAlign.SpaceBetween
    }

    entity {
        component(::UiFlexLayout)
        component(::UiText) {
            this.text = label
            this.font = titleFont
            this.scale = 2.0f
        }
    }

    entity {
        button({ "Back" }, textFont) {
            prev.enable = true
            self.enable = false
        }
    }
}
