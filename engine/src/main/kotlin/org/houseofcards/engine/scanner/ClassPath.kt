package org.houseofcards.engine.scanner

import java.io.File

object ClassPath {

    val entries: List<File>
        get() {
            return System
                .getProperty("java.class.path")
                .split(File.pathSeparatorChar)
                .map(::File)
                .filter(File::exists)
        }
}
