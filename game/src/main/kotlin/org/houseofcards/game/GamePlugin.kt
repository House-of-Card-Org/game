package org.houseofcards.game

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.core.*
import org.houseofcards.core.data.Shader
import org.houseofcards.core.gl.GlShader
import org.houseofcards.core.gl.program
import org.houseofcards.core.gl.shader
import org.houseofcards.core.resource.*
import org.houseofcards.core.scene.SceneState
import org.houseofcards.core.scene.scene
import org.houseofcards.game.model.MApplicationState
import org.houseofcards.game.model.MHero
import org.houseofcards.game.model.MLocale
import org.houseofcards.game.scene.*
import org.joml.Matrix4f
import org.joml.Vector4f
import org.lwjgl.BufferUtils
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWImage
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

context(engine: Engine)
fun loadCursor(name: String): Long {
    val div = 20

    val drawable = engine.resource<DrawableResource>(name).load()
    val image = drawable.image

    val width = image.width / div
    val height = image.height / div

    val buffer = BufferUtils
        .createByteBuffer(width * height * 4)
        .apply {
            for (y in 0 until image.height step div) {
                for (x in 0 until image.width step div) {
                    val rgb = image.getRGB(x, y)
                    put(0xFF.toByte())
                    put(0xFF.toByte())
                    put(0xFF.toByte())
                    put(((rgb shr 0x18) and 0xFF).toByte())
                }
            }
            flip()
        }

    return glfwCreateCursor(
        GLFWImage
            .create()
            .set(
                width,
                height,
                buffer,
            ),
        width / 2,
        height / 2,
    )
}

fun compile(shader: Shader): GlShader {
    val shader = shader(shader.stage) {
        source(shader.source)
        compile()
    }

    return shader
}

object GamePlugin : Plugin {

    lateinit var state: MApplicationState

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
            .map { it.open { stream -> stream.bufferedReader().readText() } }
            .map { parseJson(it) }
            .map { it.fromJson<MLocale>() }
        val heroes = engine.resources<DataResource>()
            .map { it.open { stream -> stream.bufferedReader().readText() } }
            .map { parseJson(it) }
            .map { it.fromJson<MHero>() }

        val context = SceneContext()
        context.data = scene {
            context.entry = entry(context)
            context.newGame = newGame(context)
            context.initialCards = initialCards(context)
            context.settings = settings(context)
            context.credits = credits(context)

            context.exit = exit(
                context,
                {
                    context.state.enable(context.exit, false)
                },
                {
                    context.active(context.entry)
                },
            )
        }
        context.state = SceneState()
        context.active(context.entry)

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

            val cursorNormal = loadCursor("cursor.10")
            val cursorHover = loadCursor("cursor.11")
            val cursorScroll = loadCursor("cursor.12")

            window.setCursor(GLFW_ARROW_CURSOR, cursorNormal)
            window.setCursor(GLFW_POINTING_HAND_CURSOR, cursorHover)
            window.setCursor(GLFW_RESIZE_ALL_CURSOR, cursorScroll)

            window.onPointer { location, delta, button, action ->
                val scrolling: Boolean
                val interacting: Boolean

                context(context.data, context.state) {
                    scrolling = Layout.scroll(location, delta)
                    interacting = Layout.interact(location, button, action)
                }

                when {
                    interacting -> window.setCursor(GLFW_POINTING_HAND_CURSOR)
                    scrolling -> window.setCursor(GLFW_RESIZE_ALL_CURSOR)
                    else -> window.setCursor(GLFW_ARROW_CURSOR)
                }
            }

            val objectCube = resource<ObjectResource>("cube").load()
            val objectPlane = resource<ObjectResource>("plane").load()

            val primaryVertexShader = resource<ShaderResource>("primary-vertex").load(::compile)
            val primaryFragmentShader = resource<ShaderResource>("primary-fragment").load(::compile)
            val fontVertexShader = resource<ShaderResource>("font-vertex").load(::compile)
            val fontFragmentShader = resource<ShaderResource>("font-fragment").load(::compile)
            val flatFragmentShader = resource<ShaderResource>("flat-fragment").load(::compile)

            program.shaded = program {
                attach(primaryVertexShader)
                attach(primaryFragmentShader)

                link()
                validate()
            }

            program.font = program {
                attach(fontVertexShader)
                attach(fontFragmentShader)

                link()
                validate()
            }

            program.flat = program {
                attach(primaryVertexShader)
                attach(flatFragmentShader)

                link()
                validate()
            }

            primaryVertexShader.close()
            primaryFragmentShader.close()
            fontVertexShader.close()
            fontFragmentShader.close()
            flatFragmentShader.close()

            mesh.cube = mesh(objectCube)
            mesh.plane = mesh(objectPlane)

            context.titleFont = resource<FontResource>("astro-space").load()
            context.textFont = resource<FontResource>("montserrat").load()

            context.sprites = arrayOf(
                resource<DrawableResource>("player.idle").load(::sprite),
                resource<DrawableResource>("player.run").load(::sprite),
                resource<DrawableResource>("player.roll").load(::sprite),
                resource<DrawableResource>("player.crouch-walk").load(::sprite),
                resource<DrawableResource>("player.attack-no-movement").load(::sprite),
                resource<DrawableResource>("player.attack-combo-no-movement").load(::sprite),
            )
        }

        engine.onFrame {
            glViewport(0, 0, window.viewport.x, window.viewport.y)

            angleX += delta.toDouble(DurationUnit.SECONDS) * 0.23f
            angleY += delta.toDouble(DurationUnit.SECONDS) * 0.57f
        }

        engine.onStop {
            program.shaded.close()
            program.font.close()
            program.flat.close()

            mesh.cube.close()
            mesh.plane.close()

            context.titleFont.close()
            context.textFont.close()

            for (sprite in context.sprites)
                sprite.close()
        }

        engine.layer(true) {
            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)
            glClearDepthf(1.0f)

            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }

        engine.layer(true) {
            glEnable(GL_BLEND)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            program.shaded.bind { program ->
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

                mesh.cube.bind { _, mesh ->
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

        engine.layer(true) {
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            context(context.data, context.state) {
                Layout.layout()
                Layout.draw()
            }

            glDisable(GL_BLEND)
        }
    }

    context(engine: Engine)
    override fun close() {
        state.store()
    }
}
