package org.houseofcards.game

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.core.*
import org.houseofcards.core.gl.program
import org.houseofcards.core.gl.shader
import org.houseofcards.core.resource.*
import org.houseofcards.core.scene.scene
import org.houseofcards.game.model.MApplicationState
import org.houseofcards.game.model.MHero
import org.houseofcards.game.scene.*
import org.joml.Matrix4f
import org.joml.Vector4f
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL13.GL_MULTISAMPLE
import org.lwjgl.opengl.GL14.GL_FUNC_ADD
import org.lwjgl.opengl.GL14.glBlendEquation
import org.lwjgl.opengl.GL41.glClearDepthf
import org.lwjgl.opengl.GL43.GL_DEBUG_OUTPUT
import org.lwjgl.opengl.GL43.GL_DEBUG_OUTPUT_SYNCHRONOUS
import org.lwjgl.opengl.GLUtil.setupDebugMessageCallback
import org.lwjgl.system.MemoryUtil.NULL
import kotlin.time.DurationUnit

class GamePlugin : Plugin {

    enum class Cursor {
        NORMAL,
        HOVER,
        SCROLL,
    }

    lateinit var state: MApplicationState

    lateinit var cursorNormal: Sprite
    lateinit var cursorHover: Sprite
    lateinit var cursorScroll: Sprite

    var cursor = Cursor.NORMAL

    var layerBackground: Int = -1
    var layerCube: Int = -1
    var layerMenu: Int = -1
    var layerCursor: Int = -1

    context(engine: Engine)
    override fun entry() {
        SteamAPI.loadLibraries(SteamLibraryLoaderLwjgl3())

        if (SteamAPI.init()) {
            if (SteamAPI.restartAppIfNecessary(480)) {
                println("Steam requested app to restart.")
                return
            }

            if (SteamAPI.isSteamRunning()) {
                println("This app is running with Steam!")
            }
        }

        state = MApplicationState.load()

        val locales = engine.resources<LocaleResource>()
            .map(LocaleResource::descriptor)
            .associateBy(LocaleResource.Descriptor::id)
        val heroes = engine.resources<DataResource>("hero.")
            .map(DataResource::raw)
            .map { it.fromJson<MHero>() }

        val locale = LocaleMap(locales.getValue("de-DE").values)

        val context = SceneContext(
            locale,
            heroes,
            state,
        ).apply {
            sceneDataMenu = scene {
                menuMain = menuMain()
                menuNewGame = menuNewGame()
                menuSettings = menuSettings()
                menuCredits = menuCredits()
            }

            sceneDataGame = scene {}

            transitionMenu(menuMain)
        }

        var angleX = 0.0
        var angleY = 0.0

        engine.onStart {
            window.setSwapInterval(0)
            window.createCapabilities()

            setupDebugMessageCallback()

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            glEnable(GL_MULTISAMPLE)

            window.show()

            cursorNormal = engine.resource<DrawableResource>("cursor.10").load(::spriteAlpha)
            cursorHover = engine.resource<DrawableResource>("cursor.11").load(::spriteAlpha)
            cursorScroll = engine.resource<DrawableResource>("cursor.12").load(::spriteAlpha)

            window.onPointer { location, delta, button, action ->
                val scrolling: Boolean
                val interacting: Boolean

                context(
                    when {
                        state.inGame -> context.sceneDataGame
                        else -> context.sceneDataMenu
                    },
                    context.sceneState,
                ) {
                    scrolling = Layout.scroll(location, delta)
                    interacting = Layout.interact(location, button, action)
                }

                cursor = when {
                    interacting -> Cursor.HOVER
                    scrolling -> Cursor.SCROLL
                    else -> Cursor.NORMAL
                }
            }

            mesh["cube"] = resource<ObjectResource>("cube").load(::mesh)

            val primaryVertexShader = resource<ShaderResource>("primary-vertex").load(::shader)
            val primaryFragmentShader = resource<ShaderResource>("primary-fragment").load(::shader)

            program["shaded"] = program {
                attach(primaryVertexShader)
                attach(primaryFragmentShader)

                link()
                validate()
            }

            primaryVertexShader.close()
            primaryFragmentShader.close()

            context.titleFont = resource<FontResource>("astro-space").load()
            context.textFont = resource<FontResource>("montserrat").load()

            context.sprites = setOf(
                "player.idle",
                "player.run",
                "player.roll",
                "player.crouch-walk",
                "player.attack-no-movement",
                "player.attack-combo-no-movement",
                "fire.03",
            ).associateWith { resource<DrawableResource>(it).load(::sprite) }
        }

        engine.onFrame {
            glViewport(0, 0, window.viewport.x, window.viewport.y)

            angleX += delta.toDouble(DurationUnit.SECONDS) * 0.23f
            angleY += delta.toDouble(DurationUnit.SECONDS) * 0.57f

            context.doTransitions()

            if (state.dirty) {
                state.dirty = false

                disableAll()

                when {
                    state.inGame -> {
                        enable(layerBackground)
                        enable(layerMenu)
                        enable(layerCursor)

                        context.apply {
                            sceneDataGame = scene {
                                menuDeck = menuDeck()
                                menuArena = menuArena()
                                menuPause = menuPause()
                                menuExit = menuExit()
                            }

                            when {
                                state.inRound -> transitionGame(menuArena)
                                state.inRun -> transitionGame(menuDeck)
                                else -> Unit
                            }
                        }
                    }

                    else -> {
                        enable(layerBackground)
                        enable(layerCube)
                        enable(layerMenu)
                        enable(layerCursor)
                    }
                }
            }
        }

        engine.onStop {
            mesh["cube"].close()
            program["shaded"].close()

            context.titleFont.close()
            context.textFont.close()

            for ((_, sprite) in context.sprites)
                sprite.close()

            cursorNormal.close()
            cursorHover.close()
            cursorScroll.close()
        }

        layerBackground = engine.layer {
            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)
            glClearDepthf(1.0f)

            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }

