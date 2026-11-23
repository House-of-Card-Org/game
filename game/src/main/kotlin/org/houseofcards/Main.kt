package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.*
import org.houseofcards.engine.ecs.scene
import org.houseofcards.engine.gl.GlProgram
import org.houseofcards.engine.gl.GlShader
import org.houseofcards.engine.gl.program
import org.houseofcards.scene.credits
import org.houseofcards.scene.entry
import org.houseofcards.scene.newGame
import org.houseofcards.scene.settings
import org.joml.Matrix4f
import org.joml.Vector4f
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL45.*
import org.lwjgl.opengl.GLUtil
import org.lwjgl.system.MemoryUtil.NULL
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

    val context = SceneContext()
    val sceneMenu = scene {
        context.entry = entry(context)
        context.newGame = newGame(context)
        context.settings = settings(context)
        context.credits = credits(context)
    }

    val engine = engine("House of Cards") {
        lateinit var programShaded: GlProgram
        lateinit var programFont: GlProgram
        lateinit var programFlat: GlProgram

        lateinit var meshCube: Mesh
        lateinit var meshPlane: Mesh

        var angleX = 0.0
        var angleY = 0.0

        onStart {
            window.setSwapInterval(0)
            window.createCapabilities()

            GLUtil.setupDebugMessageCallback()

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            glEnable(GL_MULTISAMPLE)

            window.show()

            window.onPointer { location, delta, button, action ->
                val scrolling = sceneMenu.scroll(this, location, delta)
                val interacting = sceneMenu.interact(this, location, button, action)

                when {
                    interacting -> window.setCursor(GLFW.GLFW_POINTING_HAND_CURSOR)
                    scrolling -> window.setCursor(GLFW.GLFW_RESIZE_ALL_CURSOR)
                    else -> window.setCursor(GLFW.GLFW_ARROW_CURSOR)
                }
            }

            val objectCube = resource("object.cube.obj")
                .load()
                .use { ObjectFile.load(it) }
            val objectPlane = resource("object.plane.obj")
                .load()
                .use { ObjectFile.load(it) }

            programShaded = program {
                attach(GlShader.Type.Vertex) {
                    val string = resource("shader.primary.vertex.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.primary.fragment.glsl")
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
                    val string = resource("shader.font.vertex.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.font.fragment.glsl")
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
                    val string = resource("shader.primary.vertex.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.flat.fragment.glsl")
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

            resource("font.astro-space.ttf")
                .load()
                .use { context.titleFont = Font.load(it, 64, 0.5f) }

            resource("font.montserrat.ttf")
                .load()
                .use { context.textFont = Font.load(it, 64, 0.5f) }

            context.sprites = arrayOf(
                Sprite.load(this, "drawable.player.idle"),
                Sprite.load(this, "drawable.player.run"),
                Sprite.load(this, "drawable.player.roll"),
                Sprite.load(this, "drawable.player.crouch-walk"),
                Sprite.load(this, "drawable.player.attack-no-movement"),
                Sprite.load(this, "drawable.player.attack-combo-no-movement"),
            )

            program.shaded = programShaded
            program.font = programFont
            program.flat = programFlat

            mesh.cube = meshCube
            mesh.plane = meshPlane
        }

        onFrame {
            glViewport(0, 0, window.viewport.x, window.viewport.y)

            angleX += delta.toDouble(DurationUnit.SECONDS) * 0.23f
            angleY += delta.toDouble(DurationUnit.SECONDS) * 0.57f
        }

        onStop {
            programShaded.close()
            programFont.close()
            programFlat.close()

            meshCube.close()
            meshPlane.close()

            context.titleFont.close()
            context.textFont.close()

            for (sprite in context.sprites)
                sprite.close()
        }

        layer(true) {
            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)
            glClearDepthf(1.0f)

            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }

        layer(true) {
            glEnable(GL_BLEND)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            programShaded.bind {
                programShaded.uniform(
                    "u_model",
                    false,
                    Matrix4f()
                        .translate(0.0f, 0.0f, -2.0f)
                        .rotate(angleY.toFloat(), 0f, 1f, 0f)
                        .rotate(angleX.toFloat(), 1f, 0f, 0f)
                        .translate(-0.5f, -0.5f, -0.5f),
                )
                programShaded.uniform(
                    "u_projection",
                    false,
                    window.perspectiveProjection,
                )

                programShaded.uniform("u_bound", 0)
                programShaded.uniform("u_color", Vector4f(1.0f))

                meshCube.bind { _, mesh ->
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

        layer(true) {
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            sceneMenu.layout(this)
            sceneMenu.draw(this, programFlat, meshPlane)

            glDisable(GL_BLEND)
        }
    }

    engine.use(Engine::run)
}
