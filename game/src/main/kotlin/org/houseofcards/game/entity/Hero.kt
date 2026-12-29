package org.houseofcards.game.entity

import org.houseofcards.core.Engine
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.houseofcards.game.model.MCard
import org.houseofcards.game.model.MRunState
import org.joml.Vector4f

fun selectCards(
    cards: List<MCard>,
    amount: Int,
    buckets: Int = 5,
): Set<String> {
    val groups = cards.groupBy {
        (it.level.coerceIn(0.0f, 1.0f) * buckets)
            .toInt()
            .coerceAtMost(buckets - 1)
    }

    val result = mutableSetOf<String>()

    val shuffledGroups = groups.mapValues { (_, cards) -> cards.shuffled() }

    var index = 0

    while (result.size < amount) {
        var found = false

        for (bucket in 0 until buckets) {
            val group = shuffledGroups[bucket].orEmpty()

            if (index < group.size && result.size < amount) {
                result.add(group[index].id)
                found = true
            }
        }

        if (!found)
            break

        index++
    }

    return result
}

context(context: SceneContext)
fun SceneBuilder.EntityBuilder.hero(id: String) {
    val hero = context.heroes.single { it.id == id }

    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.minHeight = UiDimension.Fixed(400.0f)
        this.padding = UiInset(20.0f)
        this.align = UiAlign.CENTER
        this.justify = UiAlign.CENTER
        this.direction = UiDirection.VERTICAL
    }
    val button = component(::UiButton) {
        this.action = {
            context.transitionGame(context.menuDeck)

            context.state.dirty = true
            context.state.run = MRunState(hero.id).also {
                it.player.stash += selectCards(hero.cards, 16)
            }
            context.state.round = null
        }
    }

    component(::UiPanel) {
        this.background = {
            when {
                button.getPressed() -> Vector4f(0.3f)
                button.getHovered() -> Vector4f(0.5f)
                else -> Vector4f(0.2f)
            }
        }
    }
    component(::UiSprite) {
        this.sprite = { hero.poster?.let(context.sprites::get) }
        this.frame = {
            val engine = contextOf<Engine>()

            (engine.time.inWholeMilliseconds / 80L).toInt()
        }
        this.mode = UiSprite.Mode.FIT
        this.align = UiSprite.Axis(
            UiSprite.Align.CENTER,
            UiSprite.Align.END,
        )
    }

    entity {
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Fill
        }
        component(::UiSprite) {
            this.sprite = { hero.symbol?.let(context.sprites::get) }
            this.frame = {
                val engine = contextOf<Engine>()

                (engine.time.inWholeMilliseconds / 80L).toInt()
            }
            this.mode = UiSprite.Mode.FIT
            this.align = UiSprite.Axis(
                UiSprite.Align.CENTER,
                UiSprite.Align.CENTER,
            )
        }
    }

    entity {
        component(::UiFlexLayout) {
            this.maxWidth = UiDimension.Fixed(300.0f)
        }
        component(::UiText) {
            this.text = { context.locale.label(hero.id) }
            this.font = { context.titleFont }
            this.scale = 1.0f
        }
    }
}
