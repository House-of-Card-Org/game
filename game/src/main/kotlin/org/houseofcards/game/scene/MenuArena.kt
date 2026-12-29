package org.houseofcards.game.scene

import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext

context(context: SceneContext)
fun SceneBuilder.menuArena(): EntityId = entity {
    this.enable = false

    component(::UiRoot)
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.direction = UiDirection.VERTICAL
    }
    component(::UiText) {
        this.text = { "TODO: game arena" }
        this.font = { context.titleFont }
    }
}
