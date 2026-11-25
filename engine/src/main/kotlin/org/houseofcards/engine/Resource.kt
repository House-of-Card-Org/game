package org.houseofcards.engine

import java.io.InputStream

@JsonSerializable
class Resource(
    @all:JsonProperty
    val name: String,
) {

    fun open(): InputStream =
        Thread.currentThread().contextClassLoader.getResourceAsStream(name)
            ?: error("failed to open resource $name")
}
