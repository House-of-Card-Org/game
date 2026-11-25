package org.houseofcards.model

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

@JsonSerializable
class MHeroState(
    @all:JsonProperty
    var experience: Int = 0,
)
