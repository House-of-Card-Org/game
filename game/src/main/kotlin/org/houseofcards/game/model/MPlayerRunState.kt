package org.houseofcards.game.model

class MPlayerRunState(
    var health: Float = 1.0f,
    val stash: MutableSet<String> = mutableSetOf(),
    var experience: Int = 0,
)
