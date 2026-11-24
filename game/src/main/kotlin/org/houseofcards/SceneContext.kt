package org.houseofcards

import org.houseofcards.engine.Font
import org.houseofcards.engine.Sprite
import org.houseofcards.engine.ecs.Entity

class SceneContext {
    lateinit var titleFont: Font
    lateinit var textFont: Font

    lateinit var sprites: Array<Sprite>

    lateinit var entry: Entity
    lateinit var newGame: Entity
    lateinit var initialCards: Entity
    lateinit var settings: Entity
    lateinit var credits: Entity
}
