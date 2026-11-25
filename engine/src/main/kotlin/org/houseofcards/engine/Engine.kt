package org.houseofcards.engine

import org.houseofcards.engine.gl.GlProgram
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWErrorCallback
import java.io.InputStream
import kotlin.math.ceil
import kotlin.reflect.KClass
import kotlin.reflect.cast
import kotlin.time.*

class Engine(title: String) : AutoCloseable, Runnable {

    class ProgramRegistry {
        lateinit var shaded: GlProgram
        lateinit var font: GlProgram
        lateinit var flat: GlProgram
    }

    class MeshRegistry {
        lateinit var cube: Mesh
        lateinit var plane: Mesh
    }

    private class Layer(
        var active: Boolean,
        val block: Engine.() -> Unit,
    )

    private val onStart = mutableListOf<Engine.() -> Unit>()
    private val onFrame = mutableListOf<Engine.() -> Unit>()
    private val onStop = mutableListOf<Engine.() -> Unit>()

    private val layers = mutableListOf<Layer>()

    private val slot = (1.0 / 60.0).toDuration(DurationUnit.SECONDS)

    private val resources: Map<String, Resource> =
        // Scanner().associate { it.replace(File.separatorChar, '.') to Resource(it) }
        Thread
            .currentThread()
            .contextClassLoader
            .getResourceAsStream("index.json")!!
            .use { parseJson(it.bufferedReader().readText()) }
            .fromJson()
    private val bundle = mutableMapOf<ResourceId<*>, Any>()

    val window: Window

    var frame: Instant? = null
        private set
    var delta: Duration = Duration.ZERO
        private set

    var count: Int = 0
        private set

    val frequency
        get() = if (delta != Duration.ZERO)
            ceil(1000000.0 / delta.inWholeMicroseconds).toLong()
        else
            1L

    val program = ProgramRegistry()
    val mesh = MeshRegistry()

    init {
        GLFWErrorCallback.createPrint(System.err).set()

        require(glfwInit()) { "failed to initialize glfw" }

        println(glfwGetPlatform())
        println(glfwGetVersionString())

        window = Window(1200, 800, title)
    }

    fun resource(name: String): Resource {
        return resources[name] ?: error("missing resource '$name'")
    }

    fun resources(prefix: String): List<Resource> = buildList {
        for ((name, resource) in resources)
            if (name.startsWith(prefix))
                add(resource)
    }

    fun open(name: String): InputStream {
        return Thread.currentThread().contextClassLoader.getResourceAsStream(name)
            ?: error("failed to open resource $name")
    }

    operator fun <T : Any> get(id: ResourceId<T>, klass: KClass<out T>): T {
        return klass.cast(bundle[id])
    }

    inline operator fun <reified T : Any> get(id: ResourceId<T>): T {
        return get(id, T::class)
    }

    fun onStart(block: Engine.() -> Unit) {
        onStart.add(block)
    }

    fun onFrame(block: Engine.() -> Unit) {
        onFrame.add(block)
    }

    fun onStop(block: Engine.() -> Unit) {
        onStop.add(block)
    }

    fun layer(active: Boolean = false, block: Engine.() -> Unit): Int {
        val index = layers.size
        layers.add(Layer(active, block))
        return index
    }

    fun active(index: Int): Boolean {
        return layers[index].active
    }

    fun enable(index: Int) {
        layers[index].active = true
    }

    fun disable(index: Int) {
        layers[index].active = false
    }

    override fun run() {
        onStart.forEach(this::apply)

        frame = null

        while (true) {
            if (frame()) {
                break
            }
        }

        onStop.forEach(this::apply)
    }

    fun interrupt() {
        window.shouldClose(true)
    }

    private fun frame(): Boolean {
        glfwPollEvents()
        if (window.shouldClose())
            return true

        val now = Clock.System.now()
        when (val t = frame) {
            null -> Unit
            else -> delta = now - t
        }
        frame = now

        window.pollKeys()

        onFrame.forEach(this::apply)

        for (layer in layers)
            if (layer.active)
                apply(layer.block)

        count++

        window.swapBuffers()

        while (true) {
            val end = Clock.System.now()
            val timeout = now + slot - end

            if (timeout.isNegative())
                break

            glfwPollEvents()
            if (window.shouldClose())
                return true

            Thread.onSpinWait()
        }

        return false
    }

    override fun close() {
        window.close()

        glfwTerminate()
        glfwSetErrorCallback(null)?.free()
    }
}

fun engine(title: String, block: Engine.() -> Unit): Engine {
    return Engine(title).apply(block)
}
