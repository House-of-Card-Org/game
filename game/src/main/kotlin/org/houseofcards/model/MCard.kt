package org.houseofcards.model

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

@JsonSerializable
class MCard(
    @all:JsonProperty
    val id: String,
    /**
     * controls the amount of damage this card deals, range [0,1]
     */
    @all:JsonProperty
    val level: Float = 1.0f,
    /**
     * list of options
     */
    @all:JsonProperty
    val options: List<MCardOption> = emptyList(),
)
