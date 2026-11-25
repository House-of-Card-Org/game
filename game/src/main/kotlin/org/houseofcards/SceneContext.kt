package org.houseofcards

import org.houseofcards.engine.Font
import org.houseofcards.engine.Sprite
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState

class SceneContext {
    lateinit var data: SceneData
    lateinit var state: SceneState

    lateinit var titleFont: Font
    lateinit var textFont: Font

    lateinit var sprites: Array<Sprite>

    var entry: EntityId? = null
    var newGame: EntityId? = null
    var initialCards: EntityId? = null
    var settings: EntityId? = null
    var credits: EntityId? = null

    var exit: EntityId? = null

    var active: EntityId? = null
        private set

    fun active(value: EntityId?) {
        state.reset(data)
        active?.let { state.enable(it, false) }
        value?.let { state.enable(it, true) }
        active = value
    }
}
