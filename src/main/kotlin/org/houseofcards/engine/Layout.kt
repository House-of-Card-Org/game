package org.houseofcards.engine

import org.houseofcards.engine.gl.GlVertexArray

data class Layout(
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
}

fun layout(stride: Int, vararg attributes: Layout.Attribute): Layout {
    return Layout(stride, attributes.asList())
}
