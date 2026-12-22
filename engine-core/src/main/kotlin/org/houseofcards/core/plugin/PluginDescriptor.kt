package org.houseofcards.core.plugin

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable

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
