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
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL45.*
import org.lwjgl.system.MemoryUtil.NULL
import java.lang.ClassLoader.getSystemResourceAsStream
import kotlin.time.DurationUnit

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

    val cube = getSystemResourceAsStream("object/cube.obj")?.use { ObjectFile.load(it) }
    requireNotNull(cube)

    val plane = getSystemResourceAsStream("object/plane.obj")?.use { ObjectFile.load(it) }
    requireNotNull(plane)

    lateinit var primaryProgram: GlProgram
    lateinit var flatProgram: GlProgram

    lateinit var cubeMesh: Mesh
    lateinit var planeMesh: Mesh

    lateinit var engine: Engine
    lateinit var window: Window

    var windowWidth = 0
    var windowHeight = 0

    val font = Font()

    var angleX = 0.0
    var angleY = 0.0

    val sceneMenu = scene {
        lateinit var entityMain: Entity
        lateinit var entitySettings: Entity
        lateinit var entityNewGame: Entity

        entityMain = entity {
            component(::UiRoot)
            component(::UiLayout) {
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
                this.align = UiAlign.Center
                this.justify = UiAlign.Center
                this.padding = UiInset(20.0f)
            }
            component(::UiPanel) {
                this.background = getter(Vector4f(0.0f, 0.0f, 0.0f, 0.5f))
            }

            entity {
                component(::UiLayout) {
                    this.padding = UiInset(bottom = 20.0f)
                }
                component(::UiText) {
                    this.text = getter("House of Cards")
                    this.font = font
                    this.scale = 2.5f
                }
            }

            entity {
                component(::UiLayout) {
                    this.padding = UiInset(bottom = 40.0f)
                }
                component(::UiText) {
                    this.text = getter { "FPS: ${engine.frequency}" }
                    this.font = font
                    this.scale = 0.5f
                }
            }

            entity {
                component(::UiLayout) {
                    this.padding = UiInset(20.0f)
                }
                component(::UiPanel) {
                    this.background = getter {
                        if (this.entity.get<UiButton>()!!.hovered)
                            Vector4f(0.5f)
                        else
                            Vector4f(0.2f)
                    }
                }
                component(::UiText) {
                    this.text = getter("New Game")
                    this.font = font
                }
                component(::UiButton) {
                    this.action = {
                        entityMain.enable = false
                        entityNewGame.enable = true
                    }
                }
            }

            entity {
                component(::UiLayout) {
                    this.padding = UiInset(20.0f)
                }
                component(::UiPanel) {
                    this.background = getter {
                        if (this.entity.get<UiButton>()!!.hovered)
                            Vector4f(0.5f)
                        else
                            Vector4f(0.2f)
                    }
                }
                component(::UiText) {
                    this.text = getter("Settings")
                    this.font = font
                }
                component(::UiButton) {
                    this.action = {
                        entityMain.enable = false
                        entitySettings.enable = true
                    }
                }
            }

            entity {
                component(::UiLayout) {
                    this.padding = UiInset(20.0f)
                }
                component(::UiPanel) {
                    this.background = getter {
                        if (this.entity.get<UiButton>()!!.hovered)
                            Vector4f(0.5f)
                        else
                            Vector4f(0.2f)
                    }
                }
                component(::UiText) {
                    this.text = getter("Exit Game")
                    this.font = font
                }
                component(::UiButton) {
                    this.action = { engine -> engine.interrupt() }
                }
            }
        }

        entityNewGame = entity {
            this.enable = false

            component(::UiRoot)
            component(::UiLayout) {
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(20.0f)
            }
            component(::UiPanel) {
                this.background = getter(Vector4f(0.0f, 0.0f, 0.0f, 0.5f))
            }

            entity {
                component(::UiLayout) {
                    this.direction = UiDirection.Horizontal
                    this.width = UiDimension.Fill
                    this.justify = UiAlign.SpaceBetween
                }

                entity {
                    component(::UiLayout)
                    component(::UiText) {
                        this.text = getter("Select your Hero")
                        this.font = font
                        this.scale = 2.0f
                    }
                }

                entity {
                    component(::UiLayout) {
                        this.padding = UiInset(20.0f)
                    }
                    component(::UiPanel) {
                        this.background = getter {
                            if (this.entity.get<UiButton>()!!.hovered)
                                Vector4f(0.5f)
                            else
                                Vector4f(0.2f)
                        }
                    }
                    component(::UiText) {
                        this.text = getter("Back")
                        this.font = font
                    }
                    component(::UiButton) {
                        this.action = {
                            entityMain.enable = true
                            entityNewGame.enable = false
                        }
                    }
                }
            }

            entity {
                component(::UiLayout) {
                    this.direction = UiDirection.Horizontal
                    this.gap = 20.0f
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                }
                component(::UiPanel)

                entity {
                    component(::UiLayout) {
                        this.padding = UiInset(20.0f)
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                        this.justify = UiAlign.Center
                        this.align = UiAlign.Center
                    }
                    component(::UiPanel) {
                        this.background = getter {
                            if (this.entity.get<UiButton>()!!.hovered)
                                Vector4f(0.5f)
                            else
                                Vector4f(0.2f)
                        }
                    }
                    component(::UiButton) {
                        this.action = { println("select hero 1") }
                    }

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = getter("Hero 1")
                            this.font = font
                            this.scale = 1.5f
                        }
                    }
                }

                entity {
                    component(::UiLayout) {
                        this.padding = UiInset(20.0f)
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                        this.justify = UiAlign.Center
                        this.align = UiAlign.Center
                    }
                    component(::UiPanel) {
                        this.background = getter {
                            if (this.entity.get<UiButton>()!!.hovered)
                                Vector4f(0.5f)
                            else
                                Vector4f(0.2f)
                        }
                    }
                    component(::UiButton) {
                        this.action = { println("select hero 2") }
                    }

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = getter("Hero 2")
                            this.font = font
                            this.scale = 1.5f
                        }
                    }
                }

                entity {
                    component(::UiLayout) {
                        this.padding = UiInset(20.0f)
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                        this.justify = UiAlign.Center
                        this.align = UiAlign.Center
                    }
                    component(::UiPanel) {
                        this.background = getter {
                            if (this.entity.get<UiButton>()!!.hovered)
                                Vector4f(0.5f)
                            else
                                Vector4f(0.2f)
                        }
                    }
                    component(::UiButton) {
                        this.action = { println("select hero 3") }
                    }

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = getter("Hero 3")
                            this.font = font
                            this.scale = 1.5f
                        }
                    }
                }
            }
        }

        entitySettings = entity {
            this.enable = false

            component(::UiRoot)
            component(::UiLayout) {
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(20.0f)
            }
            component(::UiPanel) {
                this.background = getter(Vector4f(0.0f, 0.0f, 0.0f, 0.5f))
            }

            entity {
                component(::UiLayout) {
                    this.direction = UiDirection.Horizontal
                    this.width = UiDimension.Fill
                    this.justify = UiAlign.SpaceBetween
                }
                component(::UiPanel)

                entity {
                    component(::UiLayout)
                    component(::UiText) {
                        this.text = getter("Settings")
                        this.font = font
                        this.scale = 2.0f
                    }
                }

                entity {
                    component(::UiLayout) {
                        this.padding = UiInset(20.0f)
                    }
                    component(::UiPanel) {
                        this.background = getter {
                            if (this.entity.get<UiButton>()!!.hovered)
                                Vector4f(0.5f)
                            else
                                Vector4f(0.2f)
                        }
                    }
                    component(::UiText) {
                        this.text = getter("Back")
                        this.font = font
                    }
                    component(::UiButton) {
                        this.action = {
                            entityMain.enable = true
                            entitySettings.enable = false
                        }
                    }
                }
            }

            entity {
                component(::UiLayout) {
                    this.direction = UiDirection.Vertical
                    this.gap = 20.0f
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                }
                component(::UiPanel)

                entity {
                    component(::UiLayout)
                    component(::UiText) {
                        this.text = getter("TODO")
                        this.font = font
                    }
                }
            }
        }
    }

    engine = engine {
        onStart { engine ->
            windowWidth = 1000
            windowHeight = 600

            window = engine.window(windowWidth, windowHeight, "Hello world!") {
                setSwapInterval(1)
                createCapabilities()

                glViewport(0, 0, windowWidth, windowHeight)

                glEnable(GL_MULTISAMPLE)

                setSizeCallback { width, height ->
                    glViewport(0, 0, width, height)

                    windowWidth = width
                    windowHeight = height
                }

                show()
            }

            getSystemResourceAsStream("font/gothic3.ttf")?.use { font.load(it, 64, 0.5f) }
                ?: error("failed to get font resource")

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            primaryProgram = program {
                attach(GlShader.Type.Vertex) {
                    val string = getSystemResourceAsStream("shader/primary.vertex.glsl")
                        ?.use { it.bufferedReader().readText() }
                        ?: error("failed to get shader resource")

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = getSystemResourceAsStream("shader/primary.fragment.glsl")
                        ?.use { it.bufferedReader().readText() }
                        ?: error("failed to get shader resource")

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            flatProgram = program {
                attach(GlShader.Type.Vertex) {
                    val string = getSystemResourceAsStream("shader/primary.vertex.glsl")
                        ?.use { it.bufferedReader().readText() }
                        ?: error("failed to get shader resource")

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = getSystemResourceAsStream("shader/flat.fragment.glsl")
                        ?.use { it.bufferedReader().readText() }
                        ?: error("failed to get shader resource")

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            cubeMesh = cube.generate()
            planeMesh = plane.generate()
        }

        onStop {
            primaryProgram.close()
            flatProgram.close()

            cubeMesh.close()
            planeMesh.close()

            font.close()
        }

        val background = layer {
            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)
            glClearDepthf(1.0f)

            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }

        val scene = layer {
            glEnable(GL_BLEND)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            primaryProgram.bind {
                val a = windowWidth.toFloat() / windowHeight.toFloat()

                val projection = Matrix4f()
                projection.perspective(toRadians(90.0f), a, 0.01f, 100.0f)

                val model = Matrix4f()
                model.translate(0.0f, 0.0f, -2.0f)
                model.rotate(angleY.toFloat(), 0f, 1f, 0f)
                model.rotate(angleX.toFloat(), 1f, 0f, 0f)
                model.translate(-0.5f, -0.5f, -0.5f)

                primaryProgram.uniform("u_projection", false, projection)
                primaryProgram.uniform("u_model", false, model)

                primaryProgram.uniform("u_bound", 0)
                primaryProgram.uniform("u_color", Vector4f(1.0f))

                cubeMesh.bind {
                    glDrawElements(
                        GL_TRIANGLES,
                        cubeMesh.count,
                        GL_UNSIGNED_INT,
                        NULL,
                    )
                }
            }

            glDisable(GL_BLEND)
            glDisable(GL_DEPTH_TEST)
            glDisable(GL_CULL_FACE)
        }

        val ui = layer { engine ->
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            val text = "Héllo Wörld!"
            val textScale = 0.5f
            val textSize = font.measure(text, textScale)

            val fps = "FPS: ${engine.frequency}"
            val fpsScale = 0.5f

            val gothic = "This is Gothic 3"
            val gothicScale = 1.0f
            val gothicWrap = 0.5f * windowWidth
            val gothicSize = font.measure(gothic, gothicScale, gothicWrap)

            font.draw(
                windowWidth.toFloat(),
                windowHeight.toFloat(),
                text,
                0.0f,
                windowHeight.toFloat() - textSize.y,
                textScale,
            )

            font.draw(
                windowWidth.toFloat(),
                windowHeight.toFloat(),
                fps,
                0.0f,
                0.0f,
                fpsScale,
            )

            flatProgram.bind {
                val projection = Matrix4f()
                projection.ortho2D(0.0f, windowWidth.toFloat(), windowHeight.toFloat(), 0.0f)

                val model = Matrix4f()
                model.translate(
                    windowWidth * 0.5f - gothicSize.x * 0.5f,
                    windowHeight * 0.5f - gothicSize.y * 0.5f,
                    0.0f,
                )
                model.scale(gothicSize.x, gothicSize.y, 1.0f)

                flatProgram.uniform("u_projection", false, projection)
                flatProgram.uniform("u_model", false, model)

                flatProgram.uniform("u_color", Vector4f(0.0f, 0.0f, 0.0f, 0.5f))

                planeMesh.bind {
                    glDrawElements(
                        GL_TRIANGLES,
                        planeMesh.count,
                        GL_UNSIGNED_INT,
                        NULL,
                    )
                }
            }

            font.draw(
                windowWidth.toFloat(),
                windowHeight.toFloat(),
                gothic,
                windowWidth * 0.5f - gothicSize.x * 0.5f,
                windowHeight * 0.5f - gothicSize.y * 0.5f,
                gothicScale,
                gothicWrap,
                Vector4f(1.0f, 0.0f, 0.0f, 1.0f),
            )

            glDisable(GL_BLEND)
        }

        val menu = layer { engine ->
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            val viewport = Vector2f(windowWidth.toFloat(), windowHeight.toFloat())

            val cursor = window.getCursorPosition()
            val click = window.isMouseDown(GLFW.GLFW_MOUSE_BUTTON_LEFT)

            sceneMenu.layout(viewport)
            sceneMenu.interact(engine, cursor, click)
            sceneMenu.draw(
                flatProgram,
                planeMesh,
                viewport,
            )

            glDisable(GL_BLEND)
        }

        onFrame { engine ->
            if (window.isKeyPress("escape"))
                window.shouldClose(true)

            if (window.isKeyHold("left"))
                angleY -= engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyHold("right"))
                angleY += engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyHold("up"))
                angleX -= engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyHold("down"))
                angleX += engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyPress("u")) {
                if (active(ui))
                    disable(ui)
                else
                    enable(ui)
            }

            if (window.isKeyPress("x")) {
                if (active(menu))
                    disable(menu)
                else
                    enable(menu)
            }
        }

        enable(background)
        enable(scene)
        enable(menu)
    }

    engine.use(Engine::run)
}
