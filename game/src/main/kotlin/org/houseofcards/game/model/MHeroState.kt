package org.houseofcards.game.model

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable

@JsonSerializable
class MHeroState(
    @all:JsonProperty
    var experience: Int = 0,
)
