package org.houseofcards.engine

import org.houseofcards.engine.ecs.Component
import org.houseofcards.engine.ecs.EntityId
import org.houseofcards.engine.scene.SceneData
import org.houseofcards.engine.scene.SceneState
import org.houseofcards.engine.ui.*
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector2i
import org.joml.Vector4f
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL11.*
import org.lwjgl.system.MemoryUtil.NULL
import kotlin.math.ceil
import kotlin.math.floor

data class UiClip(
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

data class UiScrollIndicator(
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

enum class Interaction {
    NONE,
    WEAK,
    STRONG,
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
                Interaction.NONE -> continue
                Interaction.WEAK -> false
                Interaction.STRONG -> true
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
                Interaction.NONE -> continue
                Interaction.WEAK -> false
                Interaction.STRONG -> true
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
    fun touching(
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
    fun measure(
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
                UiDirection.HORIZONTAL -> Vector2f(Float.POSITIVE_INFINITY, innerAvailable.y)
                UiDirection.VERTICAL -> Vector2f(innerAvailable.x, Float.POSITIVE_INFINITY)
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

        val bounds = layout.measure(
            layouts,
            contentAvailable,
        )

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
    fun measureContent(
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

    fun resolveDimension(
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

    fun resolveMinimum(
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

    fun resolveMaximum(
        dimension: UiDimension,
        available: Float,
    ): Float {
        return when (dimension) {
            UiDimension.Auto, UiDimension.Fill -> available
            is UiDimension.Fixed -> dimension.size
            is UiDimension.Ratio -> dimension.ratio * available
        }.coerceAtLeast(0.0f)
    }

    fun resolveSize(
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
    fun resolveGridColumns(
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
    fun arrange(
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

        layout.arrange(
            layouts,
            innerPosition,
            innerAvailable,
        )
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun interact(
        parentClip: UiClip,
        location: Vector2f,
        button: Int,
        action: Int,
        id: EntityId,
    ): Interaction {
        if (!state.enable(id))
            return Interaction.NONE

        val layout = data.component<UiLayout>(id)
            ?: return Interaction.NONE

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
                Interaction.STRONG -> return interaction
                else -> continue
            }
        }

        val hovered = parentClip.contains(location) && touching(layout, location)
        val pressed = hovered && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && action != GLFW.GLFW_RELEASE

        val component = data.component<UiButton>(id)
            ?: return if (hovered && data.component<UiDrawable>(id) != null)
                Interaction.WEAK
            else Interaction.NONE

        val pre = component.getPressed()

        component.setHovered(hovered)
        component.setPressed(pressed)

        if (!pre && pressed && component.enabled) {
            component.action()
        }

        return if (hovered)
            Interaction.STRONG
        else Interaction.NONE
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun scroll(
        parentClip: UiClip,
        location: Vector2f,
        delta: Vector2f,
        id: EntityId,
    ): Interaction {
        if (!state.enable(id))
            return Interaction.NONE

        val layout = data.component<UiLayout>(id)
            ?: return Interaction.NONE

        val clip = clip(layout, parentClip)

        for (id in data.children(id)) {
            val interaction = scroll(
                clip,
                location,
                delta,
                id,
            )
            when (interaction) {
                Interaction.STRONG -> return interaction
                else -> continue
            }
        }

        val hovered = parentClip.contains(location) && touching(layout, location)

        if (layout !is UiScrollLayout)
            return if (hovered && data.component<UiDrawable>(id) != null)
                Interaction.WEAK
            else Interaction.NONE

        if (!hovered)
            return Interaction.NONE

        val value = when (layout.direction) {
            UiDirection.HORIZONTAL -> delta.x
            UiDirection.VERTICAL -> delta.y
        }

        val speed = 40.0f

        layout.setScroll((layout.getScroll() - value * speed).coerceIn(0.0f, layout.getMaxScroll()))

        return Interaction.STRONG
    }

    context(
        engine: Engine,
        data: SceneData,
        state: SceneState,
    )
    fun draw(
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
    fun clip(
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
    fun scissor(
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
    fun scrollIndicator(
        layout: UiScrollLayout,
    ): UiScrollIndicator? {
        if (layout.getMaxScroll() <= 0.0f)
            return null

        val viewport: Float
        val content: Float

        when (layout.direction) {
            UiDirection.HORIZONTAL -> {
                viewport = layout.getSize().x
                content = layout.getContentSize().x
            }

            UiDirection.VERTICAL -> {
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
            UiDirection.HORIZONTAL -> UiScrollIndicator(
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

            UiDirection.VERTICAL -> UiScrollIndicator(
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
