package org.houseofcards.engine.ecs

interface Component {

    val scene: Scene
    val entity: Entity

    fun onStart() {}

    fun onFrame() {}

    fun onStop() {}
}
