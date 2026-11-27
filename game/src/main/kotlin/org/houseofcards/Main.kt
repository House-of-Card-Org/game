package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.*
import org.houseofcards.engine.gl.GlProgram
import org.houseofcards.engine.gl.GlShader
import org.houseofcards.engine.gl.program
import org.houseofcards.engine.scene.SceneState
import org.houseofcards.engine.scene.scene
import org.houseofcards.model.MApplicationState
import org.houseofcards.model.MHero
import org.houseofcards.model.MLocale
import org.houseofcards.scene.*
import org.joml.Matrix4f
import org.joml.Vector4f
import org.lwjgl.BufferUtils
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWImage
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL45.*
import org.lwjgl.opengl.GLUtil.setupDebugMessageCallback
import org.lwjgl.system.MemoryUtil.NULL
import javax.imageio.ImageIO
import kotlin.time.DurationUnit

context(engine: Engine)
fun loadCursor(name: String): Long {
    val div = 20

    val resource = engine.resource<Resource.Drawable>(name)
        .open { ImageIO.read(it) }

    val width = resource.width / div
    val height = resource.height / div

    val buffer = BufferUtils
        .createByteBuffer(width * height * 4)

    for (y in 0 until resource.height step div) {
        for (x in 0 until resource.width step div) {
            val rgb = resource.getRGB(x, y)
            buffer
                .put(0xFF.toByte())
                .put(0xFF.toByte())
                .put(0xFF.toByte())
                .put(((rgb shr 0x18) and 0xFF).toByte())
        }
    }

    buffer.flip()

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

@JsonSerializable
data class ObjectDescriptor(
    @all:JsonProperty
    val name: String,
    @all:JsonProperty
    val static: Boolean,
)

context(engine: Engine)
fun loadObject(name: String): ObjectFile {
    val resource = engine.resource<Resource.Object>("cube")

    val descriptor = when {
        resource.name.endsWith(".obj") -> {
            ObjectDescriptor(
                resource.name,
                false,
            )
        }

        resource.name.endsWith(".json") -> {
            val json = resource
                .open { parseJson(it.bufferedReader().readText()) }

            json.fromJson<ObjectDescriptor>()
        }

        else -> error("invalid object $name")
    }

    return engine.open(descriptor.name) { ObjectFile.load(it) }
}

enum class ShaderStage {
    None,
    Vertex,
    Fragment,
}

@JsonSerializable
data class ShaderDescriptor(
    @all:JsonProperty
    val name: String,
    @all:JsonProperty
    val stage: ShaderStage,
)

context(engine: Engine)
fun GlShader.load(name: String) {
    val resource = engine.resource<Resource.Shader>(name)

    val descriptor = when {
        resource.name.endsWith(".glsl") -> {
            ShaderDescriptor(
                resource.name,
                ShaderStage.None,
            )
        }

        resource.name.endsWith(".json") -> {
            val json = resource
                .open { parseJson(it.bufferedReader().readText()) }

            json.fromJson<ShaderDescriptor>()
        }

        else -> error("invalid shader $name")
    }

    val string = engine
        .open(descriptor.name) { it.bufferedReader().readText() }

    source(string)
    compile()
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

    val state = MApplicationState.load()

    val engine = engine("House of Cards") {
        val locales = resources<Resource.Locale>()
            .map { it.open { stream -> stream.bufferedReader().readText() } }
            .map { parseJson(it) }
            .map { it.fromJson<MLocale>() }
        val heroes = resources<Resource.Data>()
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
                    context.state.enable(context.exit!!, false)
                },
                {
                    context.active(context.entry)
                },
            )
        }
        context.state = SceneState()
        context.active(context.entry)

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

            setupDebugMessageCallback()

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            glEnable(GL_MULTISAMPLE)

            window.show()

            val cursorNormal = loadCursor("cursor.cursor10")
            val cursorHover = loadCursor("cursor.cursor11")
            val cursorScroll = loadCursor("cursor.cursor12")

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

            val objectCube = loadObject("cube")
            val objectPlane = loadObject("plane")

            programShaded = program {
                attach(GlShader.Type.Vertex) {
                    load("primary-vertex")
                }

                attach(GlShader.Type.Fragment) {
                    load("primary-fragment")
                }

                link()
                validate()
            }

            programFont = program {
                attach(GlShader.Type.Vertex) {
                    load("font-vertex")
                }

                attach(GlShader.Type.Fragment) {
                    load("font-fragment")
                }

                link()
                validate()
            }

            programFlat = program {
                attach(GlShader.Type.Vertex) {
                    load("primary-vertex")
                }

                attach(GlShader.Type.Fragment) {
                    load("flat-fragment")
                }

                link()
                validate()
            }

            meshCube = objectCube.generate()
            meshPlane = objectPlane.generate()

            context.titleFont = resource<Resource.Font>("astro-space")
                .open { Font.load(it, 64, 0.5f) }

            context.textFont = resource<Resource.Font>("montserrat")
                .open { Font.load(it, 64, 0.5f) }

            context.sprites = arrayOf(
                Sprite.load(this, "player.idle"),
                Sprite.load(this, "player.run"),
                Sprite.load(this, "player.roll"),
                Sprite.load(this, "player.crouch-walk"),
                Sprite.load(this, "player.attack-no-movement"),
                Sprite.load(this, "player.attack-combo-no-movement"),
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

            context(context.data, context.state) {
                Layout.layout()
                Layout.draw()
            }

            glDisable(GL_BLEND)
        }
    }

    engine.use(Engine::run)

    state.store()
}
