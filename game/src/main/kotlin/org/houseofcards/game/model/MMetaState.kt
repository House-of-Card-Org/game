package org.houseofcards.game.model

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable

@JsonSerializable
class MMetaState(
    @all:JsonProperty
    val hero: MutableMap<String, MHeroState> = mutableMapOf(),
    @all:JsonProperty
    val card: MutableMap<String, MCardState> = mutableMapOf(),
)
