package org.houseofcards.engine

interface Plugin : AutoCloseable {

    fun entry(engine: Engine)
}
