package org.houseofcards.core.resource

import org.houseofcards.core.JsonProperty
import org.houseofcards.core.JsonSerializable
import org.houseofcards.core.fromJson
import org.houseofcards.core.parseJson

data class PipelineResource(
    override val loader: ClassLoader,
    override val name: String,
) : Resource {
    companion object {
        const val PREFIX = "pipeline"
    }

    override val key: String = name
        .replace('/', '.')
        .substringAfter("$PREFIX.")
        .substringBeforeLast('.')

    enum class DescriptorType {
        FLOAT,
        FLOAT4,
        FLOAT4X4,
        SAMPLER,
    }

    @JsonSerializable
    data class AttributeDescriptor(
        @all:JsonProperty
        val name: String,
        @all:JsonProperty
        val size: Int,
        @all:JsonProperty
        val type: DescriptorType,
    )

    @JsonSerializable
    data class UniformDescriptor(
        @all:JsonProperty
        val name: String,
        @all:JsonProperty
        val type: DescriptorType,
        @all:JsonProperty
        val use: String,
    )

    @JsonSerializable
    data class BindingDescriptor(
        @all:JsonProperty
        val name: String,
        @all:JsonProperty
        val type: DescriptorType,
        @all:JsonProperty
        val binding: Int,
        @all:JsonProperty
        val use: String,
    )

    @JsonSerializable
    data class Descriptor(
        @all:JsonProperty
        val stages: List<String>,
        @all:JsonProperty
        val layout: List<AttributeDescriptor>,
        @all:JsonProperty
        val uniform: Map<String, UniformDescriptor>,
        @all:JsonProperty
        val binding: List<BindingDescriptor>,
    )

    fun descriptor(): Descriptor {
        val json = open { parseJson(it.bufferedReader().readText()) }

        return json.fromJson<Descriptor>()
    }

    fun <T> descriptor(block: (Descriptor) -> T): T = descriptor().let(block)

    override fun close() = Unit
}
