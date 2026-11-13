package org.houseofcards.engine.ecs

interface Component {

    val entity: Entity
    val scene: Scene
        get() = entity.scene
}
