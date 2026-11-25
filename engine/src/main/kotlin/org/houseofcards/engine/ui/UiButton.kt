package org.houseofcards.engine.ui

import org.houseofcards.engine.ecs.Component
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneState

class UiButton(override val entity: EntityId) : Component {

    val hovered = listOf(this, "hovered")
    val pressed = listOf(this, "pressed")

    var enabled: Boolean = true
    var action: UiValue<Unit> = {}

    context(state: SceneState)
    fun getHovered(): Boolean {
        return state[hovered, { false }]
    }

    context(state: SceneState)
    fun getPressed(): Boolean {
        return state[pressed, { false }]
    }

    context(state: SceneState)
    fun setHovered(value: Boolean) {
        state[hovered] = value
    }

    context(state: SceneState)
    fun setPressed(value: Boolean) {
        state[pressed] = value
    }
}
