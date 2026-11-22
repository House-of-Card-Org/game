package org.houseofcards.engine.scanner

class Scanner : Iterable<String> {

    override fun iterator(): Iterator<String> {
        return ClassPathScannerFactory.scanners.flatMap(ClassPathScanner::scan).iterator()
    }
}
