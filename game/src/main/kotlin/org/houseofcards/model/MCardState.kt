package org.houseofcards.model

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

@JsonSerializable
class MCardState(
    @all:JsonProperty
    var correct: Int = 0,
)
