package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.*
import org.houseofcards.engine.gl.*
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector3f
import org.joml.Vector4f
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL45.*
import org.lwjgl.system.MemoryUtil.NULL
import java.lang.ClassLoader.getSystemResourceAsStream
import java.nio.ByteBuffer
import java.nio.channels.Channels

data class Vertex(
    val position: Vector3f,
    val normal: Vector3f,
    val color: Vector4f,
    val coords: Vector2f,
) {
    companion object {
        const val SIZE_BYTES = (3 + 3 + 4 + 2) * Float.SIZE_BYTES

        const val OFFSET_POSITION = 0
        const val OFFSET_NORMAL = 3 * Float.SIZE_BYTES
        const val OFFSET_COLOR = (3 + 3) * Float.SIZE_BYTES
        const val OFFSET_COORDS = (3 + 3 + 4) * Float.SIZE_BYTES
    }
}

fun ByteBuffer.put(vertex: Vertex): ByteBuffer {
    put(vertex.position)
    put(vertex.normal)
    put(vertex.color)
    put(vertex.coords)
    return this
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

    val vertices = listOf(
        Vertex(
            Vector3f(-0.5f, -0.5f, 0.0f),
            Vector3f(0.0f, 0.0f, -1.0f),
            Vector4f(1.0f, 0.0f, 0.0f, 1.0f),
            Vector2f(0.0f, 0.0f),
        ),
        Vertex(
            Vector3f(-0.5f, 0.5f, 0.0f),
            Vector3f(0.0f, 0.0f, -1.0f),
            Vector4f(0.0f, 1.0f, 0.0f, 1.0f),
            Vector2f(0.0f, 1.0f),
        ),
        Vertex(
            Vector3f(0.5f, 0.5f, 0.0f),
            Vector3f(0.0f, 0.0f, -1.0f),
            Vector4f(0.0f, 0.0f, 1.0f, 1.0f),
            Vector2f(1.0f, 1.0f),
        ),
        Vertex(
            Vector3f(0.5f, -0.5f, 0.0f),
            Vector3f(0.0f, 0.0f, -1.0f),
            Vector4f(1.0f, 1.0f, 1.0f, 1.0f),
            Vector2f(1.0f, 0.0f),
        ),
    )

    val elements = listOf<Short>(
        0, 1, 2,
        2, 3, 0,
    )

    val vertexData = BufferUtils
        .createByteBuffer(vertices.size * Vertex.SIZE_BYTES)
        .apply { vertices.forEach(::put) }
        .flip()

    val elementData = BufferUtils
        .createByteBuffer(elements.size * Short.SIZE_BYTES)
        .apply { elements.forEach(::putShort) }
        .flip()

    lateinit var primaryProgram: GlProgram
    lateinit var primaryVertexArray: GlVertexArray
    lateinit var primaryVertexBuffer: GlBuffer
    lateinit var primaryElementBuffer: GlBuffer

    lateinit var window: Window

    var windowWidth = 0
    var windowHeight = 0

    lateinit var font: FontContext

    val engine = engine {
        onStart { engine ->
            window = engine.window(800, 600, "Hello world!") {
                setSwapInterval(1)
                createCapabilities()

                glViewport(0, 0, 800, 600)

                windowWidth = 800
                windowHeight = 600

                setSizeCallback { width, height ->
                    glViewport(0, 0, width, height)

                    windowWidth = width
                    windowHeight = height
                }

                show()
            }

            font = FontContext().apply {
                val stream = getSystemResourceAsStream("font/gothic3.ttf")
                requireNotNull(stream)
                val channel = Channels.newChannel(stream)
                requireNotNull(channel)

                val chunk = BufferUtils.createByteBuffer(8192)
                val bytes = mutableListOf<Byte>()

                while (true) {
                    val read = channel.read(chunk)
                    if (read < 0) break
                    if (read == 0) continue
                    chunk.flip()

                    while (chunk.hasRemaining())
                        bytes.add(chunk.get())
                    chunk.clear()
                }

                val data = BufferUtils
                    .createByteBuffer(bytes.size)
                    .put(bytes.toByteArray())
                    .flip()

                load(data, 24)
            }

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)

            primaryProgram = program {
                attach(GlShader.Type.Vertex) {
                    val string = """
                        #version 460 core
                        
                        uniform mat4 u_projection = mat4(1.0);
                        
                        layout (location = 0) in vec3 i_position;
                        layout (location = 1) in vec3 i_normal;
                        layout (location = 2) in vec4 i_color;
                        layout (location = 3) in vec2 i_coords;
                        
                        layout (location = 0) out vec3 o_normal;
                        layout (location = 1) out vec4 o_color;
                        layout (location = 2) out vec2 o_coords;
                        
                        void main() {
                            gl_Position = u_projection * vec4(i_position, 1.0);
                            
                            o_normal = i_normal;
                            o_color = i_color;
                            o_coords = i_coords;
                        }
                    """.trimIndent()

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = """
                        #version 460 core
                        
                        layout (location = 0) in vec3 i_normal;
                        layout (location = 1) in vec4 i_color;
                        layout (location = 2) in vec2 i_coords;
                
                        layout (location = 0) out vec4 o_color;
                        
                        void main() {
                            o_color = i_color;
                        }
                    """.trimIndent()

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            primaryVertexBuffer = buffer {
                data(vertexData, GlBuffer.Usage.StaticDraw)
            }

            primaryElementBuffer = buffer {
                data(elementData, GlBuffer.Usage.StaticDraw)
            }

            primaryVertexArray = vertexArray {
                enable(0)
                enable(1)
                enable(2)
                enable(3)

                binding(0, 0)
                binding(1, 0)
                binding(2, 0)
                binding(3, 0)

                format(0, 3, GL_FLOAT, false, Vertex.OFFSET_POSITION)
                format(1, 3, GL_FLOAT, false, Vertex.OFFSET_NORMAL)
                format(2, 4, GL_FLOAT, false, Vertex.OFFSET_COLOR)
                format(3, 2, GL_FLOAT, false, Vertex.OFFSET_COORDS)

                vertices(0, primaryVertexBuffer, 0, Vertex.SIZE_BYTES)

                elements(primaryElementBuffer)
            }
        }

        onStop {
            primaryProgram.close()
            primaryVertexArray.close()
            primaryVertexBuffer.close()
            primaryElementBuffer.close()

            font.close()
        }

        val background = layer {
            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }

        val scene = layer {
            glEnable(GL_BLEND)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            glCullFace(GL_BACK)
            glFrontFace(GL_CW)

            primaryProgram.bind {
                val a = windowWidth.toFloat() / windowHeight.toFloat()

                val projection = Matrix4f()
                projection.ortho2D(-a, a, -1.0f, 1.0f)

                primaryProgram.uniform("u_projection", false, projection)

                primaryVertexArray.bind {
                    glDrawElements(
                        GL_TRIANGLES,
                        elements.size,
                        GL_UNSIGNED_SHORT,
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

            font.draw(
                windowWidth,
                windowHeight,
                "Hello World!",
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

        onFrame {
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
