package org.houseofcards.engine.resource

import java.io.InputStream

sealed interface Resource {

    companion object {
        fun from(name: String): Resource = when {
            name.startsWith("${AudioResource.PREFIX}/") -> AudioResource(name)
            name.startsWith("${DataResource.PREFIX}/") -> DataResource(name)
            name.startsWith("${DrawableResource.PREFIX}/") -> DrawableResource(name)
            name.startsWith("${FontResource.PREFIX}/") -> FontResource(name)
            name.startsWith("${LocaleResource.PREFIX}/") -> LocaleResource(name)
            name.startsWith("${ObjectResource.PREFIX}/") -> ObjectResource(name)
            name.startsWith("${PipelineResource.PREFIX}/") -> PipelineResource(name)
            name.startsWith("${ShaderResource.PREFIX}/") -> ShaderResource(name)
            else -> error("invalid resource name '$name'")
        }
    }

    val key: String
    val name: String

    fun <T> open(block: (InputStream) -> T): T =
        (Thread.currentThread().contextClassLoader.getResourceAsStream(name)
            ?: error("failed to open resource $name")).use(block)

}
