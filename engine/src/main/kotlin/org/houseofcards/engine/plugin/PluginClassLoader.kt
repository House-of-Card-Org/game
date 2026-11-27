package org.houseofcards.engine.plugin

import java.io.InputStream
import java.util.zip.ZipFile

class PluginClassLoader(
    private val zip: ZipFile,
    parent: ClassLoader,
) : ClassLoader(parent), AutoCloseable {

    override fun findClass(name: String): Class<*> {
        val entryName = name.replace('.', '/') + ".class"

        val entry = zip.getEntry(entryName)
            ?: throw ClassNotFoundException(name)

        val bytecode = zip.getInputStream(entry).use(InputStream::readBytes)

        return defineClass(name, bytecode, 0, bytecode.size)
    }

    override fun close() {
        zip.close()
    }
}
