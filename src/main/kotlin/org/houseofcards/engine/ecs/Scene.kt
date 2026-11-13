package org.houseofcards.engine.ecs

import org.houseofcards.engine.Font
import org.joml.Vector2f
import org.joml.Vector4f
import kotlin.reflect.KClass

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

    fun measure(entity: Entity) {
        val layout: UiLayout = entity.get() ?: return

        for (entity in entity.entities) {
            measure(entity)
        }

        val content = measureContent(entity.components)

        val bounds = when (layout.direction) {
            UiDirection.Horizontal -> measureHorizontal(entity.entities, layout.gap)
            UiDirection.Vertical -> measureVertical(entity.entities, layout.gap)
        }

        layout.desiredSize.x = maxOf(content.x, bounds.x)
        layout.desiredSize.y = maxOf(content.y, bounds.y)
    }

    fun measureContent(components: List<Component>): Vector2f {
        val size = Vector2f()

        for (component in components) {
            when (component) {
                is UiText -> {
                    when (val font = component.font) {
                        null -> Unit
                        else -> {
                            val measured = font.measure(component.text, component.scale)

                            size.x = maxOf(size.x, measured.x)
                            size.y = maxOf(size.y, measured.y)
                            break
                        }
                    }
                }

                else -> Unit
            }
        }

        return size
    }

    fun measureHorizontal(
        entities: List<Entity>,
        gap: Float,
    ): Vector2f {
        val size = Vector2f()

        for (entity in entities) {
            val layout = entity.get<UiLayout>() ?: continue

            size.x += layout.desiredSize.x
            size.y = maxOf(size.y, layout.desiredSize.y)
        }

        size.x += gap * (entities.size - 1).coerceAtLeast(0)

        return size
    }

    fun measureVertical(
        entities: List<Entity>,
        gap: Float,
    ): Vector2f {
        val size = Vector2f()

        for (entity in entities) {
            val layout = entity.get<UiLayout>() ?: continue

            size.x = maxOf(size.x, layout.desiredSize.x)
            size.y += layout.desiredSize.y
        }

        size.y += gap * (entities.size - 1).coerceAtLeast(0)

        return size
    }

    fun resolveDimension(
        dimension: UiDimension,
        desired: Float,
        available: Float,
    ): Float {
        return when (dimension) {
            UiDimension.Auto -> minOf(desired, available)
            UiDimension.Fill -> available
            is UiDimension.Fixed -> minOf(dimension.size, available)
            is UiDimension.Ratio -> dimension.ratio * available
        }
    }

    fun arrange(
        entity: Entity,
        position: Vector2f,
        size: Vector2f,
    ) {
        val layout = entity.get<UiLayout>() ?: return

        layout.position.set(position)
        layout.size.set(size)

        for (entity in entity.entities) {
            // TODO: layout entity
        }
    }

    fun arrangeHorizontal(
        entities: List<Entity>,
        availableWidth: Float,
        gap: Float,
    ) {
        val fixedWidth = entities.sumOf {
            val layout: UiLayout = it.get() ?: return@sumOf 0.0

            when (val width = layout.width) {
                UiDimension.Fill -> 0.0
                UiDimension.Auto -> layout.desiredSize.x.toDouble()
                is UiDimension.Fixed -> width.size.toDouble()
                is UiDimension.Ratio -> (availableWidth * width.ratio).toDouble()
            }
        }.toFloat()

        val totalGap = gap * (entities.size - 1).coerceAtLeast(0)

        val fillCount = entities.count {
            it.get<UiLayout>()?.width == UiDimension.Fill
        }

        val remaining = (availableWidth - fixedWidth - totalGap)
            .coerceAtLeast(0.0f)

        val fillWidth = if (fillCount > 0) remaining / fillCount else 0.0f

        // Now arrange each child using its allocated width.
    }

    fun draw(entity: Entity) {
        val layout: UiLayout = entity.get() ?: return

        for (component in entity.components) {
            when (component) {
                is UiPanel -> {
                    drawRect(
                        layout.position,
                        layout.size,
                        component.background
                    )
                }

                is UiText -> {
                    when (val font = component.font) {
                        null -> Unit
                        else -> drawText(
                            component.text,
                            layout.position,
                            font,
                            component.scale,
                            component.color
                        )
                    }
                }

                else -> Unit
            }
        }

        for (entity in entity.entities) {
            draw(entity)
        }
    }

    fun drawRect(position: Vector2f, size: Vector2f, color: Vector4f) = Unit
    fun drawText(text: String, position: Vector2f, font: Font, size: Float, color: Vector4f) {

    }
}

fun scene(block: Scene.() -> Unit): Scene {
    return Scene().apply(block)
}
