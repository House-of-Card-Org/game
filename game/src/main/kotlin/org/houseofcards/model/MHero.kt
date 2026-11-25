package org.houseofcards.model

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

@JsonSerializable
class MHero(
    @all:JsonProperty
    val id: String,
    @all:JsonProperty
    val cards: List<MCard> = emptyList(),
)
