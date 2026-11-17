package org.houseofcards.engine

import java.io.InputStream

@JsonSerializable
class Resource(
    @all:JsonProperty
    val name: String,
) {

    fun load(): InputStream =
        Thread.currentThread().contextClassLoader.getResourceAsStream(name)
            ?: error("failed to load resource $name")
}
