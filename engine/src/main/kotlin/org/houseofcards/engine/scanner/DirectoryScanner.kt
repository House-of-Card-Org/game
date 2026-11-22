package org.houseofcards.engine.scanner

import java.io.File

class DirectoryScanner(private val path: File) : ClassPathScanner {

    override fun scan(): Sequence<String> {
        if (!path.exists()) {
            return emptySequence()
        }

        return path
            .walk()
            .filterNot(File::isDirectory)
            .map { it.relativeTo(path).path }
    }
}
