package org.houseofcards.engine.plugin

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

@JsonSerializable
class PluginDescriptor(
    @all:JsonProperty
    val entry: String? = null,
    @all:JsonProperty
    val resources: List<String> = emptyList(),
)
