package org.houseofcards.core.scanner

interface ClassPathScanner {

    fun scan(): Sequence<String>
}
