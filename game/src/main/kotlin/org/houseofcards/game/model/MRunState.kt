package org.houseofcards.game.model

class MRunState(
    val hero: String,
    var rounds: Int = 0,
    val player: MPlayerRunState = MPlayerRunState(),
)
