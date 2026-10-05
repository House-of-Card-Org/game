package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.*
import org.houseofcards.engine.gl.GlProgram
import org.houseofcards.engine.gl.GlShader
import org.houseofcards.engine.gl.program
import org.joml.Math.toRadians
import org.joml.Matrix4f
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

    lateinit var font: Font

    var angleX = 0.0
    var angleY = 0.0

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

            font = getSystemResourceAsStream("font/gothic3.ttf")?.use { font(it, 24) }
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
            val rect = font.measure(
                text,
                0.0f,
                0.0f,
                1.0f,
            )

            program.bind {
                val projection = Matrix4f()
                projection.ortho2D(0.0f, windowWidth.toFloat(), 0.0f, windowHeight.toFloat())

                val model = Matrix4f()
                model.translate(rect.left, rect.top, 0.0f)
                model.scale(rect.width, rect.height, 1.0f)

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
                text,
                0.0f,
                0.0f,
                1.0f,
            )

            font.draw(
                windowWidth,
                windowHeight,
                "FPS: ${engine.frequency}",
                0.0f,
                windowHeight - 32.0f,
                1.0f,
            )

            glDisable(GL_BLEND)
        }

        onFrame { engine ->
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
        }

        enable(background)
        enable(scene)
    }

    engine.use(Engine::run)
}
