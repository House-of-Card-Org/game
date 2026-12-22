package org.houseofcards.game.model

class MEnemyRoundState(
    var health: Float = 1.0f,
    val deck: MutableSet<String> = mutableSetOf(),
)
