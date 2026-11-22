package org.houseofcards.engine.scanner

interface ClassPathScanner {

    fun scan(): Sequence<String>
}
