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

    var entry: EntityId = EntityId.NULL
    var newGame: EntityId = EntityId.NULL
    var initialCards: EntityId = EntityId.NULL
    var settings: EntityId = EntityId.NULL
    var credits: EntityId = EntityId.NULL

    var exit: EntityId = EntityId.NULL

    var active: EntityId = EntityId.NULL
        private set

    fun active(value: EntityId) {
        state.reset(data)
        state.enable(active, false)
        state.enable(value, true)
        active = value
    }
}
