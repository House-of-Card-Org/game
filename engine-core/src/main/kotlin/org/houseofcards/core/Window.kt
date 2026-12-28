package org.houseofcards.core

import org.joml.Math.toRadians
import org.joml.Matrix4f
import org.joml.Vector2f
import org.joml.Vector2i
import org.lwjgl.glfw.Callbacks.glfwFreeCallbacks
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.opengl.GL
import org.lwjgl.system.MemoryUtil.NULL

class Window : AutoCloseable {

    typealias PointerHandler = (location: Vector2f, delta: Vector2f, button: Int, action: Int) -> Unit

    private val window: Long

    private data class Key(
        var now: Boolean,
        var pre: Boolean,
    )

    private val keys = mutableMapOf<Int, Key>()
    private val names = mutableMapOf<String, Int>()

    private val pointerHandlers = mutableListOf<PointerHandler>()

    private val cursors = mutableMapOf<Int, Long>()

    val viewport = Vector2i()
    val scale = Vector2f()
    val invScale = Vector2f()

    val cursorPosition = Vector2f()

    val viewportProjection = Matrix4f()
    val perspectiveProjection = Matrix4f()

    companion object {
        private val valid = setOf(
            GLFW_KEY_SPACE,
            GLFW_KEY_APOSTROPHE,
            GLFW_KEY_COMMA,
            GLFW_KEY_MINUS,
            GLFW_KEY_PERIOD,
            GLFW_KEY_SLASH,
            GLFW_KEY_0,
            GLFW_KEY_1,
            GLFW_KEY_2,
            GLFW_KEY_3,
            GLFW_KEY_4,
            GLFW_KEY_5,
            GLFW_KEY_6,
            GLFW_KEY_7,
            GLFW_KEY_8,
            GLFW_KEY_9,
            GLFW_KEY_SEMICOLON,
            GLFW_KEY_EQUAL,
            GLFW_KEY_A,
            GLFW_KEY_B,
            GLFW_KEY_C,
            GLFW_KEY_D,
            GLFW_KEY_E,
            GLFW_KEY_F,
            GLFW_KEY_G,
            GLFW_KEY_H,
            GLFW_KEY_I,
            GLFW_KEY_J,
            GLFW_KEY_K,
            GLFW_KEY_L,
            GLFW_KEY_M,
            GLFW_KEY_N,
            GLFW_KEY_O,
            GLFW_KEY_P,
            GLFW_KEY_Q,
            GLFW_KEY_R,
            GLFW_KEY_S,
            GLFW_KEY_T,
            GLFW_KEY_U,
            GLFW_KEY_V,
            GLFW_KEY_W,
            GLFW_KEY_X,
            GLFW_KEY_Y,
            GLFW_KEY_Z,
            GLFW_KEY_LEFT_BRACKET,
            GLFW_KEY_BACKSLASH,
            GLFW_KEY_RIGHT_BRACKET,
            GLFW_KEY_GRAVE_ACCENT,
            GLFW_KEY_WORLD_1,
            GLFW_KEY_WORLD_2,
            GLFW_KEY_ESCAPE,
            GLFW_KEY_ENTER,
            GLFW_KEY_TAB,
            GLFW_KEY_BACKSPACE,
            GLFW_KEY_INSERT,
            GLFW_KEY_DELETE,
            GLFW_KEY_RIGHT,
            GLFW_KEY_LEFT,
            GLFW_KEY_DOWN,
            GLFW_KEY_UP,
            GLFW_KEY_PAGE_UP,
            GLFW_KEY_PAGE_DOWN,
            GLFW_KEY_HOME,
            GLFW_KEY_END,
            GLFW_KEY_CAPS_LOCK,
            GLFW_KEY_SCROLL_LOCK,
            GLFW_KEY_NUM_LOCK,
            GLFW_KEY_PRINT_SCREEN,
            GLFW_KEY_PAUSE,
            GLFW_KEY_F1,
            GLFW_KEY_F2,
            GLFW_KEY_F3,
            GLFW_KEY_F4,
            GLFW_KEY_F5,
            GLFW_KEY_F6,
            GLFW_KEY_F7,
            GLFW_KEY_F8,
            GLFW_KEY_F9,
            GLFW_KEY_F10,
            GLFW_KEY_F11,
            GLFW_KEY_F12,
            GLFW_KEY_F13,
            GLFW_KEY_F14,
            GLFW_KEY_F15,
            GLFW_KEY_F16,
            GLFW_KEY_F17,
            GLFW_KEY_F18,
            GLFW_KEY_F19,
            GLFW_KEY_F20,
            GLFW_KEY_F21,
            GLFW_KEY_F22,
            GLFW_KEY_F23,
            GLFW_KEY_F24,
            GLFW_KEY_F25,
            GLFW_KEY_KP_0,
            GLFW_KEY_KP_1,
            GLFW_KEY_KP_2,
            GLFW_KEY_KP_3,
            GLFW_KEY_KP_4,
            GLFW_KEY_KP_5,
            GLFW_KEY_KP_6,
            GLFW_KEY_KP_7,
            GLFW_KEY_KP_8,
            GLFW_KEY_KP_9,
            GLFW_KEY_KP_DECIMAL,
            GLFW_KEY_KP_DIVIDE,
            GLFW_KEY_KP_MULTIPLY,
            GLFW_KEY_KP_SUBTRACT,
            GLFW_KEY_KP_ADD,
            GLFW_KEY_KP_ENTER,
            GLFW_KEY_KP_EQUAL,
            GLFW_KEY_LEFT_SHIFT,
            GLFW_KEY_LEFT_CONTROL,
            GLFW_KEY_LEFT_ALT,
            GLFW_KEY_LEFT_SUPER,
            GLFW_KEY_RIGHT_SHIFT,
            GLFW_KEY_RIGHT_CONTROL,
            GLFW_KEY_RIGHT_ALT,
            GLFW_KEY_RIGHT_SUPER,
            GLFW_KEY_MENU,
        )
    }

