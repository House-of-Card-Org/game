package org.houseofcards.game

import org.houseofcards.core.Font
import org.houseofcards.core.Sprite
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneData
import org.houseofcards.core.scene.SceneState
import org.houseofcards.game.model.MHero

class SceneContext(
    val locale: LocaleMap,
    val heroes: Map<String, MHero>,
) {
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