        layerCube = engine.layer {
            glEnable(GL_BLEND)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            program["shaded"].bind { program ->
                program.uniform(
                    "u_model",
                    false,
                    Matrix4f()
                        .translate(0.0f, 0.0f, -2.0f)
                        .rotate(angleY.toFloat(), 0f, 1f, 0f)
                        .rotate(angleX.toFloat(), 1f, 0f, 0f)
                        .translate(-0.5f, -0.5f, -0.5f),
                )
                program.uniform(
                    "u_projection",
                    false,
                    window.perspectiveProjection,
                )

                program.uniform("u_bound", 0)
                program.uniform("u_color", Vector4f(1.0f))

                mesh["cube"].bind { _, mesh ->
                    glDrawElements(
                        GL_TRIANGLES,
                        mesh.count,
                        GL_UNSIGNED_INT,
                        NULL,
                    )
                }
            }

            glDisable(GL_BLEND)
            glDisable(GL_DEPTH_TEST)
            glDisable(GL_CULL_FACE)
        }

        layerMenu = engine.layer {
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            context(
                when {
                    state.inGame -> context.sceneDataGame
                    else -> context.sceneDataMenu
                },
                context.sceneState,
            ) {
                Layout.layout()
                Layout.draw()
            }

            glDisable(GL_BLEND)
        }

        layerCursor = engine.layer {
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            val position = window.cursorPosition
            val sprite = when (cursor) {
                Cursor.NORMAL -> cursorNormal
                Cursor.HOVER -> cursorHover
                Cursor.SCROLL -> cursorScroll
            }

            program.flat.bind { program ->
                program.uniform(
                    "u_model",
                    false,
                    Matrix4f()
                        .translate(
                            position.x - 24.0f,
                            position.y - 24.0f,
                            0.0f,
                        )
                        .scale(
                            48.0f,
                            48.0f,
                            1.0f,
                        ),
                )
                program.uniform(
                    "u_projection",
                    false,
                    engine.window.viewportProjection,
                )

                program.uniform("u_bound", 1)
                program.uniform("u_color", Vector4f(1.0f))

                sprite.atlas.bind(0) {
                    sprite.frames[0].bind { _, mesh ->
                        glDrawElements(
                            GL_TRIANGLES,
                            mesh.count,
                            GL_UNSIGNED_INT,
                            NULL,
                        )
                    }
                }
            }

            glDisable(GL_BLEND)
        }
    }

    context(engine: Engine)
    override fun close() {
        state.store()
    }
}
