package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.joml.*
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL11.*
import org.lwjgl.system.MemoryUtil.NULL
import kotlin.math.ceil
import kotlin.math.floor

private data class UiClip(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun contains(point: Vector2f): Boolean =
        point.x in left..<right && point.y in top..<bottom

    fun intersect(other: UiClip): UiClip =
        UiClip(
            left = maxOf(left, other.left),
            top = maxOf(top, other.top),
            right = minOf(right, other.right),
            bottom = minOf(bottom, other.bottom),
        )

    fun isEmpty(): Boolean {
        return right <= left || bottom <= top
    }

    companion object {
        fun viewport(size: Vector2i) =
            UiClip(0.0f, 0.0f, size.x.toFloat(), size.y.toFloat())

        context(state: SceneState)
        fun content(layout: UiLayout): UiClip {
            val position = layout.getPosition()
            val size = layout.getSize()

            return UiClip(
                left = position.x,
                top = position.y,
                right = position.x + size.x,
                bottom = position.y + size.y,
            )
        }

        context(state: SceneState)
        fun children(layout: UiLayout): UiClip {
            val padding = layout.padding

            val position = layout.getPosition()
            val size = layout.getSize()

            return UiClip(
                left = position.x + padding.left,
                top = position.y + padding.top,
                right = position.x + size.x - padding.right,
                bottom = position.y + size.y - padding.bottom,
            )
        }
    }
}

private data class UiScrollIndicator(
    val position: Vector2f,
    val size: Vector2f,
    val trackPosition: Vector2f,
    val trackSize: Vector2f,
) {
    fun draw(
        engine: Engine,
        color: Vector4f,
        background: Vector4f,
    ) {
        engine.program.flat.bind { program ->
            program.uniform(
                "u_projection",
                false,
                engine.window.viewportProjection,
            )

            engine.mesh.plane.bind { _, mesh ->
                program.uniform(
                    "u_model",
                    false,
                    Matrix4f()
                        .translate(
                            trackPosition.x,
                            trackPosition.y,
                            0.0f,
                        )
                        .scale(
                            trackSize.x,
                            trackSize.y,
                            1.0f,
                        ),
                )

                program.uniform("u_bound", 0)
                program.uniform("u_color", background)

                glDrawElements(
                    GL_TRIANGLES,
                    mesh.count,
                    GL_UNSIGNED_INT,
                    NULL,
                )

                program.uniform(
                    "u_model",
                    false,
                    Matrix4f()
                        .translate(
                            position.x,
                            position.y,
                            0.0f,
                        )
                        .scale(
                            size.x,
                            size.y,
                            1.0f,
                        ),
                )

                program.uniform("u_bound", 0)
                program.uniform("u_color", color)

                glDrawElements(
                    GL_TRIANGLES,
                    mesh.count,
                    GL_UNSIGNED_INT,
                    NULL,
                )
            }
        }
    }
}

private enum class Interaction {
    None,
    Weak,
    Strong,
}

