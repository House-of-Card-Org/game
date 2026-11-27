package org.houseofcards.engine.ui

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Layout
import org.houseofcards.engine.Layout.resolveGridColumns
import org.houseofcards.engine.Layout.resolveSize
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState
import org.joml.Vector2f
import org.joml.minus

class UiGridLayout(override val entity: EntityId) : UiLayout {

    override var width: UiDimension = UiDimension.Auto
    override var height: UiDimension = UiDimension.Auto

    override var minWidth: UiDimension = UiDimension.Auto
    override var minHeight: UiDimension = UiDimension.Auto

    override var maxWidth: UiDimension = UiDimension.Fill
    override var maxHeight: UiDimension = UiDimension.Fill

    override var padding: UiInset = UiInset()

    lateinit var columns: UiGridColumns
    val gap: Vector2f = Vector2f()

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
        val columns = Layout.resolveGridColumns(
            available,
            columns,
            gap,
        )
        require(columns > 0)

        val rows = (layouts.size + columns - 1) / columns

        val columnSize = FloatArray(columns)
        val rowSize = FloatArray(rows)

        for ((index, layout) in layouts.withIndex()) {
            val column = index % columns
            val row = index / columns

            val desiredSize = layout.getDesiredSize()

            columnSize[column] = maxOf(columnSize[column], desiredSize.x)
            rowSize[row] = maxOf(rowSize[row], desiredSize.y)
        }

        return Vector2f(
            columnSize.sum() + gap.x * (columns - 1),
            rowSize.sum() + gap.y * (rows - 1),
        )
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

        val cols = resolveGridColumns(
            innerAvailable,
            columns,
            gap,
        )
        require(cols > 0)

        val rows = (layouts.size + cols - 1) / cols

        val columnSize = FloatArray(cols)
        val rowSize = FloatArray(rows)

        for ((index, layout) in layouts.withIndex()) {
            val column = index % cols
            val row = index / cols

            val desiredSize = layout.getDesiredSize()

            columnSize[column] = maxOf(columnSize[column], desiredSize.x)
            rowSize[row] = maxOf(rowSize[row], desiredSize.y)
        }

        val totalGap = Vector2f(
            gap.x * (cols - 1),
            gap.y * (rows - 1),
        )

        val intrinsicSize = Vector2f(
            columnSize.sum() + totalGap.x,
            rowSize.sum() + totalGap.y,
        )

        val remaining = (innerAvailable - intrinsicSize).max(Vector2f(0.0f))

        val extraColumnSize = remaining.x / cols
        val extraRowSize = remaining.y / rows

        when (val columns = columns) {
            is UiGridColumns.Fixed -> {
                for (column in columnSize.indices) {
                    columnSize[column] += extraColumnSize
                }
            }

            is UiGridColumns.Adaptive -> {
                val width = ((innerAvailable.x - gap.x * (columnSize.size - 1)) / columnSize.size)
                    .coerceIn(columns.minWidth, columns.maxWidth)

                columnSize.fill(width)
            }
        }

        for (row in rowSize.indices) {
            rowSize[row] += extraRowSize
        }

        val gridSize = Vector2f(
            columnSize.sum() + totalGap.x,
            rowSize.sum() + totalGap.y,
        )

        val free = (innerAvailable - gridSize).max(Vector2f(0.0f))

        val (horizontalOffset, horizontalSpacing) = when (justify) {
            UiAlign.START -> 0.0f to gap.x
            UiAlign.CENTER -> free.x / 2.0f to gap.x
            UiAlign.END -> free.x to gap.x
            UiAlign.SPACE_BETWEEN -> 0.0f to when (cols) {
                1 -> gap.x
                else -> gap.x + free.x / (cols - 1)
            }
        }

        val (verticalOffset, verticalSpacing) = when (align) {
            UiAlign.START -> 0.0f to gap.y
            UiAlign.CENTER -> free.y / 2.0f to gap.y
            UiAlign.END -> free.y to gap.y
            UiAlign.SPACE_BETWEEN -> 0.0f to when (rows) {
                1 -> gap.y
                else -> gap.y + free.y / (rows - 1)
            }
        }

        val columnPosition = FloatArray(cols)

        var x = innerPosition.x + horizontalOffset
        for (column in 0 until cols) {
            columnPosition[column] = x
            x += columnSize[column] + horizontalSpacing
        }

        val rowPosition = FloatArray(rows)

        var y = innerPosition.y + verticalOffset
        for (row in 0 until rows) {
            rowPosition[row] = y
            y += rowSize[row] + verticalSpacing
        }

        for ((index, layout) in layouts.withIndex()) {
            val column = index % cols
            val row = index / cols

            val cell = Vector2f(
                columnSize[column],
                rowSize[row],
            )

            val desiredSize = layout.getDesiredSize()

            val width = resolveSize(
                layout.width,
                layout.minWidth,
                layout.maxWidth,
                desiredSize.x,
                cell.x,
            )

            val height = resolveSize(
                layout.height,
                layout.minHeight,
                layout.maxHeight,
                desiredSize.y,
                cell.y,
            )

            Layout.arrange(
                layout.entity,
                Vector2f(
                    columnPosition[column],
                    rowPosition[row],
                ),
                Vector2f(
                    width,
                    height,
                ),
            )
        }
    }
}
