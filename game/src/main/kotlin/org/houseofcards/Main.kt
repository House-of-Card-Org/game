package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.*
import org.houseofcards.engine.ecs.Layout
import org.houseofcards.engine.ecs.SceneState
import org.houseofcards.engine.ecs.scene
import org.houseofcards.engine.gl.GlProgram
import org.houseofcards.engine.gl.GlShader
import org.houseofcards.engine.gl.program
import org.houseofcards.scene.*
import org.joml.Matrix4f
import org.joml.Vector4f
import org.lwjgl.BufferUtils
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWImage
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL45.*
import org.lwjgl.opengl.GLUtil
import org.lwjgl.system.MemoryUtil.NULL
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.imageio.ImageIO
import kotlin.time.DurationUnit

fun createCursor(engine: Engine, name: String): Long {
    val div = 20

    val image = engine.resource(name)
        .load()
        .use { ImageIO.read(it) }

    val width = image.width / div
    val height = image.height / div

    val buffer = BufferUtils
        .createByteBuffer(width * height * 4)

    for (y in 0 until image.height step div) {
        for (x in 0 until image.width step div) {
            val rgb = image.getRGB(x, y)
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
class HeroState(
    @all:JsonProperty
    var experience: Int = 0,
)

@JsonSerializable
class CardState(
    @all:JsonProperty
    var correct: Int = 0,
)

@JsonSerializable
class MetaState(
    @all:JsonProperty
    val hero: MutableMap<String, HeroState> = mutableMapOf(),
    @all:JsonProperty
    val card: MutableMap<String, CardState> = mutableMapOf(),
)

class PlayerRunState(
    var health: Float = 1.0f,
    val stash: MutableSet<String> = mutableSetOf(),
    var experience: Int = 0,
)

class RunState(
    var rounds: Int = 0,
    val player: PlayerRunState = PlayerRunState(),
)

class PlayerRoundState(
    val deck: MutableSet<String> = mutableSetOf(),
)

class EnemyRoundState(
    var health: Float = 1.0f,
    val deck: MutableSet<String> = mutableSetOf(),
)

class RoundState(
    val player: PlayerRoundState = PlayerRoundState(),
    val enemy: EnemyRoundState = EnemyRoundState(),
)

@JsonSerializable
class ApplicationState(
    @all:JsonProperty
    val meta: MetaState = MetaState(),

    val run: RunState? = null,
    val round: RoundState? = null,
) {
    companion object {
        fun load(): ApplicationState {
            if (!File("state.json").exists())
                return ApplicationState()
            val text = FileInputStream("state.json").use {
                it.bufferedReader().readText()
            }
            val json = parseJson(text)
            return json.fromJson()
        }

        fun store(state: ApplicationState) {
            val json = state.toJson()
            val text = json.toJson()
            FileOutputStream("state.json").use {
                val writer = it.bufferedWriter()
                writer.write(text)
                writer.flush()
            }
        }
    }

    fun store() {
        store(this)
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

    val applicationState = ApplicationState.load()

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

            val cursor10 = createCursor(this, "drawable.cursor10.png")
            val cursor11 = createCursor(this, "drawable.cursor11.png")
            val cursor12 = createCursor(this, "drawable.cursor12.png")

            window.setCursor(GLFW_ARROW_CURSOR, cursor10)
            window.setCursor(GLFW_POINTING_HAND_CURSOR, cursor11)
            window.setCursor(GLFW_RESIZE_ALL_CURSOR, cursor12)

            window.onPointer { location, delta, button, action ->
                val scrolling: Boolean
                val interacting: Boolean

                context(this, context.data, context.state) {
                    scrolling = Layout.scroll(location, delta)
                    interacting = Layout.interact(location, button, action)
                }

                when {
                    interacting -> window.setCursor(GLFW_POINTING_HAND_CURSOR)
                    scrolling -> window.setCursor(GLFW_RESIZE_ALL_CURSOR)
                    else -> window.setCursor(GLFW_ARROW_CURSOR)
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

            context(this, context.data, context.state) {
                Layout.layout()
                Layout.draw()
            }

            glDisable(GL_BLEND)
        }
    }

    engine.use(Engine::run)

    applicationState.store()
}