    private fun setSize(width: Int, height: Int) {
        viewport.set(width, height)

        viewportProjection.setOrtho2D(
            0.0f,
            width.toFloat(),
            height.toFloat(),
            0.0f,
        )
        perspectiveProjection.setPerspective(
            toRadians(90.0f),
            width.toFloat() / height.toFloat(),
            0.01f,
            100.0f,
        )
    }

    private fun setScale(x: Float, y: Float) {
        scale.set(x, y)
        invScale.set(1.0f / x, 1.0f / y)
    }

    constructor(
        width: Int,
        height: Int,
        title: String,
        fill: Boolean = false,
    ) : this(
        width,
        height,
        title,
        if (fill) glfwGetPrimaryMonitor() else NULL,
    )

    constructor(
        width: Int,
        height: Int,
        title: String,
        monitor: Long,
    ) {
        glfwDefaultWindowHints()
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE)
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 4)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 6)
        glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_NATIVE_CONTEXT_API)
        glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_API)
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
        glfwWindowHint(GLFW_SAMPLES, 4)
        glfwWindowHint(GLFW_SCALE_FRAMEBUFFER, GLFW_TRUE)

        window = glfwCreateWindow(width, height, title, monitor, NULL)
        require(window != NULL)

        glfwSetInputMode(window, GLFW_STICKY_KEYS, GLFW_TRUE)
        glfwSetInputMode(window, GLFW_LOCK_KEY_MODS, GLFW_TRUE)
        glfwSetInputMode(window, GLFW_CURSOR, GLFW_CURSOR_HIDDEN)

        val width = IntArray(1)
        val height = IntArray(1)
        glfwGetFramebufferSize(window, width, height)

        setSize(
            width[0],
            height[0],
        )

        val scaleX = FloatArray(1)
        val scaleY = FloatArray(1)
        glfwGetWindowContentScale(window, scaleX, scaleY)

        setScale(
            scaleX[0],
            scaleY[0],
        )

        glfwSetFramebufferSizeCallback(window) { _, width, height -> setSize(width, height) }
        glfwSetWindowContentScaleCallback(window) { _, x, y -> setScale(x, y) }

        glfwSetCursorPosCallback(window) { _, x, y ->
            cursorPosition.set(x.toFloat(), y.toFloat())

            val location = Vector2f(
                cursorPosition.x * scale.x,
                cursorPosition.y * scale.y,
            )
            val delta = Vector2f()

            for (block in pointerHandlers) {
                block(
                    location,
                    delta,
                    -1,
                    -1,
                )
            }
        }

        glfwSetMouseButtonCallback(window) { _, button, action, _ ->
            val location = Vector2f(
                cursorPosition.x * scale.x,
                cursorPosition.y * scale.y,
            )
            val delta = Vector2f()

            for (block in pointerHandlers) {
                block(
                    location,
                    delta,
                    button,
                    action,
                )
            }
        }

        glfwSetScrollCallback(window) { _, x, y ->
            val location = Vector2f(
                cursorPosition.x * scale.x,
                cursorPosition.y * scale.y,
            )
            val delta = Vector2f(
                x.toFloat(),
                y.toFloat(),
            )

            if (isKeyDown(GLFW_KEY_LEFT_SHIFT) || isKeyDown(GLFW_KEY_RIGHT_SHIFT))
                delta.set(delta.y, delta.x)

            for (block in pointerHandlers) {
                block(
                    location,
                    delta,
                    -1,
                    -1,
                )
            }
        }

        for (key in GLFW_KEY_SPACE..GLFW_KEY_LAST) {
            if (key !in valid)
                continue

            val code = glfwGetKeyScancode(key)
            if (code >= 0) {
                val name = glfwGetKeyName(key, code)
                if (name != null)
                    names[name.lowercase()] = key
            }

            val state = glfwGetKey(window, key)

            keys[key] = Key(state != GLFW_RELEASE, false)
        }

        names["escape"] = GLFW_KEY_ESCAPE
        names["enter"] = GLFW_KEY_ENTER
        names["tab"] = GLFW_KEY_TAB
        names["backspace"] = GLFW_KEY_BACKSPACE
        names["insert"] = GLFW_KEY_INSERT
        names["delete"] = GLFW_KEY_DELETE
        names["right"] = GLFW_KEY_RIGHT
        names["left"] = GLFW_KEY_LEFT
        names["down"] = GLFW_KEY_DOWN
        names["up"] = GLFW_KEY_UP
        names["page_up"] = GLFW_KEY_PAGE_UP
        names["page_down"] = GLFW_KEY_PAGE_DOWN
        names["home"] = GLFW_KEY_HOME
        names["end"] = GLFW_KEY_END
        names["caps-lock"] = GLFW_KEY_CAPS_LOCK
        names["scroll-lock"] = GLFW_KEY_SCROLL_LOCK
        names["num-lock"] = GLFW_KEY_NUM_LOCK
        names["print-screen"] = GLFW_KEY_PRINT_SCREEN
        names["pause"] = GLFW_KEY_PAUSE
        names["f1"] = GLFW_KEY_F1
        names["f2"] = GLFW_KEY_F2
        names["f3"] = GLFW_KEY_F3
        names["f4"] = GLFW_KEY_F4
        names["f5"] = GLFW_KEY_F5
        names["f6"] = GLFW_KEY_F6
        names["f7"] = GLFW_KEY_F7
        names["f8"] = GLFW_KEY_F8
        names["f9"] = GLFW_KEY_F9
        names["f10"] = GLFW_KEY_F10
        names["f11"] = GLFW_KEY_F11
        names["f12"] = GLFW_KEY_F12
        names["f13"] = GLFW_KEY_F13
        names["f14"] = GLFW_KEY_F14
        names["f15"] = GLFW_KEY_F15
        names["f16"] = GLFW_KEY_F16
        names["f17"] = GLFW_KEY_F17
        names["f18"] = GLFW_KEY_F18
        names["f19"] = GLFW_KEY_F19
        names["f20"] = GLFW_KEY_F20
        names["f21"] = GLFW_KEY_F21
        names["f22"] = GLFW_KEY_F22
        names["f23"] = GLFW_KEY_F23
        names["f24"] = GLFW_KEY_F24
        names["f25"] = GLFW_KEY_F25
        names["kp-0"] = GLFW_KEY_KP_0
        names["kp-1"] = GLFW_KEY_KP_1
        names["kp-2"] = GLFW_KEY_KP_2
        names["kp-3"] = GLFW_KEY_KP_3
        names["kp-4"] = GLFW_KEY_KP_4
        names["kp-5"] = GLFW_KEY_KP_5
        names["kp-6"] = GLFW_KEY_KP_6
        names["kp-7"] = GLFW_KEY_KP_7
        names["kp-8"] = GLFW_KEY_KP_8
        names["kp-9"] = GLFW_KEY_KP_9
        names["kp-decimal"] = GLFW_KEY_KP_DECIMAL
        names["kp-divide"] = GLFW_KEY_KP_DIVIDE
        names["kp-multiply"] = GLFW_KEY_KP_MULTIPLY
        names["kp-subtract"] = GLFW_KEY_KP_SUBTRACT
        names["kp-add"] = GLFW_KEY_KP_ADD
        names["kp-enter"] = GLFW_KEY_KP_ENTER
        names["kp-equal"] = GLFW_KEY_KP_EQUAL
        names["left-shift"] = GLFW_KEY_LEFT_SHIFT
        names["left-control"] = GLFW_KEY_LEFT_CONTROL
        names["left-alt"] = GLFW_KEY_LEFT_ALT
        names["left-super"] = GLFW_KEY_LEFT_SUPER
        names["right-shift"] = GLFW_KEY_RIGHT_SHIFT
        names["right-control"] = GLFW_KEY_RIGHT_CONTROL
        names["right-alt"] = GLFW_KEY_RIGHT_ALT
        names["right-super"] = GLFW_KEY_RIGHT_SUPER
        names["menu"] = GLFW_KEY_MENU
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

    fun shouldClose(value: Boolean) {
        glfwSetWindowShouldClose(window, value)
    }

    fun swapBuffers() {
        glfwMakeContextCurrent(window)
        glfwSwapBuffers(window)
    }

    fun pollKeys() {
        for ((key, entry) in keys) {
            val state = glfwGetKey(window, key)

            entry.pre = entry.now
            entry.now = state != GLFW_RELEASE
        }
    }

    fun isKeyDown(key: Int): Boolean {
        val entry = keys[key]
            ?: return false
        return entry.now
    }

    fun isKeyDown(name: String): Boolean {
        val key = names[name.lowercase()]
            ?: return false
        return isKeyDown(key)
    }

    fun isKeyUp(key: Int): Boolean {
        val entry = keys[key]
            ?: return false
        return !entry.now
    }

    fun isKeyUp(name: String): Boolean {
        val key = names[name.lowercase()]
            ?: return false
        return isKeyUp(key)
    }

    fun isKeyPress(key: Int): Boolean {
        val entry = keys[key]
            ?: return false
        return !entry.pre && entry.now
    }

    fun isKeyPress(name: String): Boolean {
        val key = names[name.lowercase()]
            ?: return false
        return isKeyPress(key)
    }

    fun isKeyRelease(key: Int): Boolean {
        val entry = keys[key]
            ?: return false
        return entry.pre && !entry.now
    }

    fun isKeyRelease(name: String): Boolean {
        val key = names[name.lowercase()]
            ?: return false
        return isKeyRelease(key)
    }

    fun isKeyHold(key: Int): Boolean {
        val entry = keys[key]
            ?: return false
        return entry.pre && entry.now
    }

    fun isKeyHold(name: String): Boolean {
        val key = names[name.lowercase()]
            ?: return false
        return isKeyHold(key)
    }

    fun onPointer(block: PointerHandler) {
        pointerHandlers.add(block)
    }

    fun setCursor(shape: Int) {
        val cursor = cursors.getOrPut(shape) { glfwCreateStandardCursor(shape) }
        glfwSetCursor(window, cursor)
    }

    fun setCursor(shape: Int, cursor: Long) {
        cursors[shape] = cursor
    }

    override fun close() {
        for (cursor in cursors.values.toSet())
            glfwDestroyCursor(cursor)
        cursors.clear()

        glfwFreeCallbacks(window)
        glfwDestroyWindow(window)
    }
}
