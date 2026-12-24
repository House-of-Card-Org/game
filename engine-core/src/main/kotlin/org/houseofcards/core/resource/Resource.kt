package org.houseofcards.core.resource

import java.io.InputStream

sealed interface Resource : AutoCloseable {

    companion object {
        fun fromOrNull(loader: ClassLoader, name: String): Resource? = when {
            !name.endsWith(".json") -> null
            name.startsWith("${AudioResource.PREFIX}/") -> AudioResource(loader, name)
            name.startsWith("${DataResource.PREFIX}/") -> DataResource(loader, name)
            name.startsWith("${DrawableResource.PREFIX}/") -> DrawableResource(loader, name)
            name.startsWith("${FontResource.PREFIX}/") -> FontResource(loader, name)
            name.startsWith("${LocaleResource.PREFIX}/") -> LocaleResource(loader, name)
            name.startsWith("${ObjectResource.PREFIX}/") -> ObjectResource(loader, name)
            name.startsWith("${PipelineResource.PREFIX}/") -> PipelineResource(loader, name)
            name.startsWith("${ShaderResource.PREFIX}/") -> ShaderResource(loader, name)
            else -> null
        }

        fun from(loader: ClassLoader, name: String): Resource =
            fromOrNull(loader, name) ?: error("invalid resource name '$name'")
    }

    val loader: ClassLoader

    val key: String
    val name: String

    fun <T> open(block: (InputStream) -> T): T =
        (loader.getResourceAsStream(name) ?: error("failed to open resource $name")).use(block)
}
