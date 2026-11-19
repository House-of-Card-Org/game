package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.*
import org.houseofcards.engine.ecs.*
import org.houseofcards.engine.gl.GlProgram
import org.houseofcards.engine.gl.GlShader
import org.houseofcards.engine.gl.program
import org.joml.Math.toRadians
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector4f
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL45.*
import org.lwjgl.opengl.GLUtil
import org.lwjgl.system.MemoryUtil.NULL
import kotlin.time.DurationUnit

fun Entity.hero(text: String, font: Font) {
    lateinit var button: UiButton

    component(::UiFlexLayout) {
        this.padding = UiInset(20.0f)
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.minHeight = UiDimension.Fixed(400.0f)
        this.justify = UiAlign.Center
        this.align = UiAlign.Center
    }
    component(::UiPanel) {
        this.background = {
            when {
                button.pressed -> Vector4f(0.3f)
                button.hovered -> Vector4f(0.5f)
                else -> Vector4f(0.2f)
            }
        }
    }
    button = component(::UiButton) {
        this.action = { println("select $text") }
    }

    entity {
        component(::UiFlexLayout)
        component(::UiText) {
            this.text = { text }
            this.font = font
            this.scale = 1.5f
        }
    }
}

fun main() {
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

    val gothic3Font = Font()
    val montserratFont = Font()

    val sceneMenu = scene {
        lateinit var entityMain: Entity
        lateinit var entitySettings: Entity
        lateinit var entityNewGame: Entity

        entityMain = entity {
            component(::UiRoot)
            component(::UiFlexLayout) {
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
                this.align = UiAlign.Center
                this.justify = UiAlign.Center
                this.padding = UiInset(20.0f)
            }
            component(::UiPanel) {
                this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
            }

            entity {
                component(::UiFlexLayout) {
                    this.padding = UiInset(bottom = 20.0f)
                }
                component(::UiText) {
                    this.text = { "House of Cards" }
                    this.font = gothic3Font
                    this.scale = 2.5f
                }
            }

            entity {
                component(::UiFlexLayout) {
                    this.padding = UiInset(bottom = 40.0f)
                }
                component(::UiText) {
                    this.text = { engine -> "FPS: ${engine.frequency}" }
                    this.font = montserratFont
                    this.scale = 0.5f
                }
            }

            entity {
                button({ "New Game" }, montserratFont) {
                    entityMain.enable = false
                    entityNewGame.enable = true
                }
            }

            entity {
                button({ "Settings" }, montserratFont) {
                    entityMain.enable = false
                    entitySettings.enable = true
                }
            }

            entity {
                button({ "Exit Game" }, montserratFont) { engine ->
                    engine.interrupt()
                }
            }
        }

        entityNewGame = entity {
            this.enable = false

            component(::UiRoot)
            component(::UiFlexLayout) {
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(20.0f)
            }
            component(::UiPanel) {
                this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
            }

            entity {
                component(::UiFlexLayout) {
                    this.direction = UiDirection.Horizontal
                    this.width = UiDimension.Fill
                    this.justify = UiAlign.SpaceBetween
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "Select your Hero" }
                        this.font = gothic3Font
                        this.scale = 2.0f
                    }
                }

                entity {
                    button({ "Back" }, montserratFont) {
                        entityMain.enable = true
                        entityNewGame.enable = false
                    }
                }
            }

            entity {
                component(::UiScrollLayout) {
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                    this.direction = UiDirection.Vertical
                }

                entity {
                    component(::UiGridLayout) {
                        this.columns = 3
                        this.gap.set(20.0f)
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                    }

                    for (i in 0 until 24) {
                        entity {
                            hero("Hero ${i + 1}", gothic3Font)
                        }
                    }
                }
            }
        }

        entitySettings = entity {
            this.enable = false

            component(::UiRoot)
            component(::UiFlexLayout) {
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(20.0f)
            }
            component(::UiPanel) {
                this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
            }

            entity {
                component(::UiFlexLayout) {
                    this.direction = UiDirection.Horizontal
                    this.width = UiDimension.Fill
                    this.justify = UiAlign.SpaceBetween
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "Settings" }
                        this.font = gothic3Font
                        this.scale = 2.0f
                    }
                }

                entity {
                    button({ "Back" }, montserratFont) {
                        entityMain.enable = true
                        entitySettings.enable = false
                    }
                }
            }

            entity {
                component(::UiFlexLayout) {
                    this.direction = UiDirection.Vertical
                    this.gap = 20.0f
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "TODO" }
                        this.font = montserratFont
                    }
                }
            }
        }
    }

    val engine = engine {
        lateinit var programPrimary: GlProgram
        lateinit var programFont: GlProgram
        lateinit var programFlat: GlProgram

        lateinit var meshCube: Mesh
        lateinit var meshPlane: Mesh

        lateinit var window: Window

        var windowWidth = 0
        var windowHeight = 0

        var angleX = 0.0
        var angleY = 0.0

        onStart {
            windowWidth = 1200
            windowHeight = 800

            window = window(windowWidth, windowHeight, "Hello world!") {
                setSwapInterval(1)
                createCapabilities()

                glEnable(GL_DEBUG_OUTPUT)
                glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

                GLUtil.setupDebugMessageCallback()

                glEnable(GL_MULTISAMPLE)

                glViewport(0, 0, windowWidth, windowHeight)

                setSizeCallback { width, height ->
                    glViewport(0, 0, width, height)

                    windowWidth = width
                    windowHeight = height
                }

                show()
            }

            window.onPointer { location, delta, button, action ->
                val viewport = Vector2f(windowWidth.toFloat(), windowHeight.toFloat())

                sceneMenu.scroll(
                    viewport,
                    location,
                    delta,
                )
                sceneMenu.interact(
                    this,
                    viewport,
                    location,
                    button,
                    action,
                )
            }

            val objectCube = resource("object.cube")
                .load()
                .use { ObjectFile.load(it) }
            val objectPlane = resource("object.plane")
                .load()
                .use { ObjectFile.load(it) }

            programPrimary = program {
                attach(GlShader.Type.Vertex) {
                    val string = resource("shader.primary.vertex")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.primary.fragment")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            programFont = program {
                attach(GlShader.Type.Vertex) {
                    val string = resource("shader.font.vertex")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.font.fragment")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            programFlat = program {
                attach(GlShader.Type.Vertex) {
                    val string = resource("shader.primary.vertex")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.flat.fragment")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            meshCube = objectCube.generate()
            meshPlane = objectPlane.generate()

            resource("font.gothic3")
                .load()
                .use { gothic3Font.load(programFont, it, 64, 0.5f) }

            resource("font.montserrat")
                .load()
                .use { montserratFont.load(programFont, it, 64, 0.5f) }
        }

        onStop {
            programPrimary.close()
            programFont.close()
            programFlat.close()

            meshCube.close()
            meshPlane.close()

            gothic3Font.close()
            montserratFont.close()
        }

        val layerBackground = layer {
            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)
            glClearDepthf(1.0f)

            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }

        val layerCube = layer {
            glEnable(GL_BLEND)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            programPrimary.bind {
                val a = windowWidth.toFloat() / windowHeight.toFloat()

                val projection = Matrix4f()
                projection.perspective(toRadians(90.0f), a, 0.01f, 100.0f)

                val model = Matrix4f()
                model.translate(0.0f, 0.0f, -2.0f)
                model.rotate(angleY.toFloat(), 0f, 1f, 0f)
                model.rotate(angleX.toFloat(), 1f, 0f, 0f)
                model.translate(-0.5f, -0.5f, -0.5f)

                programPrimary.uniform("u_projection", false, projection)
                programPrimary.uniform("u_model", false, model)

                programPrimary.uniform("u_bound", 0)
                programPrimary.uniform("u_color", Vector4f(1.0f))

                meshCube.bind {
                    glDrawElements(
                        GL_TRIANGLES,
                        meshCube.count,
                        GL_UNSIGNED_INT,
                        NULL,
                    )
                }
            }

            glDisable(GL_BLEND)
            glDisable(GL_DEPTH_TEST)
            glDisable(GL_CULL_FACE)
        }

        val layerMenu = layer {
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            val viewport = Vector2f(windowWidth.toFloat(), windowHeight.toFloat())

            sceneMenu.layout(
                this,
                viewport,
            )
            sceneMenu.draw(
                this,
                programFlat,
                meshPlane,
                viewport,
            )

            glDisable(GL_BLEND)
        }

        onFrame {
            angleX += delta.toDouble(DurationUnit.SECONDS) * 0.23f
            angleY += delta.toDouble(DurationUnit.SECONDS) * 0.57f
        }

        enable(layerBackground)
        enable(layerCube)
        enable(layerMenu)
    }

    engine.use(Engine::run)
}
