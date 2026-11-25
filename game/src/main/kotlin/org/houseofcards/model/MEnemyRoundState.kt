package org.houseofcards.model

class MEnemyRoundState(
    var health: Float = 1.0f,
    val deck: MutableSet<String> = mutableSetOf(),
)
