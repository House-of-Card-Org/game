package org.houseofcards.core.plugin

import java.io.InputStream
import java.net.URL
import java.nio.file.Path
import java.util.*
import kotlin.io.path.*

class PluginDirectoryClassLoader(
    private val path: Path,
    parent: ClassLoader,
) : PluginClassLoader(parent) {

    override val entries: Sequence<String>
        get() = path
            .walk()
            .map { it.relativeTo(path).pathString }

    override fun findResource(name: String): URL? {
        val entry = path / name
        if (entry.notExists()) {
            return null
        }

        return entry.toUri().toURL()
    }

    override fun findResources(name: String): Enumeration<URL> {
        val resource = findResource(name)
            ?: return object : Enumeration<URL> {
                override fun hasMoreElements(): Boolean = false
                override fun nextElement(): URL = error("no more elements")
            }

        return object : Enumeration<URL> {
            var consumed = false

            override fun hasMoreElements(): Boolean = !consumed
            override fun nextElement(): URL = when {
                consumed -> error("no more elements")
                else -> resource
            }
        }
    }

    override fun findClass(name: String): Class<*> {
        val entryName = "${name.replace('.', '/')}.class"

        val entry = path / entryName
        if (entry.notExists()) {
            throw ClassNotFoundException(name)
        }

        val stream = entry.inputStream()

        val bytecode = stream.use(InputStream::readBytes)

        return defineClass(name, bytecode, 0, bytecode.size)
    }

    override fun close() {
    }

    override fun toString(): String = path.absolutePathString()
}
