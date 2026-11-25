package org.houseofcards.model

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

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
