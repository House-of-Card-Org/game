package org.houseofcards.engine

import org.houseofcards.engine.gl.GlVertexArray

data class VertexLayout(
    val stride: Int,
    val attributes: List<Attribute>,
) {
    data class Attribute(
        val binding: Int,
        val size: Int,
        val type: GlVertexArray.Type,
        val normalized: Boolean,
        val offset: Int,
    )

    class Builder(val stride: Int) {

        private val attributes = mutableListOf<Attribute>()

        fun build(): VertexLayout {
            return VertexLayout(stride, attributes)
        }

        fun attribute(
            binding: Int = 0,
            size: Int,
            type: GlVertexArray.Type,
            normalized: Boolean = false,
            offset: Int,
        ) {
            attributes.add(
                Attribute(
                    binding,
                    size,
                    type,
                    normalized,
                    offset,
                ),
            )
        }
    }
}

fun layout(stride: Int, vararg attributes: VertexLayout.Attribute): VertexLayout {
    return VertexLayout(stride, attributes.asList())
}

fun layout(stride: Int, block: VertexLayout.Builder.() -> Unit): VertexLayout {
    return VertexLayout.Builder(stride).apply(block).build()
}