object Layout {

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun layout() {
        val origin = Vector2f(0.0f, 0.0f)
        val viewport = Vector2f(engine.window.viewport)

        val roots = data.with(UiRoot::class)

        for (id in roots) {
            measure(
                viewport,
                id,
            )

            arrange(
                id,
                origin,
                viewport,
            )
        }
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun interact(
        location: Vector2f,
        button: Int = -1,
        action: Int = -1,
    ): Boolean {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = data.with(UiRoot::class)

        for (id in roots.asReversed()) {
            val interaction = interact(
                clip,
                location,
                button,
                action,
                id,
            )
            return when (interaction) {
                Interaction.None -> continue
                Interaction.Weak -> false
                Interaction.Strong -> true
            }
        }

        return false
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun scroll(
        location: Vector2f,
        delta: Vector2f,
    ): Boolean {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = data.with(UiRoot::class)

        for (id in roots.asReversed()) {
            val interaction = scroll(
                clip,
                location,
                delta,
                id,
            )
            return when (interaction) {
                Interaction.None -> continue
                Interaction.Weak -> false
                Interaction.Strong -> true
            }
        }

        return false
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun draw() {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = data.with(UiRoot::class)

        for (id in roots) {
            draw(
                clip,
                id,
            )
        }

        glDisable(GL_SCISSOR_TEST)
    }

    context(state: SceneState)
    private fun touching(
        layout: UiLayout,
        location: Vector2f,
    ): Boolean {
        return location.x in layout.getHorizontal()
                && location.y in layout.getVertical()
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun measure(
        available: Vector2f,
        id: EntityId,
    ) {
        if (!state.enable(id)) return

        val layout = data.component<UiLayout>(id) ?: return

        val minX = resolveMinimum(layout.minWidth, available.x)
        val minY = resolveMinimum(layout.minHeight, available.y)

        val maxX = resolveMaximum(layout.maxWidth, available.x)
        val maxY = resolveMaximum(layout.maxHeight, available.y)

        val innerAvailable = Vector2f(
            (available.x - layout.padding.horizontal)
                .coerceAtLeast(minX)
                .coerceAtMost(maxX),
            (available.y - layout.padding.vertical)
                .coerceAtLeast(minY)
                .coerceAtMost(maxY),
        )

        val contentAvailable = when (layout) {
            is UiScrollLayout -> when (layout.direction) {
                UiDirection.Horizontal -> Vector2f(Float.POSITIVE_INFINITY, innerAvailable.y)
                UiDirection.Vertical -> Vector2f(innerAvailable.x, Float.POSITIVE_INFINITY)
            }

            else -> innerAvailable
        }

        val content = measureContent(
            data.components(id),
            UiConstraints(
                maxWidth = contentAvailable.x,
                maxHeight = contentAvailable.y,
            ),
        )

        for (entity in data.children(id)) {
            measure(
                contentAvailable,
                entity,
            )
        }

        val layouts =
            data.children(id)
                .filter { state.enable(it) }
                .mapNotNull { data.component<UiLayout>(it) }

        val bounds = when (layout) {
            is UiFlexLayout -> when (layout.direction) {
                UiDirection.Horizontal -> measureHorizontal(
                    layouts,
                    layout.gap,
                )

                UiDirection.Vertical -> measureVertical(
                    layouts,
                    layout.gap,
                )
            }

            is UiGridLayout -> measureGrid(
                layouts,
                layout.columns,
                layout.gap,
                contentAvailable,
            )

            is UiScrollLayout -> measureScroll(
                layouts,
            )
        }

        layout.getDesiredSize().set(
            (maxOf(content.x, bounds.x) + layout.padding.horizontal)
                .coerceAtLeast(minX)
                .coerceAtMost(maxX),
            (maxOf(content.y, bounds.y) + layout.padding.vertical)
                .coerceAtLeast(minY)
                .coerceAtMost(maxY),
        )
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun measureContent(
        components: List<Component>,
        constraints: UiConstraints,
    ): Vector2f {
        val size = Vector2f()

        for (component in components) {
            if (component !is UiDrawable) continue

            val measured = component.measure(constraints)

            size.x = maxOf(size.x, measured.width)
            size.y = maxOf(size.y, measured.height)
        }

        return size
    }

    context(state: SceneState)
    private fun measureHorizontal(
        layouts: List<UiLayout>,
        gap: Float,
    ): Vector2f {
        val size = Vector2f()

        for (layout in layouts) {
            val desiredSize = layout.getDesiredSize()

            size.x += desiredSize.x
            size.y = maxOf(size.y, desiredSize.y)
        }

        size.x += gap * (layouts.size - 1).coerceAtLeast(0)

        return size
    }

    context(state: SceneState)
    private fun measureVertical(
        layouts: List<UiLayout>,
        gap: Float,
    ): Vector2f {
        val size = Vector2f()

        for (layout in layouts) {
            val desiredSize = layout.getDesiredSize()

            size.x = maxOf(size.x, desiredSize.x)
            size.y += desiredSize.y
        }

        size.y += gap * (layouts.size - 1).coerceAtLeast(0)

        return size
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun measureGrid(
        layouts: List<UiLayout>,
        columns: UiGridColumns,
        gap: Vector2f,
        available: Vector2f,
    ): Vector2f {
        val columns = resolveGridColumns(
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

    context(state: SceneState)
    private fun measureScroll(
        layouts: List<UiLayout>,
    ): Vector2f {
        require(layouts.size == 1) { "scroll layout only allows for a single child layout" }

        val layout = layouts.first()

        return layout.getDesiredSize()
    }

    private fun resolveDimension(
        dimension: UiDimension,
        desired: Float,
        available: Float,
    ): Float {
        return when (dimension) {
            UiDimension.Auto -> desired
            UiDimension.Fill -> available
            is UiDimension.Fixed -> dimension.size
            is UiDimension.Ratio -> dimension.ratio * available
        }.coerceIn(0.0f, available)
    }

    private fun resolveMinimum(
        dimension: UiDimension,
        available: Float,
    ): Float {
        return when (dimension) {
            UiDimension.Auto -> 0.0f
            UiDimension.Fill -> available
            is UiDimension.Fixed -> dimension.size
            is UiDimension.Ratio -> dimension.ratio * available
        }.coerceAtLeast(0.0f)
    }

    private fun resolveMaximum(
        dimension: UiDimension,
        available: Float,
    ): Float {
        return when (dimension) {
            UiDimension.Auto, UiDimension.Fill -> available
            is UiDimension.Fixed -> dimension.size
            is UiDimension.Ratio -> dimension.ratio * available
        }.coerceAtLeast(0.0f)
    }

    private fun resolveSize(
        dimension: UiDimension,
        minimum: UiDimension,
        maximum: UiDimension,
        desired: Float,
        available: Float,
    ): Float {
        val min = resolveMinimum(minimum, available)
        val max = resolveMaximum(maximum, available)

        return resolveDimension(
            dimension,
            desired,
            available,
        )
            .coerceAtLeast(min)
            .coerceAtMost(max)
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun arrange(
        id: EntityId,
        position: Vector2f,
        size: Vector2f,
    ) {
        if (!state.enable(id)) return

        val layout = data.component<UiLayout>(id) ?: return

        layout.getPosition().set(position)
        layout.getSize().set(size)

        val padding = layout.padding

        val innerPosition = Vector2f(
            position.x + padding.left,
            position.y + padding.top,
        )

        val innerAvailable = Vector2f(
            (size.x - padding.horizontal).coerceAtLeast(0.0f),
            (size.y - padding.vertical).coerceAtLeast(0.0f),
        )

        val layouts =
            data.children(id)
                .filter { state.enable(it) }
                .mapNotNull { data.component<UiLayout>(it) }

        when (layout) {
            is UiFlexLayout -> when (layout.direction) {
                UiDirection.Horizontal -> arrangeHorizontal(
                    layouts,
                    innerPosition,
                    innerAvailable,
                    layout.gap,
                    layout.justify,
                    layout.align,
                )

                UiDirection.Vertical -> arrangeVertical(
                    layouts,
                    innerPosition,
                    innerAvailable,
                    layout.gap,
                    layout.justify,
                    layout.align,
                )
            }

            is UiGridLayout -> arrangeGrid(
                layouts,
                innerPosition,
                innerAvailable,
                layout.columns,
                layout.gap,
                layout.justify,
                layout.align,
            )

            is UiScrollLayout -> {
                arrangeScroll(
                    layouts,
                    innerPosition,
                    innerAvailable,
                    layout.direction,
                    layout.getScroll(),
                    layout.getContentSize(),
                )

                layout.setScroll(layout.getScroll().coerceIn(0.0f, layout.getMaxScroll()))
            }
        }
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun arrangeHorizontal(
        layouts: List<UiLayout>,
        position: Vector2f,
        available: Vector2f,
        gap: Float,
        justify: UiAlign,
        align: UiAlign,
    ) {
        if (layouts.isEmpty()) return

        val totalGap = gap * (layouts.size - 1)

        val fixedWidth = layouts.map { layout ->
            when (val width = layout.width) {
                UiDimension.Fill -> 0.0f
                else -> resolveSize(
                    width,
                    layout.minWidth,
                    layout.maxWidth,
                    layout.getDesiredSize().x,
                    available.x,
                )
            }
        }.sum()

        val fillCount = layouts.count { layout -> layout.width == UiDimension.Fill }

        val remaining = (available.x - fixedWidth - totalGap)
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
                available.x,
            )
        }

        val occupiedWidth = widths.sum() + totalGap
        val freeSpace = (available.x - occupiedWidth).coerceAtLeast(0.0f)

        val (offset, spacing) = when (justify) {
            UiAlign.Start -> 0.0f to gap
            UiAlign.Center -> (freeSpace / 2.0f) to gap
            UiAlign.End -> freeSpace to gap
            UiAlign.SpaceBetween -> 0.0f to when (layouts.size) {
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
                available.y,
            )

            val yOffset = when (align) {
                UiAlign.Start, UiAlign.SpaceBetween -> 0.0f
                UiAlign.Center -> (available.y - height) / 2.0f
                UiAlign.End -> available.y - height
            }

            arrange(
                layout.entity,
                Vector2f(position.x + xOffset, position.y + yOffset),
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
        position: Vector2f,
        available: Vector2f,
        gap: Float,
        justify: UiAlign,
        align: UiAlign,
    ) {
        if (layouts.isEmpty()) return

        val totalGap = gap * (layouts.size - 1)

        val fixedHeight = layouts.map { layout ->
            when (val height = layout.height) {
                UiDimension.Fill -> 0.0f
                else -> resolveSize(
                    height,
                    layout.minHeight,
                    layout.maxHeight,
                    layout.getDesiredSize().y,
                    available.y,
                )
            }
        }.sum()

        val fillCount = layouts.count { layout -> layout.height == UiDimension.Fill }

        val remaining = (available.y - fixedHeight - totalGap)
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
                available.y,
            )
        }

        val occupiedHeight = heights.sum() + totalGap
        val freeSpace = (available.y - occupiedHeight).coerceAtLeast(0.0f)

        val (offset, spacing) = when (justify) {
            UiAlign.Start -> 0.0f to gap
            UiAlign.Center -> (freeSpace / 2.0f) to gap
            UiAlign.End -> freeSpace to gap
            UiAlign.SpaceBetween -> 0.0f to when (layouts.size) {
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
                available.x,
            )

            val xOffset = when (align) {
                UiAlign.Start, UiAlign.SpaceBetween -> 0.0f
                UiAlign.Center -> (available.x - width) / 2.0f
                UiAlign.End -> available.x - width
            }

            arrange(
                layout.entity,
                Vector2f(position.x + xOffset, position.y + yOffset),
                Vector2f(width, height),
            )

            yOffset += height + spacing
        }
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun resolveGridColumns(
        available: Vector2f,
        columns: UiGridColumns,
        gap: Vector2f,
    ): Int {
        return when (columns) {
            is UiGridColumns.Fixed -> columns.count()
            is UiGridColumns.Adaptive -> {
                require(columns.minWidth > 0.0f)
                require(columns.maxWidth >= columns.minWidth)

                val count = floor((available.x + gap.x) / (columns.minWidth + gap.x)).toInt()

                count.coerceAtLeast(1)
            }
        }
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun arrangeGrid(
        layouts: List<UiLayout>,
        position: Vector2f,
        available: Vector2f,
        gridColumns: UiGridColumns,
        gap: Vector2f,
        justify: UiAlign,
        align: UiAlign,
    ) {
        if (layouts.isEmpty()) return

        val columns = resolveGridColumns(
            available,
            gridColumns,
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

        val totalGap = Vector2f(
            gap.x * (columns - 1),
            gap.y * (rows - 1),
        )

        val intrinsicSize = Vector2f(
            columnSize.sum() + totalGap.x,
            rowSize.sum() + totalGap.y,
        )

        val remaining = (available - intrinsicSize).max(Vector2f(0.0f))

        val extraColumnSize = remaining.x / columns
        val extraRowSize = remaining.y / rows

        when (gridColumns) {
            is UiGridColumns.Fixed -> {
                for (column in columnSize.indices) {
                    columnSize[column] += extraColumnSize
                }
            }

            is UiGridColumns.Adaptive -> {
                val width = ((available.x - gap.x * (columnSize.size - 1)) / columnSize.size)
                    .coerceIn(gridColumns.minWidth, gridColumns.maxWidth)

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

        val free = (available - gridSize).max(Vector2f(0.0f))

        val (horizontalOffset, horizontalSpacing) = when (justify) {
            UiAlign.Start -> 0.0f to gap.x
            UiAlign.Center -> free.x / 2.0f to gap.x
            UiAlign.End -> free.x to gap.x
            UiAlign.SpaceBetween -> 0.0f to when (columns) {
                1 -> gap.x
                else -> gap.x + free.x / (columns - 1)
            }
        }

        val (verticalOffset, verticalSpacing) = when (align) {
            UiAlign.Start -> 0.0f to gap.y
            UiAlign.Center -> free.y / 2.0f to gap.y
            UiAlign.End -> free.y to gap.y
            UiAlign.SpaceBetween -> 0.0f to when (rows) {
                1 -> gap.y
                else -> gap.y + free.y / (rows - 1)
            }
        }

        val columnPosition = FloatArray(columns)

        var x = position.x + horizontalOffset
        for (column in 0 until columns) {
            columnPosition[column] = x
            x += columnSize[column] + horizontalSpacing
        }

        val rowPosition = FloatArray(rows)

        var y = position.y + verticalOffset
        for (row in 0 until rows) {
            rowPosition[row] = y
            y += rowSize[row] + verticalSpacing
        }

        for ((index, layout) in layouts.withIndex()) {
            val column = index % columns
            val row = index / columns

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

            arrange(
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

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun arrangeScroll(
        layouts: List<UiLayout>,
        innerPosition: Vector2f,
        innerAvailable: Vector2f,
        direction: UiDirection,
        scroll: Float,
        contentSize: Vector2f,
    ) {
        if (layouts.isEmpty()) return

        require(layouts.size == 1)
        val layout = layouts.first()

        val position = when (direction) {
            UiDirection.Horizontal -> Vector2f(
                innerPosition.x - scroll,
                innerPosition.y,
            )

            UiDirection.Vertical -> Vector2f(
                innerPosition.x,
                innerPosition.y - scroll,
            )
        }

        val available = when (direction) {
            UiDirection.Horizontal -> Vector2f(
                layout.getDesiredSize().x,
                innerAvailable.y,
            )

            UiDirection.Vertical -> Vector2f(
                innerAvailable.x,
                layout.getDesiredSize().y,
            )
        }

        arrange(
            layout.entity,
            position,
            available,
        )

        contentSize.set(layout.getSize())
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun interact(
        parentClip: UiClip,
        location: Vector2f,
        button: Int,
        action: Int,
        id: EntityId,
    ): Interaction {
        if (!state.enable(id))
            return Interaction.None

        val layout = data.component<UiLayout>(id)
            ?: return Interaction.None

        val clip = clip(layout, parentClip)

        for (id in data.children(id).asReversed()) {
            val interaction = interact(
                clip,
                location,
                button,
                action,
                id,
            )

            when (interaction) {
                Interaction.Strong -> return interaction
                else -> continue
            }
        }

        val hovered = parentClip.contains(location) && touching(layout, location)
        val pressed = hovered && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && action != GLFW.GLFW_RELEASE

        val component = data.component<UiButton>(id)
            ?: return if (hovered && data.component<UiDrawable>(id) != null)
                Interaction.Weak
            else Interaction.None

        val pre = component.getPressed()

        component.setHovered(hovered)
        component.setPressed(pressed)

        if (!pre && pressed && component.enabled) {
            component.action()
        }

        return if (hovered)
            Interaction.Strong
        else Interaction.None
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun scroll(
        parentClip: UiClip,
        location: Vector2f,
        delta: Vector2f,
        id: EntityId,
    ): Interaction {
        if (!state.enable(id))
            return Interaction.None

        val layout = data.component<UiLayout>(id)
            ?: return Interaction.None

        val clip = clip(layout, parentClip)

        for (id in data.children(id)) {
            val interaction = scroll(
                clip,
                location,
                delta,
                id,
            )
            when (interaction) {
                Interaction.Strong -> return interaction
                else -> continue
            }
        }

        val hovered = parentClip.contains(location) && touching(layout, location)

        if (layout !is UiScrollLayout)
            return if (hovered && data.component<UiDrawable>(id) != null)
                Interaction.Weak
            else Interaction.None

        if (!hovered)
            return Interaction.None

        val value = when (layout.direction) {
            UiDirection.Horizontal -> delta.x
            UiDirection.Vertical -> delta.y
        }

        val speed = 40.0f

        layout.setScroll((layout.getScroll() - value * speed).coerceIn(0.0f, layout.getMaxScroll()))

        return Interaction.Strong
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    private fun draw(
        parentClip: UiClip,
        id: EntityId,
    ) {
        if (!state.enable(id)) return

        val layout = data.component<UiLayout>(id) ?: return

        val clip = clip(layout, parentClip)
        if (clip.isEmpty()) return

        scissor(clip)

        if (layout is UiScrollLayout && layout.indicatorVisible) {
            when (val indicator = scrollIndicator(layout)) {
                null -> Unit
                else -> indicator.draw(
                    engine,
                    layout.indicatorColor,
                    layout.indicatorBackground,
                )
            }
        }

        for (component in data.components(id)) {
            if (component !is UiDrawable) continue

            component.draw(
                layout.getPosition(),
                layout.getSize(),
                layout.padding,
            )
        }

        for (entity in data.children(id)) {
            draw(
                clip,
                entity,
            )
        }
    }

    context(state: SceneState)
    private fun clip(
        layout: UiLayout,
        parentClip: UiClip,
    ): UiClip {
        if (layout !is UiScrollLayout) {
            return parentClip.intersect(UiClip.content(layout))
        }

        return parentClip.intersect(UiClip.children(layout))
    }

    context(
        engine: Engine,
    )
    private fun scissor(
        clip: UiClip,
    ) {
        val left = floor(clip.left).toInt()
        val top = floor(clip.top).toInt()
        val right = ceil(clip.right).toInt()
        val bottom = ceil(clip.bottom).toInt()

        glEnable(GL_SCISSOR_TEST)
        glScissor(
            left,
            engine.window.viewport.y - bottom,
            (right - left).coerceAtLeast(0),
            (bottom - top).coerceAtLeast(0),
        )
    }

    context(state: SceneState)
    private fun scrollIndicator(
        layout: UiScrollLayout,
    ): UiScrollIndicator? {
        if (layout.getMaxScroll() <= 0.0f)
            return null

        val viewport: Float
        val content: Float

        when (layout.direction) {
            UiDirection.Horizontal -> {
                viewport = layout.getSize().x
                content = layout.getContentSize().x
            }

            UiDirection.Vertical -> {
                viewport = layout.getSize().y
                content = layout.getContentSize().y
            }
        }

        if (viewport <= 0.0f || content <= 0.0f)
            return null

        val thumbLength = (viewport * viewport / content)
            .coerceAtLeast(layout.indicatorSize)
            .coerceAtMost(viewport)

        val progress = (layout.getScroll() / layout.getMaxScroll())
            .coerceIn(0.0f, 1.0f)

        val offset = (viewport - thumbLength) * progress

        return when (layout.direction) {
            UiDirection.Horizontal -> UiScrollIndicator(
                position = Vector2f(
                    layout.getPosition().x + offset,
                    layout.getPosition().y + layout.getSize().y - layout.indicatorSize,
                ),
                size = Vector2f(
                    thumbLength,
                    layout.indicatorSize,
                ),
                trackPosition = Vector2f(
                    layout.getPosition().x,
                    layout.getPosition().y + layout.getSize().y - layout.indicatorSize,
                ),
                trackSize = Vector2f(
                    viewport,
                    layout.indicatorSize,
                ),
            )

            UiDirection.Vertical -> UiScrollIndicator(
                position = Vector2f(
                    layout.getPosition().x + layout.getSize().x - layout.indicatorSize,
                    layout.getPosition().y + offset,
                ),
                size = Vector2f(
                    layout.indicatorSize,
                    thumbLength,
                ),
                trackPosition = Vector2f(
                    layout.getPosition().x + layout.getSize().x - layout.indicatorSize,
                    layout.getPosition().y,
                ),
                trackSize = Vector2f(
                    layout.indicatorSize,
                    viewport,
                ),
            )
        }
    }
}
