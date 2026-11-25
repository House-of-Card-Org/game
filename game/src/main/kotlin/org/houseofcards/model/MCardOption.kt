package org.houseofcards.model

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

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
