package org.houseofcards.game.model

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable

@JsonSerializable
class MHero(
    @all:JsonProperty
    val id: String,
    @all:JsonProperty
    val cards: List<MCard> = emptyList(),
)
