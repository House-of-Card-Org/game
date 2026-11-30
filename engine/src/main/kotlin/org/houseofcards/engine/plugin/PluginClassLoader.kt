package org.houseofcards.engine.plugin

import java.io.InputStream
import java.util.zip.ZipFile

class PluginClassLoader(
    private val zip: ZipFile,
    parent: ClassLoader,
) : ClassLoader(parent), AutoCloseable {

    override fun findClass(name: String): Class<*> {
        val entryName = "classes/${name.replace('.', '/')}.class"

        val entry = zip.getEntry(entryName)
            ?: throw ClassNotFoundException(name)

        val stream = zip.getInputStream(entry)
            ?: throw ClassNotFoundException(name)

        val bytecode = stream.use(InputStream::readBytes)

        return defineClass(name, bytecode, 0, bytecode.size)
    }

    override fun close() {
        zip.close()
    }
}
