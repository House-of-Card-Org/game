package org.houseofcards.engine

import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWErrorCallback
import kotlin.time.*

class Engine(
    val onStart: (Engine) -> Unit = {},
    val onFrame: (Engine) -> Unit = {},
    val onStop: (Engine) -> Unit = {},
) : AutoCloseable, Runnable {

    private val windows = mutableListOf<Window>()

    private val slot = (1.0 / 50.0).toDuration(DurationUnit.SECONDS)

    var frame: Instant? = null
        private set
    var delta: Duration = Duration.ZERO
        private set
    val frequency
        get() = if (delta != Duration.ZERO)
            1000000L / delta.inWholeMicroseconds
        else
            1L

    init {
        GLFWErrorCallback.createPrint(System.err).set()
        require(glfwInit())
    }

    fun window(width: Int, height: Int, title: String, block: Window.() -> Unit): Window {
        val window = Window(width, height, title)
        windows += window
        return window.apply(block)
    }

    override fun run() {
        onStart(this)

        frame = null

        while (true) {
            if (frame()) {
                break
            }
        }

        onStop(this)
    }

    private fun frame(): Boolean {
        val now = Clock.System.now()
        when (val t = frame) {
            null -> Unit
            else -> delta = now - t
        }
        frame = now

        glfwPollEvents()

        onFrame(this)

        val end = Clock.System.now()
        Thread.sleep((now + slot - end).inWholeMilliseconds)

        var shouldClose = true
        for (window in windows) {
            shouldClose = shouldClose and window.shouldClose()
            window.swapBuffers()
        }

        return shouldClose
    }

    override fun close() {
        for (window in windows)
            window.close()

        glfwTerminate()
        glfwSetErrorCallback(null)?.free()
    }
}
