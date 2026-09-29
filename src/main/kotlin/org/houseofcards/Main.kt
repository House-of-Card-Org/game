package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.Engine
import org.joml.*
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL30.glBindVertexArray
import org.lwjgl.opengl.GL30.glDeleteVertexArrays
import org.lwjgl.opengl.GL45.*
import org.lwjgl.system.MemoryUtil.NULL
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class Vertex(
    val position: Vector3fc,
    val normal: Vector3fc,
    val color: Vector4fc,
    val coords: Vector2fc,
) {
    companion object {
        const val SIZE_BYTES = (3 + 3 + 4 + 2) * Float.SIZE_BYTES
    }
}

fun ByteBuffer.put(v: Vector2fc): ByteBuffer {
    putFloat(v.x())
    putFloat(v.y())
    return this
}

fun ByteBuffer.put(v: Vector3fc): ByteBuffer {
    putFloat(v.x())
    putFloat(v.y())
    putFloat(v.z())
    return this
}

fun ByteBuffer.put(v: Vector4fc): ByteBuffer {
    putFloat(v.x())
    putFloat(v.y())
    putFloat(v.z())
    putFloat(v.w())
    return this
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

    require(SteamAPI.init())

    if (SteamAPI.restartAppIfNecessary(480)) {
        println("Steam requested app to restart.")
        return
    }

    if (SteamAPI.isSteamRunning()) {
        println("This app is running with Steam!")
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

    val indices = listOf<Short>(
        0, 1, 2,
        2, 3, 0,
    )

    val vertexBuffer = ByteBuffer
        .allocateDirect(vertices.size * Vertex.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
    for (vertex in vertices) {
        vertexBuffer.put(vertex)
    }
    vertexBuffer.flip()

    val indexBuffer = ByteBuffer
        .allocateDirect(indices.size * Int.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
    for (index in indices) {
        indexBuffer.putShort(index)
    }
    indexBuffer.flip()

    val vertexShaderSource = """
        #version 460 core
        
        layout (location = 0) in vec3 i_position;
        layout (location = 1) in vec3 i_normal;
        layout (location = 2) in vec4 i_color;
        layout (location = 3) in vec2 i_coords;
        
        layout (location = 0) out vec3 o_normal;
        layout (location = 1) out vec4 o_color;
        layout (location = 2) out vec2 o_coords;
        
        void main() {
            gl_Position = vec4(i_position, 1.0);
            
            o_normal = i_normal;
            o_color = i_color;
            o_coords = i_coords;
        }
    """.trimIndent()

    val fragmentShaderSource = """
        #version 460 core
        
        layout (location = 0) in vec3 i_normal;
        layout (location = 1) in vec4 i_color;
        layout (location = 2) in vec2 i_coords;

        layout (location = 0) out vec4 o_color;
        
        void main() {
            o_color = i_color;
        }
    """.trimIndent()

    val arrays = IntArray(1) { 0 }
    val buffers = IntArray(2) { 0 }

    var program = 0

    val engine = Engine(
        onStart = { engine ->
            val window = engine.window(800, 600, "Hello world!")

            window.setSwapInterval(1)
            window.createCapabilities()

            glViewport(0, 0, 800, 600)
            window.setSizeCallback { width, height ->
                glViewport(0, 0, width, height)
            }

            window.show()

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            glEnable(GL_BLEND)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            glEnable(GL_DEPTH_TEST)

            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)

            glCreateVertexArrays(arrays)

            glEnableVertexArrayAttrib(arrays[0], 0)
            glEnableVertexArrayAttrib(arrays[0], 1)
            glEnableVertexArrayAttrib(arrays[0], 2)
            glEnableVertexArrayAttrib(arrays[0], 3)

            glVertexArrayAttribBinding(arrays[0], 0, 0)
            glVertexArrayAttribBinding(arrays[0], 1, 0)
            glVertexArrayAttribBinding(arrays[0], 2, 0)
            glVertexArrayAttribBinding(arrays[0], 3, 0)

            glVertexArrayAttribFormat(arrays[0], 0, 3, GL_FLOAT, false, 0)
            glVertexArrayAttribFormat(arrays[0], 1, 3, GL_FLOAT, false, 3 * Float.SIZE_BYTES)
            glVertexArrayAttribFormat(arrays[0], 2, 4, GL_FLOAT, false, 6 * Float.SIZE_BYTES)
            glVertexArrayAttribFormat(arrays[0], 3, 2, GL_FLOAT, false, 10 * Float.SIZE_BYTES)

            glCreateBuffers(buffers)

            glNamedBufferData(buffers[0], vertexBuffer, GL_STATIC_DRAW)
            glVertexArrayVertexBuffer(arrays[0], 0, buffers[0], 0, Vertex.SIZE_BYTES)

            glNamedBufferData(buffers[1], indexBuffer, GL_STATIC_DRAW)
            glVertexArrayElementBuffer(arrays[0], buffers[1])

            program = glCreateProgram()

            val vertexShader = glCreateShader(GL_VERTEX_SHADER)
            glShaderSource(vertexShader, vertexShaderSource)
            glCompileShader(vertexShader)
            glAttachShader(program, vertexShader)

            val fragmentShader = glCreateShader(GL_FRAGMENT_SHADER)
            glShaderSource(fragmentShader, fragmentShaderSource)
            glCompileShader(fragmentShader)
            glAttachShader(program, fragmentShader)

            glLinkProgram(program)
            glValidateProgram(program)

            glDeleteShader(vertexShader)
            glDeleteShader(fragmentShader)
        },
        onFrame = { engine ->
            println(engine.frequency)

            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)

            glUseProgram(program)

            glBindVertexArray(arrays[0])
            glDrawElements(GL_TRIANGLES, 6, GL_UNSIGNED_SHORT, NULL)
            glBindVertexArray(0)

            glUseProgram(0)
        },
        onStop = {
            glDeleteProgram(program)

            glDeleteBuffers(buffers)
            glDeleteVertexArrays(arrays)
        }
    )

    engine.use(Engine::run)
}
