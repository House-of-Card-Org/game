package org.houseofcards.core.plugin

import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.net.URL
import java.nio.file.Path
import java.util.*
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import kotlin.io.path.absolutePathString

class PluginZipFileClassLoader(
    private val path: Path,
    private val zip: ZipFile,
    parent: ClassLoader,
) : PluginClassLoader(parent) {

    override val entries: Sequence<String>
        get() = zip
            .entries()
            .asSequence()
            .map(ZipEntry::getName)

    override fun findResource(name: String): URL? {
        val entry = zip.getEntry(name)
            ?: return null

        return URI.create("jar:file:${path.absolutePathString()}!/${entry.name}").toURL()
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

        val entry = zip.getEntry(entryName)
            ?: throw ClassNotFoundException(name)

        val stream = zip.getInputStream(entry)
            ?: throw IOException("failed to open input stream for entry $entryName")

        val bytecode = stream.use(InputStream::readBytes)

        return defineClass(name, bytecode, 0, bytecode.size)
    }

    override fun close() {
        zip.close()
    }

    override fun toString(): String = path.absolutePathString()
}
