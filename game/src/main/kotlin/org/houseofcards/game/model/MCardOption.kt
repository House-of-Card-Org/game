package org.houseofcards.game.model

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable

@JsonSerializable
class MCardOption(
    @all:JsonProperty
    val id: String,
    @all:JsonProperty
    val correct: Boolean,
    /**
     * weight of the option in the resulting damage counter
     */
    @all:JsonProperty
    val weight: Float = 1.0f,
)
