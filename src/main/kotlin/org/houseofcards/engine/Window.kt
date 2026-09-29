package org.houseofcards.engine

import org.lwjgl.glfw.Callbacks.glfwFreeCallbacks
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.opengl.GL
import org.lwjgl.system.MemoryUtil.NULL

class Window : AutoCloseable {

    private val window: Long

    constructor(width: Int, height: Int, title: String) {
        glfwDefaultWindowHints()
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE)
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE)
        glfwWindowHint(GLFW_SCALE_FRAMEBUFFER, GLFW_FALSE)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 4)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 6)
        glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_NATIVE_CONTEXT_API)
        glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_API)
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)

        window = glfwCreateWindow(width, height, title, NULL, NULL)
        require(window != NULL)
    }

    fun setSwapInterval(interval: Int) {
        glfwMakeContextCurrent(window)
        glfwSwapInterval(interval)
    }

    fun createCapabilities() {
        glfwMakeContextCurrent(window)
        GL.createCapabilities()
    }

    fun show() {
        glfwShowWindow(window)
    }

    fun shouldClose(): Boolean {
        return glfwWindowShouldClose(window)
    }

    fun swapBuffers() {
        glfwSwapBuffers(window)
    }

    fun setSizeCallback(callback: (width: Int, height: Int) -> Unit) {
        glfwSetWindowSizeCallback(window) { _, width, height -> callback(width, height) }
    }

    override fun close() {
        glfwFreeCallbacks(window)
        glfwDestroyWindow(window)
    }
}
