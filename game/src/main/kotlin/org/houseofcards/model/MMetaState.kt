package org.houseofcards.model

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

@JsonSerializable
class MMetaState(
    @all:JsonProperty
    val hero: MutableMap<String, MHeroState> = mutableMapOf(),
    @all:JsonProperty
    val card: MutableMap<String, MCardState> = mutableMapOf(),
)
