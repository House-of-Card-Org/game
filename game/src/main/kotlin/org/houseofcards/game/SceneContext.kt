package org.houseofcards.game

import org.houseofcards.core.Font
import org.houseofcards.core.Sprite
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneData
import org.houseofcards.core.scene.SceneState
import org.houseofcards.game.model.MApplicationState
import org.houseofcards.game.model.MHero

class SceneContext(
    val locale: LocaleMap,
    val heroes: List<MHero>,
    val state: MApplicationState,
) {
    val sceneState: SceneState = SceneState()

    lateinit var sceneDataMenu: SceneData
    lateinit var sceneDataGame: SceneData

    lateinit var titleFont: Font
    lateinit var textFont: Font

    lateinit var sprites: Map<String, Sprite>

    var menuMain: EntityId = EntityId.NULL
    var menuNewGame: EntityId = EntityId.NULL
    var menuSettings: EntityId = EntityId.NULL
    var menuCredits: EntityId = EntityId.NULL

    var menuDeck: EntityId = EntityId.NULL
    var menuArena: EntityId = EntityId.NULL
    var menuPause: EntityId = EntityId.NULL
    var menuExit: EntityId = EntityId.NULL

    private var active: EntityId = EntityId.NULL
    private val transitions = mutableListOf<Pair<SceneData, EntityId>>()

    fun transitionMenu(entity: EntityId) {
        transition(sceneDataMenu, entity)
    }

    fun transitionGame(entity: EntityId) {
        transition(sceneDataGame, entity)
    }

    fun transition(
        sceneData: SceneData,
        entity: EntityId,
    ) {
        transitions += sceneData to entity
    }

    fun doTransitions() {
        for ((sceneData, entity) in transitions) {
            sceneState.reset(sceneData)
            sceneState.enable(active, false)
            sceneState.enable(entity, true)
            active = entity
        }
        transitions.clear()
    }
}
