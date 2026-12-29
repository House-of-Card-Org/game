package org.houseofcards.game.scene

import org.houseofcards.core.button
import org.houseofcards.core.ecs.EntityId
import org.houseofcards.core.scene.SceneBuilder
import org.houseofcards.core.ui.*
import org.houseofcards.game.SceneContext
import org.houseofcards.game.model.MRoundState
import org.joml.Vector4f

context(context: SceneContext)
fun SceneBuilder.menuDeck(): EntityId = entity {
    this.enable = false

    component(::UiRoot)
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.padding = UiInset(20.0f)
        this.direction = UiDirection.VERTICAL
        this.align = UiAlign.CENTER
        this.gap = 20.0f
    }
    component(::UiPanel) {
        this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
    }

    entity {
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.direction = UiDirection.HORIZONTAL
            this.align = UiAlign.CENTER
            this.justify = UiAlign.SPACE_BETWEEN
        }

        entity {
            component(::UiFlexLayout)
            component(::UiText) {
                this.text = { "Your Stash" }
                this.font = { context.titleFont }
                this.scale = 2.0f
            }
        }

        entity {
            button(
                text = { context.locale.menuBack },
                font = { context.textFont },
            ) { context.sceneState.enable(context.menuExit, true) }
        }
    }

    entity {
        component(::UiScrollLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Fill
            this.direction = UiDirection.VERTICAL
            this.maxWidth = UiDimension.Fixed(1260.0f)
        }

        entity {
            component(::UiGridLayout) {
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.columns = UiGridColumns.Adaptive(300.0f)
                this.gap.set(20.0f)
            }

            when (val state = context.state.run) {
                null -> Unit
                else -> for (card in state.player.stash) {
                    entity {
                        component(::UiFlexLayout) {
                            this.width = UiDimension.Fill
                            this.height = UiDimension.Fill
                            this.minHeight = UiDimension.Fixed(400.0f)
                            this.align = UiAlign.CENTER
                            this.justify = UiAlign.CENTER
                            this.padding = UiInset(20.0f)
                        }
                        component(::UiPanel) {
                            this.background = { Vector4f(0.2f) }
                        }

                        entity {
                            component(::UiFlexLayout) {
                                this.maxWidth = UiDimension.Fixed(300.0f)
                            }
                            component(::UiText) {
                                this.text = { context.locale.label(state.hero, card) }
                                this.font = { context.titleFont }
                                this.scale = 1.0f
                            }

                            // TODO: add button for (de-)selecting card for deck
                        }
                    }
                }
            }
        }
    }

    entity {
        component(::UiFlexLayout) {
            this.width = UiDimension.Fill
            this.height = UiDimension.Auto
            this.direction = UiDirection.HORIZONTAL
            this.align = UiAlign.CENTER
            this.justify = UiAlign.END
        }

        entity {
            button(
                text = { "Start Round" },
                font = { context.titleFont },
            ) {
                // TODO: only proceed if between 16 and 32 cards are selected
                // TODO: randomly select enemy cards that are not in our stash or deck, except if there are otherwise not enough cards left for the enemy

                context.transitionGame(context.menuArena)

                context.state.dirty = true
                context.state.round = MRoundState().also {
                    it.player.deck
                    it.enemy.deck
                }
            }
        }
    }
}
