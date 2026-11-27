package org.houseofcards.engine.ui

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Layout
import org.houseofcards.engine.Layout.resolveSize
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState
import org.joml.Vector2f

operator fun Vector2f.set(component: Int, value: Float) {
    setComponent(component, value)
}

class UiFlexLayout(override val entity: EntityId) : UiLayout {

    override var width: UiDimension = UiDimension.Auto
    override var height: UiDimension = UiDimension.Auto

    override var minWidth: UiDimension = UiDimension.Auto
    override var minHeight: UiDimension = UiDimension.Auto

    override var maxWidth: UiDimension = UiDimension.Fill
    override var maxHeight: UiDimension = UiDimension.Fill

    override var padding: UiInset = UiInset()

    var direction: UiDirection = UiDirection.HORIZONTAL
    var gap: Float = 0.0f

    var align: UiAlign = UiAlign.START
    var justify: UiAlign = UiAlign.START

    override val desiredSize = listOf(this, "desiredSize")
    override val position = listOf(this, "position")
    override val size = listOf(this, "size")

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun measure(
        layouts: List<UiLayout>,
        available: Vector2f,
    ): Vector2f {
        val (c0, c1) = when (direction) {
            UiDirection.HORIZONTAL -> 0 to 1
            UiDirection.VERTICAL -> 1 to 0
        }

        val size = Vector2f()

        for (layout in layouts) {
            val desiredSize = layout.getDesiredSize()

            size[c0] += desiredSize[c0]
            size[c1] = maxOf(size[c1], desiredSize[c1])
        }

        size[c0] += gap * (layouts.size - 1).coerceAtLeast(0)

        return size
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    override fun arrange(
        layouts: List<UiLayout>,
        innerPosition: Vector2f,
        innerAvailable: Vector2f,
    ) {
        if (layouts.isEmpty()) return

        when (direction) {
            UiDirection.HORIZONTAL -> arrangeHorizontal(
                layouts,
                innerPosition,
                innerAvailable,
                gap,
                justify,
                align,
            )

            UiDirection.VERTICAL -> arrangeVertical(
                layouts,
                innerPosition,
                innerAvailable,
                gap,
                justify,
                align,
            )
        }
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun arrangeHorizontal(
        layouts: List<UiLayout>,
        innerPosition: Vector2f,
        innerAvailable: Vector2f,
        gap: Float,
        justify: UiAlign,
        align: UiAlign,
    ) {
        val totalGap = gap * (layouts.size - 1)

        val fixedWidth = layouts.map { layout ->
            when (val width = layout.width) {
                UiDimension.Fill -> 0.0f
                else -> resolveSize(
                    width,
                    layout.minWidth,
                    layout.maxWidth,
                    layout.getDesiredSize().x,
                    innerAvailable.x,
                )
            }
        }.sum()

        val fillCount = layouts.count { layout -> layout.width == UiDimension.Fill }

        val remaining = (innerAvailable.x - fixedWidth - totalGap)
            .coerceAtLeast(0.0f)

        val fillWidth =
            if (fillCount > 0)
                remaining / fillCount
            else 0.0f

        val widths = layouts.map { layout ->
            resolveSize(
                when (val width = layout.width) {
                    UiDimension.Fill -> UiDimension.Fixed(fillWidth)
                    else -> width
                },
                layout.minWidth,
                layout.maxWidth,
                layout.getDesiredSize().x,
                innerAvailable.x,
            )
        }

        val occupiedWidth = widths.sum() + totalGap
        val freeSpace = (innerAvailable.x - occupiedWidth).coerceAtLeast(0.0f)

        val (offset, spacing) = when (justify) {
            UiAlign.START -> 0.0f to gap
            UiAlign.CENTER -> (freeSpace / 2.0f) to gap
            UiAlign.END -> freeSpace to gap
            UiAlign.SPACE_BETWEEN -> 0.0f to when (layouts.size) {
                1 -> gap
                else -> gap + freeSpace / (layouts.size - 1)
            }
        }

        var xOffset = offset

        for (i in layouts.indices) {
            val layout = layouts[i]
            val width = widths[i]

            val height = resolveSize(
                layout.height,
                layout.minHeight,
                layout.maxHeight,
                layout.getDesiredSize().y,
                innerAvailable.y,
            )

            val yOffset = when (align) {
                UiAlign.START, UiAlign.SPACE_BETWEEN -> 0.0f
                UiAlign.CENTER -> (innerAvailable.y - height) / 2.0f
                UiAlign.END -> innerAvailable.y - height
            }

            Layout.arrange(
                layout.entity,
                Vector2f(innerPosition.x + xOffset, innerPosition.y + yOffset),
                Vector2f(width, height),
            )

            xOffset += width + spacing
        }
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun arrangeVertical(
        layouts: List<UiLayout>,
        innerPosition: Vector2f,
        innerAvailable: Vector2f,
        gap: Float,
        justify: UiAlign,
        align: UiAlign,
    ) {
        val totalGap = gap * (layouts.size - 1)

        val fixedHeight = layouts.map { layout ->
            when (val height = layout.height) {
                UiDimension.Fill -> 0.0f
                else -> resolveSize(
                    height,
                    layout.minHeight,
                    layout.maxHeight,
                    layout.getDesiredSize().y,
                    innerAvailable.y,
                )
            }
        }.sum()

        val fillCount = layouts.count { layout -> layout.height == UiDimension.Fill }

        val remaining = (innerAvailable.y - fixedHeight - totalGap)
            .coerceAtLeast(0.0f)

        val fillHeight =
            if (fillCount > 0)
                remaining / fillCount
            else 0.0f

        val heights = layouts.map { layout ->
            resolveSize(
                when (val height = layout.height) {
                    UiDimension.Fill -> UiDimension.Fixed(fillHeight)
                    else -> height
                },
                layout.minHeight,
                layout.maxHeight,
                layout.getDesiredSize().y,
                innerAvailable.y,
            )
        }

        val occupiedHeight = heights.sum() + totalGap
        val freeSpace = (innerAvailable.y - occupiedHeight).coerceAtLeast(0.0f)

        val (offset, spacing) = when (justify) {
            UiAlign.START -> 0.0f to gap
            UiAlign.CENTER -> (freeSpace / 2.0f) to gap
            UiAlign.END -> freeSpace to gap
            UiAlign.SPACE_BETWEEN -> 0.0f to when (layouts.size) {
                1 -> gap
                else -> gap + freeSpace / (layouts.size - 1)
            }
        }

        var yOffset = offset

        for (i in layouts.indices) {
            val layout = layouts[i]
            val height = heights[i]

            val width = resolveSize(
                layout.width,
                layout.minWidth,
                layout.maxWidth,
                layout.getDesiredSize().x,
                innerAvailable.x,
            )

            val xOffset = when (align) {
                UiAlign.START, UiAlign.SPACE_BETWEEN -> 0.0f
                UiAlign.CENTER -> (innerAvailable.x - width) / 2.0f
                UiAlign.END -> innerAvailable.x - width
            }

            Layout.arrange(
                layout.entity,
                Vector2f(innerPosition.x + xOffset, innerPosition.y + yOffset),
                Vector2f(width, height),
            )

            yOffset += height + spacing
        }
    }
}
