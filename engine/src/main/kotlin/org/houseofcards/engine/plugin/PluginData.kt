package org.houseofcards.engine.plugin

class PluginData(
    val descriptor: PluginDescriptor,
    val loader: PluginClassLoader,
) : AutoCloseable {

    override fun close() {
        loader.close()
    }

    override fun toString(): String = "$descriptor (from $loader)"
}
