package org.houseofcards.game.model

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable

@JsonSerializable
class MLocale(
    @all:JsonProperty
    val id: String,
    @all:JsonProperty
    val label: String,
    @all:JsonProperty
    val country: String,
    @all:JsonProperty
    val values: Map<String, String> = emptyMap(),
)
