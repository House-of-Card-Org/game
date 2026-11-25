package org.houseofcards.model

class MRunState(
    var rounds: Int = 0,
    val player: MPlayerRunState = MPlayerRunState(),
)
