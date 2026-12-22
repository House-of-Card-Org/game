package org.houseofcards.engine.plugin

import org.houseofcards.engine.JsonProperty
import org.houseofcards.engine.JsonSerializable

@JsonSerializable
class PluginDescriptor(
    @all:JsonProperty
    val id: String,
    @all:JsonProperty
    val name: String,
    @all:JsonProperty
    val version: String,
    @all:JsonProperty
    val entry: String? = null,
) {

    override fun toString(): String = "$id [ '$name', '$version' ]"
}
