package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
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

    companion object {
        fun viewport(size: Vector2i) =
            UiClip(0.0f, 0.0f, size.x.toFloat(), size.y.toFloat())

        fun content(layout: UiLayout): UiClip {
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

class Scene {

    private var id = 0

    private val entities = mutableMapOf<Int, Entity>()
    private val components = mutableMapOf<Int, MutableList<Component>>()

    private val enable = mutableMapOf<Int, Boolean>()
    private val parent = mutableMapOf<Int, Int>()
    private val children = mutableMapOf<Int, MutableList<Int>>()

    fun enable(id: Int): Boolean {
        return enable[id] ?: false
    }

    fun enable(id: Int, value: Boolean) {
        enable[id] = value
    }

    fun entity(id: Int): Entity? {
        return entities[id]
    }

    fun parent(id: Int): Entity? {
        val pid = parent[id] ?: return null
        return entities[pid]
    }

    fun children(id: Int): List<Entity> {
        return children[id]?.mapNotNull { entities[it] }.orEmpty()
    }

    fun components(id: Int): List<Component> {
        return components[id].orEmpty()
    }

    fun entity(pid: Int = 0, block: Entity.() -> Unit): Entity {
        val id = ++id
        val entity = Entity(this, id)

        entities[id] = entity

        enable[id] = true
        parent[id] = pid
        children.computeIfAbsent(pid) { mutableListOf() }.add(id)

        return entity.apply(block)
    }

    fun <T : Component> component(id: Int, factory: (Entity) -> T, block: T.() -> Unit): T {
        val entity = entities[id] ?: error("undefined entity id $id")
        val component = factory(entity).apply(block)
        components.computeIfAbsent(id) { mutableListOf() }.add(component)
        return component
    }

    inline fun <reified T : Component> component(id: Int): T? {
        for (component in components(id))
            if (component is T)
                return component
        return null
    }

    fun with(vararg query: KClass<out Component>, pid: Int = 0): List<Entity> =
        with(query.asList(), pid)

    fun with(query: List<KClass<out Component>>, pid: Int): List<Entity> {
        return buildList {
            for ((id, components) in components) {
                if (parent[id] != pid) continue
                if (query.all { k -> components.any { c -> k.isInstance(c) } }) {
                    add(id)
                }
            }
        }.mapNotNull { entities[it] }
    }

    fun layout(engine: Engine) {
        val viewport = Vector2f(engine.window.viewport)

        val roots = with(UiRoot::class)

        for (entity in roots) {
            if (!entity.enable) continue

            measure(
                engine,
                viewport,
                entity,
            )

            arrange(
                entity,
                Vector2f(0.0f, 0.0f),
                viewport,
            )
        }
    }

    fun interact(
        engine: Engine,
        location: Vector2f,
        button: Int = -1,
        action: Int = -1,
    ) {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = with(UiRoot::class)

        for (entity in roots.asReversed()) {
            if (!entity.enable) continue

            if (
                interact(
                    engine,
                    clip,
                    location,
                    button,
                    action,
                    entity,
                )
            ) break
        }
    }

    fun scroll(
        engine: Engine,
        location: Vector2f,
        delta: Vector2f,
    ) {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = with(UiRoot::class)

        for (entity in roots.asReversed()) {
            if (!entity.enable) continue

            if (
                scroll(
                    clip,
                    location,
                    delta,
                    entity,
                )
            ) break
        }
    }

    fun draw(
        engine: Engine,
        program: GlProgram,
        mesh: Mesh,
    ) {
        val clip = UiClip.viewport(engine.window.viewport)

        val roots = with(UiRoot::class)

        for (entity in roots) {
            if (!entity.enable) continue

            draw(
                engine,
                program,
                mesh,
                clip,
                entity,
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
        entity: Entity,
    ) {
        if (!entity.enable) return

        val layout = entity.component<UiLayout>() ?: return

        val innerAvailable = Vector2f(
            (available.x - layout.padding.horizontal).coerceAtLeast(0.0f),
            (available.y - layout.padding.vertical).coerceAtLeast(0.0f),
        )

        val available = when (layout) {
            is UiScrollLayout -> when (layout.direction) {
                UiDirection.Horizontal -> Vector2f(Float.POSITIVE_INFINITY, innerAvailable.y)
                UiDirection.Vertical -> Vector2f(innerAvailable.x, Float.POSITIVE_INFINITY)
            }

            else -> innerAvailable
        }

        val content = measureContent(
            engine,
            components(entity.id),
            UiConstraints(
                maxWidth = available.x,
                maxHeight = available.y,
            ),
        )

        for (entity in entity.children) {
            measure(
                engine,
                available,
                entity,
            )
        }

        val layouts =
            entity.children
                .filter { it.enable }
                .mapNotNull { it.component<UiLayout>() }

        val bounds = when (layout) {
            is UiFlexLayout -> when (layout.direction) {
                UiDirection.Horizontal -> measureHorizontal(layouts, layout.gap)
                UiDirection.Vertical -> measureVertical(layouts, layout.gap)
            }

            is UiGridLayout -> measureGrid(layouts, layout.columns, layout.gap)

            is UiScrollLayout -> measureScroll(layouts)
        }

        val minX = resolveMinimum(layout.minWidth, available.x)
        val minY = resolveMinimum(layout.minHeight, available.y)

        val maxX = resolveMaximum(layout.maxWidth, available.x)
        val maxY = resolveMaximum(layout.maxHeight, available.y)

        layout.desiredSize.set(
            maxOf(
                content.x,
                bounds.x,
            ).coerceAtLeast(minX).coerceAtMost(maxX) + layout.padding.horizontal,
            maxOf(
                content.y,
                bounds.y,
            ).coerceAtLeast(minY).coerceAtMost(maxY) + layout.padding.vertical,
        )
    }

    private fun measureContent(
        engine: Engine,
        components: List<Component>,
        constraints: UiConstraints,
    ): Vector2f {
        val size = Vector2f()

        for (component in components) {
            if (component !is UiMeasurable) continue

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
        layouts: List<UiLayout>,
        columns: Int,
        gap: Vector2f,
    ): Vector2f {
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
        entity: Entity,
        position: Vector2f,
        size: Vector2f,
    ) {
        if (!entity.enable) return

        val layout = entity.component<UiLayout>() ?: return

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
            entity.children
                .filter { it.enable }
                .mapNotNull { it.component<UiLayout>() }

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

            is UiScrollLayout -> arrangeScroll(
                layouts,
                innerPosition,
                innerAvailable,
                layout.direction,
                layout.scroll,
                layout.contentSize,
            )
        }
    }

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
                layout.entity,
                Vector2f(position.x + xOffset, position.y + yOffset),
                Vector2f(width, height),
            )

            xOffset += width + spacing
        }
    }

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
                layout.entity,
                Vector2f(position.x + xOffset, position.y + yOffset),
                Vector2f(width, height),
            )

            yOffset += height + spacing
        }
    }

    private fun arrangeGrid(
        layouts: List<UiLayout>,
        position: Vector2f,
        available: Vector2f,
        columns: Int,
        gap: Vector2f,
        justify: UiAlign,
        align: UiAlign,
    ) {
        require(columns > 0) { "Grid must have at least one column" }

        if (layouts.isEmpty()) return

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

        for (column in columnSize.indices) {
            columnSize[column] += extraColumnSize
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
        layouts: List<UiLayout>,
        innerPosition: Vector2f,
        innerAvailable: Vector2f,
        direction: UiDirection,
        scroll: Float,
        contentSize: Vector2f,
    ) {
        require(layouts.size == 1) { "scroll layout only allows for a single child layout" }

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
        entity: Entity,
    ): Boolean {
        if (!entity.enable) return false

        val layout = entity.component<UiLayout>() ?: return false

        val clip = clip(layout, parentClip)

        for (entity in entity.children.asReversed()) {
            if (interact(
                    engine,
                    clip,
                    location,
                    button,
                    action,
                    entity,
                )
            ) return true
        }

        val component = entity.component<UiButton>() ?: return false

        val pre = component.pressed

        component.hovered = parentClip.contains(location) && touching(layout, location)
        component.pressed = component.hovered && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && action != GLFW.GLFW_RELEASE

        if (!pre && component.pressed && component.enabled) {
            component.action(engine)
        }

        return component.hovered
    }

    private fun scroll(
        parentClip: UiClip,
        location: Vector2f,
        delta: Vector2f,
        entity: Entity,
    ): Boolean {
        if (!entity.enable) return false

        val layout = entity.component<UiLayout>() ?: return false

        val clip = clip(layout, parentClip)

        for (entity in entity.children) {
            if (scroll(
                    clip,
                    location,
                    delta,
                    entity,
                )
            ) return true
        }

        if (layout !is UiScrollLayout) return false

        if (!parentClip.contains(location) || !touching(layout, location)) return false

        layout.scroll = (layout.scroll - when (layout.direction) {
            UiDirection.Horizontal -> delta.x
            UiDirection.Vertical -> delta.y
        } * 20.0f).coerceIn(0.0f, layout.maxScroll)

        return true
    }

    private fun draw(
        engine: Engine,
        program: GlProgram,
        mesh: Mesh,
        parentClip: UiClip,
        entity: Entity,
    ) {
        if (!entity.enable) return

        val layout = entity.component<UiLayout>() ?: return

        applyScissor(engine, parentClip)

        when (val component = entity.component<UiPanel>()) {
            null -> Unit
            else -> when (val background = component.background) {
                null -> Unit
                else -> drawRect(
                    engine,
                    program,
                    mesh,
                    layout.position,
                    layout.size,
                    background(engine),
                )
            }
        }

        when (val component = entity.component<UiText>()) {
            null -> Unit
            else -> {
                val text = component.text
                val font = component.font

                when {
                    text == null || font == null -> Unit
                    else -> drawText(
                        engine,
                        font,
                        text(engine),
                        Vector2f(
                            layout.position.x + layout.padding.left,
                            layout.position.y + layout.padding.top,
                        ),
                        component.scale,
                        layout.size.x - layout.padding.horizontal,
                        component.color,
                    )
                }
            }
        }

        val clip = clip(layout, parentClip)

        for (entity in entity.children) {
            draw(
                engine,
                program,
                mesh,
                clip,
                entity,
            )
        }
    }

    private fun applyScissor(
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

    private fun drawRect(
        engine: Engine,
        program: GlProgram,
        mesh: Mesh,
        position: Vector2f,
        size: Vector2f,
        color: Vector4f,
    ) {
        program.bind { program ->
            val projection = Matrix4f()
            projection.ortho2D(
                0.0f,
                engine.window.viewport.x.toFloat(),
                engine.window.viewport.y.toFloat(),
                0.0f,
            )

            val model = Matrix4f()
            model.translate(
                position.x,
                position.y,
                0.0f,
            )
            model.scale(size.x, size.y, 1.0f)

            program.uniform("u_bound", 0)
            program.uniform("u_color", color)

            program.uniform("u_projection", false, projection)
            program.uniform("u_model", false, model)

            mesh.bind { _, mesh ->
                glDrawElements(
                    GL_TRIANGLES,
                    mesh.count,
                    GL_UNSIGNED_INT,
                    NULL,
                )
            }
        }
    }

    private fun drawText(
        engine: Engine,
        font: Font,
        text: String,
        position: Vector2f,
        scale: Float,
        wrap: Float,
        color: Vector4f,
    ) = font.draw(
        engine.window.viewport.x,
        engine.window.viewport.y,
        text,
        position.x,
        position.y,
        scale,
        wrap,
        color,
    )

    private fun clip(
        layout: UiLayout,
        parentClip: UiClip,
    ): UiClip {
        if (layout !is UiScrollLayout) return parentClip

        return parentClip.intersect(UiClip.content(layout))
    }
}

fun scene(block: Scene.() -> Unit): Scene {
    return Scene().apply(block)
}
