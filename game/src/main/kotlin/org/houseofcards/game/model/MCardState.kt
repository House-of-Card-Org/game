package org.houseofcards.game.model

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable

@JsonSerializable
class MCardState(
    @all:JsonProperty
    var correct: Int = 0,
)
