package org.houseofcards.core.plugin

abstract class PluginClassLoader(parent: ClassLoader) : ClassLoader(parent), AutoCloseable {

    abstract val entries: Sequence<String>
}
