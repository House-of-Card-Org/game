package org.houseofcards.entity

import org.houseofcards.SceneContext
import org.houseofcards.engine.Font
import org.houseofcards.engine.button
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneBuilder
import org.houseofcards.engine.ui.*

fun SceneBuilder.EntityBuilder.header(
    context: SceneContext,
    prev: UiValue<EntityId>,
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
            context.active(prev())
        }
    }
}
