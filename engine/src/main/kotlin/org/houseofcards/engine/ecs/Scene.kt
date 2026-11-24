package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Mesh
import org.houseofcards.engine.gl.GlProgram
import org.joml.*
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL11.*
import org.lwjgl.system.MemoryUtil.NULL
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.reflect.KClass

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

        fun content(layout: UiLayout): UiClip {
            return UiClip(
                left = layout.position.x,
                top = layout.position.y,
                right = layout.position.x + layout.size.x,
                bottom = layout.position.y + layout.size.y,
            )
        }

        fun children(layout: UiLayout): UiClip {
            val padding = layout.padding

            return UiClip(
                left = layout.position.x + padding.left,
                top = layout.position.y + padding.top,
                right = layout.position.x + layout.size.x - padding.right,
                bottom = layout.position.y + layout.size.y - padding.bottom,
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

// TODO: refactor layout system out of scene
// TODO: refactor scene into immutable storage and builder
// TODO: use state struct for interaction and drawing

class Scene {

    private var id = 0

    private val components = mutableMapOf<EntityId, MutableList<Component>>()

    private val enable = mutableMapOf<EntityId, Boolean>()
    private val parent = mutableMapOf<EntityId, EntityId>()
    private val children = mutableMapOf<EntityId, MutableList<EntityId>>()

    fun enable(id: EntityId): Boolean {
        return enable[id] ?: false
    }

    fun enable(id: EntityId, value: Boolean) {
        enable[id] = value
    }

    fun children(id: EntityId): List<EntityId> {
        return children[id].orEmpty()
    }

    fun components(id: EntityId): List<Component> {
        return components[id].orEmpty()
    }

    fun entity(pid: EntityId? = null, block: Entity.() -> Unit): Entity {
        val id = EntityId(id++)

        enable[id] = true

        if (pid != null) {
            parent[id] = pid
            children.getOrPut(pid, ::mutableListOf).add(id)
        }

        return Entity(this, id).apply(block)
    }

    fun <T : Component> component(id: EntityId, factory: (EntityId) -> T, block: T.() -> Unit): T {
        val component = factory(id)
        components.getOrPut(id, ::mutableListOf).add(component)
        return component.apply(block)
    }

    inline fun <reified T : Component> component(id: EntityId): T? {
        for (component in components(id))
            if (component is T)
                return component
        return null
    }

    fun with(vararg query: KClass<out Component>, pid: EntityId? = null): List<EntityId> =
        with(query.asList(), pid)

    fun with(query: List<KClass<out Component>>, pid: EntityId?): List<EntityId> {
        return buildList {
            for ((id, components) in components) {
                if (parent[id] != pid) continue
                if (query.all { k -> components.any { c -> k.isInstance(c) } }) {
                    add(id)
                }
            }
        }
    }

    fun layout(engine: Engine) {
        val origin = Vector2f(0.0f, 0.0f)
        val viewport = Vector2f(engine.window.viewport)

        val roots = with(UiRoot::class)

        for (id in roots) {
            measure(
                engine,
                viewport,
                id,
            )

            arrange(
                engine,
                id,
                origin,
                viewport,
            )
        }
    }

    fun interact(
        engine: Engine,
        location: Vector2f,
        button: Int = -1,
        action: Int = -1,
    ): Boolean {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = with(UiRoot::class)

        for (id in roots.asReversed()) {
            val interaction = interact(
                engine,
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

    fun scroll(
        engine: Engine,
        location: Vector2f,
        delta: Vector2f,
    ): Boolean {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = with(UiRoot::class)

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

    fun draw(
        engine: Engine,
        program: GlProgram,
        mesh: Mesh,
    ) {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = with(UiRoot::class)

        for (id in roots) {
            draw(
                engine,
                program,
                mesh,
                clip,
                id,
            )
        }

        glDisable(GL_SCISSOR_TEST)
    }

    private fun touching(
        layout: UiLayout,
        location: Vector2f,
    ): Boolean {
        return location.x in layout.horizontal
                && location.y in layout.vertical
    }

    private fun measure(
        engine: Engine,
        available: Vector2f,
        id: EntityId,
    ) {
        if (!enable(id)) return

        val layout = component<UiLayout>(id) ?: return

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
            engine,
            components(id),
            UiConstraints(
                maxWidth = contentAvailable.x,
                maxHeight = contentAvailable.y,
            ),
        )

        for (entity in children(id)) {
            measure(
                engine,
                contentAvailable,
                entity,
            )
        }

        val layouts =
            children(id)
                .filter { enable(it) }
                .mapNotNull { component<UiLayout>(it) }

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
                engine,
                layouts,
                layout.columns,
                layout.gap,
                contentAvailable,
            )

            is UiScrollLayout -> measureScroll(layouts)
        }

        layout.desiredSize.set(
            (maxOf(content.x, bounds.x) + layout.padding.horizontal)
                .coerceAtLeast(minX)
                .coerceAtMost(maxX),
            (maxOf(content.y, bounds.y) + layout.padding.vertical)
                .coerceAtLeast(minY)
                .coerceAtMost(maxY),
        )
    }

    private fun measureContent(
        engine: Engine,
        components: List<Component>,
        constraints: UiConstraints,
    ): Vector2f {
        val size = Vector2f()

        for (component in components) {
            if (component !is UiDrawable) continue

            val measured = component.measure(engine, constraints)

            size.x = maxOf(size.x, measured.width)
            size.y = maxOf(size.y, measured.height)
        }

        return size
    }

    private fun measureHorizontal(
        layouts: List<UiLayout>,
        gap: Float,
    ): Vector2f {
        val size = Vector2f()

        for (layout in layouts) {
            size.x += layout.desiredSize.x
            size.y = maxOf(size.y, layout.desiredSize.y)
        }

        size.x += gap * (layouts.size - 1).coerceAtLeast(0)

        return size
    }

    private fun measureVertical(
        layouts: List<UiLayout>,
        gap: Float,
    ): Vector2f {
        val size = Vector2f()

        for (layout in layouts) {
            size.x = maxOf(size.x, layout.desiredSize.x)
            size.y += layout.desiredSize.y
        }

        size.y += gap * (layouts.size - 1).coerceAtLeast(0)

        return size
    }

    private fun measureGrid(
        engine: Engine,
        layouts: List<UiLayout>,
        columns: UiGridColumns,
        gap: Vector2f,
        available: Vector2f,
    ): Vector2f {
        val columns = resolveGridColumns(
            engine,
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

            columnSize[column] = maxOf(columnSize[column], layout.desiredSize.x)
            rowSize[row] = maxOf(rowSize[row], layout.desiredSize.y)
        }

        return Vector2f(
            columnSize.sum() + gap.x * (columns - 1),
            rowSize.sum() + gap.y * (rows - 1),
        )
    }

    private fun measureScroll(
        layouts: List<UiLayout>,
    ): Vector2f {
        require(layouts.size == 1) { "scroll layout only allows for a single child layout" }

        val layout = layouts.first()

        return layout.desiredSize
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

    private fun arrange(
        engine: Engine,
        id: EntityId,
        position: Vector2f,
        size: Vector2f,
    ) {
        if (!enable(id)) return

        val layout = component<UiLayout>(id) ?: return

        layout.position.set(position)
        layout.size.set(size)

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
            children(id)
                .filter(::enable)
                .mapNotNull { component<UiLayout>(it) }

        when (layout) {
            is UiFlexLayout -> when (layout.direction) {
                UiDirection.Horizontal -> arrangeHorizontal(
                    engine,
                    layouts,
                    innerPosition,
                    innerAvailable,
                    layout.gap,
                    layout.justify,
                    layout.align,
                )

                UiDirection.Vertical -> arrangeVertical(
                    engine,
                    layouts,
                    innerPosition,
                    innerAvailable,
                    layout.gap,
                    layout.justify,
                    layout.align,
                )
            }

            is UiGridLayout -> arrangeGrid(
                engine,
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
                    engine,
                    layouts,
                    innerPosition,
                    innerAvailable,
                    layout.direction,
                    layout.scroll,
                    layout.contentSize,
                )

                layout.scroll = layout.scroll.coerceIn(0.0f, layout.maxScroll)
            }
        }
    }

    private fun arrangeHorizontal(
        engine: Engine,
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
                    layout.desiredSize.x,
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
                layout.desiredSize.x,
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
                layout.desiredSize.y,
                available.y,
            )

            val yOffset = when (align) {
                UiAlign.Start, UiAlign.SpaceBetween -> 0.0f
                UiAlign.Center -> (available.y - height) / 2.0f
                UiAlign.End -> available.y - height
            }

            arrange(
                engine,
                layout.entity,
                Vector2f(position.x + xOffset, position.y + yOffset),
                Vector2f(width, height),
            )

            xOffset += width + spacing
        }
    }

    private fun arrangeVertical(
        engine: Engine,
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
                    layout.desiredSize.y,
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
                layout.desiredSize.y,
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
                layout.desiredSize.x,
                available.x,
            )

            val xOffset = when (align) {
                UiAlign.Start, UiAlign.SpaceBetween -> 0.0f
                UiAlign.Center -> (available.x - width) / 2.0f
                UiAlign.End -> available.x - width
            }

            arrange(
                engine,
                layout.entity,
                Vector2f(position.x + xOffset, position.y + yOffset),
                Vector2f(width, height),
            )

            yOffset += height + spacing
        }
    }

    private fun resolveGridColumns(
        engine: Engine,
        available: Vector2f,
        columns: UiGridColumns,
        gap: Vector2f,
    ): Int {
        return when (columns) {
            is UiGridColumns.Fixed -> columns.count(engine)
            is UiGridColumns.Adaptive -> {
                require(columns.minWidth > 0.0f)
                require(columns.maxWidth >= columns.minWidth)

                val count = floor((available.x + gap.x) / (columns.minWidth + gap.x)).toInt()

                count.coerceAtLeast(1)
            }
        }
    }

    private fun arrangeGrid(
        engine: Engine,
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
            engine,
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

            columnSize[column] = maxOf(columnSize[column], layout.desiredSize.x)
            rowSize[row] = maxOf(rowSize[row], layout.desiredSize.y)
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

            val width = resolveSize(
                layout.width,
                layout.minWidth,
                layout.maxWidth,
                layout.desiredSize.x,
                cell.x,
            )

            val height = resolveSize(
                layout.height,
                layout.minHeight,
                layout.maxHeight,
                layout.desiredSize.y,
                cell.y,
            )

            arrange(
                engine,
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

    private fun arrangeScroll(
        engine: Engine,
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
                layout.desiredSize.x,
                innerAvailable.y,
            )

            UiDirection.Vertical -> Vector2f(
                innerAvailable.x,
                layout.desiredSize.y,
            )
        }

        arrange(
            engine,
            layout.entity,
            position,
            available,
        )

        contentSize.set(layout.size)
    }

    private fun interact(
        engine: Engine,
        parentClip: UiClip,
        location: Vector2f,
        button: Int,
        action: Int,
        id: EntityId,
    ): Interaction {
        if (!enable(id)) return Interaction.None

        val layout = component<UiLayout>(id) ?: return Interaction.None

        val clip = clip(layout, parentClip)

        for (id in children(id).asReversed()) {
            if (
                interact(
                    engine,
                    clip,
                    location,
                    button,
                    action,
                    id,
                ) == Interaction.Strong
            ) return Interaction.Strong
        }

        val touching = parentClip.contains(location) && touching(layout, location)

        val component = component<UiButton>(id)
            ?: return if (touching && component<UiDrawable>(id) != null)
                Interaction.Weak
            else Interaction.None

        val pre = component.pressed

        component.hovered = touching
        component.pressed = component.hovered && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && action != GLFW.GLFW_RELEASE

        if (!pre && component.pressed && component.enabled) {
            component.action(engine)
        }

        return if (touching)
            Interaction.Strong
        else Interaction.None
    }

    private fun scroll(
        parentClip: UiClip,
        location: Vector2f,
        delta: Vector2f,
        id: EntityId,
    ): Interaction {
        if (!enable(id))
            return Interaction.None

        val layout = component<UiLayout>(id)
            ?: return Interaction.None

        val clip = clip(layout, parentClip)

        for (id in children(id)) {
            if (
                scroll(
                    clip,
                    location,
                    delta,
                    id,
                ) == Interaction.Strong
            ) return Interaction.Strong
        }

        val touching = parentClip.contains(location) && touching(layout, location)

        if (layout !is UiScrollLayout)
            return if (touching && component<UiDrawable>(id) != null)
                Interaction.Weak
            else Interaction.None

        if (!touching)
            return Interaction.None

        val value = when (layout.direction) {
            UiDirection.Horizontal -> delta.x
            UiDirection.Vertical -> delta.y
        }

        val speed = 40.0f

        layout.scroll = (layout.scroll - value * speed).coerceIn(0.0f, layout.maxScroll)

        return Interaction.Strong
    }

    private fun draw(
        engine: Engine,
        program: GlProgram,
        mesh: Mesh,
        parentClip: UiClip,
        id: EntityId,
    ) {
        if (!enable(id)) return

        val layout = component<UiLayout>(id) ?: return

        val clip = clip(layout, parentClip)
        if (clip.isEmpty()) return

        scissor(engine, clip)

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

        for (component in components(id)) {
            if (component !is UiDrawable) continue

            component.draw(
                engine,
                layout.position,
                layout.size,
                layout.padding,
            )
        }

        for (entity in children(id)) {
            draw(
                engine,
                program,
                mesh,
                clip,
                entity,
            )
        }
    }

    private fun clip(
        layout: UiLayout,
        parentClip: UiClip,
    ): UiClip {
        if (layout !is UiScrollLayout) {
            return parentClip.intersect(UiClip.content(layout))
        }

        return parentClip.intersect(UiClip.children(layout))
    }

    private fun scissor(
        engine: Engine,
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

    private fun scrollIndicator(layout: UiScrollLayout): UiScrollIndicator? {
        if (layout.maxScroll <= 0.0f)
            return null

        val viewport: Float
        val content: Float

        when (layout.direction) {
            UiDirection.Horizontal -> {
                viewport = layout.size.x
                content = layout.contentSize.x
            }

            UiDirection.Vertical -> {
                viewport = layout.size.y
                content = layout.contentSize.y
            }
        }

        if (viewport <= 0.0f || content <= 0.0f)
            return null

        val thumbLength = (viewport * viewport / content)
            .coerceAtLeast(layout.indicatorSize)
            .coerceAtMost(viewport)

        val progress = (layout.scroll / layout.maxScroll)
            .coerceIn(0.0f, 1.0f)

        val offset = (viewport - thumbLength) * progress

        return when (layout.direction) {
            UiDirection.Horizontal -> UiScrollIndicator(
                position = Vector2f(
                    layout.position.x + offset,
                    layout.position.y + layout.size.y - layout.indicatorSize,
                ),
                size = Vector2f(
                    thumbLength,
                    layout.indicatorSize,
                ),
                trackPosition = Vector2f(
                    layout.position.x,
                    layout.position.y + layout.size.y - layout.indicatorSize,
                ),
                trackSize = Vector2f(
                    viewport,
                    layout.indicatorSize,
                ),
            )

            UiDirection.Vertical -> UiScrollIndicator(
                position = Vector2f(
                    layout.position.x + layout.size.x - layout.indicatorSize,
                    layout.position.y + offset,
                ),
                size = Vector2f(
                    layout.indicatorSize,
                    thumbLength,
                ),
                trackPosition = Vector2f(
                    layout.position.x + layout.size.x - layout.indicatorSize,
                    layout.position.y,
                ),
                trackSize = Vector2f(
                    layout.indicatorSize,
                    viewport,
                ),
            )
        }
    }
}

fun scene(block: Scene.() -> Unit): Scene {
    return Scene().apply(block)
}
