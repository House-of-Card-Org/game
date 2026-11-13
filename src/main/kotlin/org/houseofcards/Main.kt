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
import org.joml.Vector4f
import org.lwjgl.glfw.GLFW.*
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

    lateinit var program: GlProgram
    lateinit var cubeMesh: Mesh
    lateinit var planeMesh: Mesh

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
            enable = true

            component(::UiRoot)

            entity {
                component(::UiLayout) {
                    this.direction = UiDirection.Vertical
                    this.gap = 20.0f
                    this.align = UiAlign.Center
                    this.justify = UiAlign.Center
                }
                component(::UiPanel)

                entity {
                    component(::UiLayout)
                    component(::UiText) {
                        this.text = "House of Cards"
                        this.font = font
                        this.scale = 2.5f
                    }
                }

                entity {
                    component(::UiLayout)
                    component(::UiText) {
                        this.text = "Settings"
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
                    component(::UiLayout)
                    component(::UiText) {
                        this.text = "New Game"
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
                    component(::UiLayout)
                    component(::UiText) {
                        this.text = "Exit Game"
                        this.font = font
                    }
                    component(::UiButton) {
                        this.action = { engine -> engine.interrupt() }
                    }
                }
            }
        }

        entitySettings = entity {
            component(::UiRoot)

            entity {
                component(::UiLayout) {
                    this.direction = UiDirection.Vertical
                    this.gap = 20.0f
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                }
                component(::UiPanel)

                entity {
                    component(::UiLayout) {
                        this.direction = UiDirection.Horizontal
                        this.width = UiDimension.Fill
                    }
                    component(::UiPanel)

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = "Back"
                            this.font = font
                        }
                        component(::UiButton) {
                            this.action = {
                                entityMain.enable = true
                                entitySettings.enable = false
                            }
                        }
                    }

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = "Settings"
                            this.font = font
                            this.scale = 2.0f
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
                            this.text = "TODO"
                            this.font = font
                        }
                    }
                }
            }
        }

        entityNewGame = entity {
            component(::UiRoot)

            entity {
                component(::UiLayout) {
                    this.direction = UiDirection.Vertical
                    this.gap = 20.0f
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                }
                component(::UiPanel)

                entity {
                    component(::UiLayout) {
                        this.direction = UiDirection.Horizontal
                        this.width = UiDimension.Fill
                    }
                    component(::UiPanel)

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = "Back"
                            this.font = font
                        }
                        component(::UiButton) {
                            this.action = {
                                entityMain.enable = true
                                entityNewGame.enable = false
                            }
                        }
                    }

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = "Select your Hero"
                            this.font = font
                            this.scale = 2.0f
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
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = "Hero 1"
                            this.font = font
                            this.scale = 1.5f
                        }
                        component(::UiButton) {
                            this.action = { println("select hero 1") }
                        }
                    }

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = "Hero 2"
                            this.font = font
                            this.scale = 1.5f
                        }
                        component(::UiButton) {
                            this.action = { println("select hero 2") }
                        }
                    }

                    entity {
                        component(::UiLayout)
                        component(::UiText) {
                            this.text = "Hero 3"
                            this.font = font
                            this.scale = 1.5f
                        }
                        component(::UiButton) {
                            this.action = { println("select hero 3") }
                        }
                    }
                }
            }
        }
    }

    val engine = engine {
        onStart { engine ->
            windowWidth = 1920
            windowHeight = 1080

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

            getSystemResourceAsStream("font/gothic3.ttf")?.use { font.load(it, 48) }
                ?: error("failed to get font resource")

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            program = program {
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

            cubeMesh = cube.generate()
            planeMesh = plane.generate()
        }

        onStop {
            program.close()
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

            program.bind {
                val a = windowWidth.toFloat() / windowHeight.toFloat()

                val projection = Matrix4f()
                projection.perspective(toRadians(90.0f), a, 0.01f, 100.0f)

                val model = Matrix4f()
                model.translate(0.0f, 0.0f, -2.0f)
                model.rotate(angleY.toFloat(), 0f, 1f, 0f)
                model.rotate(angleX.toFloat(), 1f, 0f, 0f)
                model.translate(-0.5f, -0.5f, -0.5f)

                program.uniform("u_projection", false, projection)
                program.uniform("u_model", false, model)

                program.uniform("u_bound", 0)
                program.uniform("u_color", Vector4f(1.0f))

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
            val gothicWrap = 200.0f
            val gothicSize = font.measure(gothic, gothicScale, gothicWrap)

            font.draw(
                windowWidth,
                windowHeight,
                text,
                0.0f,
                textSize.y,
                textScale,
            )

            font.draw(
                windowWidth,
                windowHeight,
                fps,
                0.0f,
                windowHeight.toFloat(),
                fpsScale,
            )

            program.bind {
                val projection = Matrix4f()
                projection.ortho2D(0.0f, windowWidth.toFloat(), 0.0f, windowHeight.toFloat())

                val model = Matrix4f()
                model.translate(
                    windowWidth * 0.5f - gothicSize.x * 0.5f,
                    windowHeight * 0.5f - gothicSize.y * 0.5f,
                    0.0f,
                )
                model.scale(gothicSize.x, gothicSize.y, 1.0f)

                program.uniform("u_bound", 0)
                program.uniform("u_color", Vector4f(1.0f, 1.0f, 1.0f, 0.5f))
                program.uniform("u_projection", false, projection)
                program.uniform("u_model", false, model)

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
                windowWidth,
                windowHeight,
                gothic,
                windowWidth * 0.5f - gothicSize.x * 0.5f,
                windowHeight * 0.5f + gothicSize.y * 0.5f,
                gothicScale,
                gothicWrap,
                Vector4f(1.0f, 0.0f, 0.0f, 1.0f),
            )

            glDisable(GL_BLEND)
        }

        onFrame { engine ->
            if (window.isKeyPress(GLFW_KEY_ESCAPE))
                window.shouldClose(true)

            if (window.isKeyHold(GLFW_KEY_LEFT))
                angleY -= engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyHold(GLFW_KEY_RIGHT))
                angleY += engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyHold(GLFW_KEY_UP))
                angleX -= engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyHold(GLFW_KEY_DOWN))
                angleX += engine.delta.toDouble(DurationUnit.SECONDS)

            if (window.isKeyPress(GLFW_KEY_U)) {
                if (active(ui))
                    disable(ui)
                else
                    enable(ui)
            }
        }

        enable(background)
        enable(scene)
    }

    engine.use(Engine::run)
}
