package org.houseofcards.core

interface Plugin {

    context(engine: Engine)
    fun entry()

    context(engine: Engine)
    fun close()
}
