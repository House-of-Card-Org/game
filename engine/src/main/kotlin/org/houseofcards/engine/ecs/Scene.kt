package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine
import org.houseofcards.engine.Font
import org.houseofcards.engine.Mesh
import org.houseofcards.engine.gl.GlProgram
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector4f
import org.joml.minus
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
    val isEmpty: Boolean
        get() = right <= left || bottom <= top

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
        fun viewport(size: Vector2f) =
            UiClip(0.0f, 0.0f, size.x, size.y)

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

    val entities = mutableListOf<Entity>()

    fun entity(block: Entity.() -> Unit): Entity {
        val entity = Entity(this).apply(block)
        entities.add(entity)
        return entity
    }

    fun <T : Component> firstWith(klass: KClass<T>): Entity? {
        for (entity in entities) {
            return entity.firstWith(klass) ?: continue
        }
        return null
    }

    inline fun <reified T : Component> firstWith(): Entity? {
        return firstWith(T::class)
    }

    fun <T : Component> allWith(klass: KClass<T>): List<Entity> {
        val result = mutableListOf<Entity>()
        for (entity in entities) {
            result.addAll(entity.allWith(klass))
        }
        return result
    }

    inline fun <reified T : Component> allWith(): List<Entity> {
        return allWith(T::class)
    }

    fun layout(
        engine: Engine,
        viewport: Vector2f,
    ) {
        for (entity in entities) {
            if (!entity.enable) continue

            entity.get<UiRoot>() ?: continue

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
        viewport: Vector2f,
        location: Vector2f,
        button: Int = -1,
        action: Int = -1,
    ) {
        val clip = UiClip.viewport(viewport)

        for (entity in entities.asReversed()) {
            if (!entity.enable) continue

            entity.get<UiRoot>() ?: continue

            if (interact(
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
        viewport: Vector2f,
        location: Vector2f,
        delta: Vector2f,
    ) {
        val clip = UiClip.viewport(viewport)

        for (entity in entities.asReversed()) {
            if (!entity.enable) continue

            entity.get<UiRoot>() ?: continue

            if (scroll(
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
        viewport: Vector2f,
    ) {
        val clip = UiClip.viewport(viewport)

        for (entity in entities) {
            if (!entity.enable) continue

            entity.get<UiRoot>() ?: continue

            draw(
                engine,
                program,
                mesh,
                viewport,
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

        val layout = entity.get<UiLayout>() ?: return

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
            entity.components,
            UiConstraints(
                maxWidth = available.x,
                maxHeight = available.y,
            ),
        )

        for (entity in entity.entities) {
            measure(
                engine,
                available,
                entity,
            )
        }

        val layouts =
            entity.entities
                .filter { it.enable }
                .mapNotNull { it.get<UiLayout>() }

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

        val layout = entity.get<UiLayout>() ?: return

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
            entity.entities
                .filter { it.enable }
                .mapNotNull { it.get<UiLayout>() }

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

        val layout = entity.get<UiLayout>() ?: return false

        val clip = clip(layout, parentClip)

        for (entity in entity.entities.asReversed()) {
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

        val component = entity.get<UiButton>() ?: return false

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

        val layout = entity.get<UiLayout>() ?: return false

        val clip = clip(layout, parentClip)

        for (entity in entity.entities) {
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
        viewport: Vector2f,
        parentClip: UiClip,
        entity: Entity,
    ) {
        if (!entity.enable) return

        val layout = entity.get<UiLayout>() ?: return

        applyScissor(parentClip, viewport)

        when (val component = entity.get<UiPanel>()) {
            null -> Unit
            else -> when (val background = component.background) {
                null -> Unit
                else -> drawRect(
                    program,
                    mesh,
                    viewport,
                    layout.position,
                    layout.size,
                    background(engine),
                )
            }
        }

        when (val component = entity.get<UiText>()) {
            null -> Unit
            else -> {
                val text = component.text
                val font = component.font

                when {
                    text == null || font == null -> Unit
                    else -> drawText(
                        font,
                        viewport,
                        text(engine),
                        Vector2f(
                            layout.position.x + layout.padding.left,
                            layout.position.y + layout.padding.top,
                        ),
                        component.scale,
                        layout.size.x - layout.padding.horizontal,
                        component.color
                    )
                }
            }
        }

        val clip = clip(layout, parentClip)

        for (entity in entity.entities) {
            draw(
                engine,
                program,
                mesh,
                viewport,
                clip,
                entity,
            )
        }
    }

    private fun applyScissor(
        clip: UiClip,
        viewport: Vector2f,
    ) {
        val left = floor(clip.left).toInt()
        val top = floor(clip.top).toInt()
        val right = ceil(clip.right).toInt()
        val bottom = ceil(clip.bottom).toInt()

        glEnable(GL_SCISSOR_TEST)
        glScissor(
            left,
            viewport.y.toInt() - bottom,
            (right - left).coerceAtLeast(0),
            (bottom - top).coerceAtLeast(0),
        )
    }

    private fun drawRect(
        program: GlProgram,
        mesh: Mesh,
        viewport: Vector2f,
        position: Vector2f,
        size: Vector2f,
        color: Vector4f,
    ) {
        program.bind { program ->
            val projection = Matrix4f()
            projection.ortho2D(0.0f, viewport.x, viewport.y, 0.0f)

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

            mesh.bind {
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
        font: Font,
        viewport: Vector2f,
        text: String,
        position: Vector2f,
        scale: Float,
        wrap: Float,
        color: Vector4f,
    ) = font.draw(
        viewport.x,
        viewport.y,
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
