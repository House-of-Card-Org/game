package org.houseofcards.game.model

class MRoundState(
    val player: MPlayerRoundState = MPlayerRoundState(),
    val enemy: MEnemyRoundState = MEnemyRoundState(),
)
