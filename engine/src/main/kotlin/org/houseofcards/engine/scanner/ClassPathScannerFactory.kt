package org.houseofcards.engine.scanner

object ClassPathScannerFactory {

    val scanners: List<ClassPathScanner>
        get() = ClassPath.entries.mapNotNull {
            when {
                it.isDirectory -> DirectoryScanner(it)
                it.isFile && it.extension == "jar" -> JarScanner(it)
                else -> null
            }
        }
}
