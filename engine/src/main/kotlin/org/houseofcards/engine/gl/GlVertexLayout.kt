package org.houseofcards.engine.gl

data class GlVertexLayout(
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

        fun build(): GlVertexLayout {
            return GlVertexLayout(stride, attributes)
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

fun layout(stride: Int, vararg attributes: GlVertexLayout.Attribute): GlVertexLayout {
    return GlVertexLayout(stride, attributes.asList())
}

fun layout(stride: Int, block: GlVertexLayout.Builder.() -> Unit): GlVertexLayout {
    return GlVertexLayout.Builder(stride).apply(block).build()
}
