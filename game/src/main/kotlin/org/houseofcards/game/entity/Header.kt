package org.houseofcards.game.entity

import org.houseofcards.core.Font
import org.houseofcards.core.button
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext

context(context: SceneContext)
fun SceneBuilder.EntityBuilder.header(
    prev: UiValue<EntityId>,
    label: UiValue<String>,
    titleFont: UiValue<Font>,
    textFont: UiValue<Font>,
) {
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.direction = UiDirection.HORIZONTAL
        this.align = UiAlign.CENTER
        this.justify = UiAlign.SPACE_BETWEEN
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
        button({ context.locale.menuBack }, textFont) {
            context.transitionMenu(prev())
        }
    }
}
