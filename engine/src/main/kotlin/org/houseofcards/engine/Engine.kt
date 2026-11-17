package org.houseofcards.engine

import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWErrorCallback
import kotlin.math.ceil
import kotlin.time.*

class Engine : AutoCloseable, Runnable {

    private class Layer(
        val block: Engine.() -> Unit,
    ) {
        var active = false
    }

    private val onStart = mutableListOf<Engine.() -> Unit>()
    private val onFrame = mutableListOf<Engine.() -> Unit>()
    private val onStop = mutableListOf<Engine.() -> Unit>()

    private val layers = mutableListOf<Layer>()

    private val windows = mutableListOf<Window>()
    private val slot = (1.0 / 60.0).toDuration(DurationUnit.SECONDS)

    private val resources: Map<String, Resource>

    var frame: Instant? = null
        private set
    var delta: Duration = Duration.ZERO
        private set

    val frequency
        get() = if (delta != Duration.ZERO)
            ceil(1000000.0 / delta.inWholeMicroseconds).toLong()
        else
            1L

    init {
        resources = parseJson(Resource("resources.json").load().use { it.reader().readText() }).fromJson()

        GLFWErrorCallback.createPrint(System.err).set()

        require(glfwInit())

        println(glfwGetPlatform())
        println(glfwGetVersionString())
    }

    fun resource(name: String): Resource {
        return resources[name] ?: error("missing resource '$name'")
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

    fun layer(block: Engine.() -> Unit): Int {
        val index = layers.size
        layers.add(Layer(block))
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

    fun window(width: Int, height: Int, title: String, block: Window.() -> Unit): Window {
        val window = Window(width, height, title)
        windows += window
        return window.apply(block)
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
        for (window in windows) {
            window.shouldClose(true)
        }
    }

    private fun frame(): Boolean {
        val now = Clock.System.now()
        when (val t = frame) {
            null -> Unit
            else -> delta = now - t
        }
        frame = now

        for (window in windows)
            window.pollKeys()

        onFrame.forEach(this::apply)

        for (layer in layers)
            if (layer.active)
                apply(layer.block)

        for (window in windows)
            window.swapBuffers()

        while (true) {
            val end = Clock.System.now()
            val timeout = now + slot - end

            if (timeout.isNegative())
                break

            glfwPollEvents()

            var shouldClose = true
            for (window in windows)
                shouldClose = shouldClose and window.shouldClose()

            if (shouldClose)
                return true

            Thread.onSpinWait()
        }

        return false
    }

    override fun close() {
        for (window in windows)
            window.close()

        glfwTerminate()
        glfwSetErrorCallback(null)?.free()
    }
}

fun engine(block: Engine.() -> Unit): Engine {
    return Engine().apply(block)
}
