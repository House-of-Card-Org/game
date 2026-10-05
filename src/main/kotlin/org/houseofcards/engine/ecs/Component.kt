package org.houseofcards.engine.ecs

interface Component {

    fun onStart() {}

    fun onFrame() {}

    fun onStop() {}
}
