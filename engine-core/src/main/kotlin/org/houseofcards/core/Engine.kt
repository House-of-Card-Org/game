package org.houseofcards.core

import org.houseofcards.core.gl.GlProgram
import org.houseofcards.core.plugin.PluginData
import org.houseofcards.core.plugin.PluginDescriptor
import org.houseofcards.core.plugin.PluginDirectoryClassLoader
import org.houseofcards.core.plugin.PluginZipFileClassLoader
import org.houseofcards.core.resource.Resource
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWErrorCallback
import java.io.InputStream
import java.util.zip.ZipFile
import kotlin.io.path.*
import kotlin.math.ceil
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.cast
import kotlin.reflect.full.isSubclassOf
import kotlin.reflect.full.primaryConstructor
import kotlin.time.*

class Engine(injectedPlugins: List<String>) : AutoCloseable, Runnable {

    class ProgramRegistry {
        lateinit var font: GlProgram
        lateinit var flat: GlProgram

        val named = mutableMapOf<String, GlProgram>()

        operator fun contains(name: String): Boolean =
            name in named

        operator fun get(name: String): GlProgram =
            named[name] ?: error("undefined value '$name'")

        operator fun set(name: String, program: GlProgram) {
            named[name] = program
        }

        operator fun getValue(thisRef: Any?, property: KProperty<*>): GlProgram =
            named.getValue(thisRef, property)

        operator fun setValue(thisRef: Any?, property: KProperty<*>, value: GlProgram) {
            named.setValue(thisRef, property, value)
        }
    }

    class MeshRegistry {
        lateinit var plane: Mesh

        val named = mutableMapOf<String, Mesh>()

        operator fun contains(name: String): Boolean =
            name in named

        operator fun get(name: String): Mesh =
            named[name] ?: error("undefined value '$name'")

        operator fun set(name: String, program: Mesh) {
            named[name] = program
        }

        operator fun getValue(thisRef: Any?, property: KProperty<*>): Mesh =
            named.getValue(thisRef, property)

        operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Mesh) {
            named.setValue(thisRef, property, value)
        }
    }

    private class Layer(
        var active: Boolean,
        val block: Engine.() -> Unit,
    )

    private val onStart = mutableListOf<Engine.() -> Unit>()
    private val onFrame = mutableListOf<Engine.() -> Unit>()
    private val onStop = mutableListOf<Engine.() -> Unit>()

    private val layers = mutableListOf<Layer>()

    private val slot = (1.0 / 120.0).toDuration(DurationUnit.SECONDS)

    private val resources: Map<KClass<out Resource>, Map<String, Resource>>
    private val plugins: List<PluginData>
    private val instances: List<Plugin>

    val window: Window

    var start: Instant = Instant.DISTANT_FUTURE
        private set
    var frame: Instant = Instant.DISTANT_FUTURE
        private set
    var delta: Duration = Duration.ZERO
        private set

    val time: Duration
        get() = frame - start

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

        window = Window(1200, 800, "Engine", true)

        val resources = mutableMapOf<KClass<out Resource>, MutableMap<String, Resource>>()
        val plugins = mutableListOf<PluginData>()
        val instances = mutableListOf<Plugin>()

        val loader = Thread.currentThread().contextClassLoader

        for (injected in injectedPlugins) {
            val entry = Path(injected)

            when {
                entry.isDirectory() -> {
                    val indexEntry = entry / "index.json"
                    if (indexEntry.notExists()) {
                        error("in directory $entry: missing plugin index")
                    }

                    val pluginDescriptor = indexEntry
                        .inputStream()
                        .use { it.bufferedReader().readText() }
                        .let(::parseJson)
                        .fromJson<PluginDescriptor>()

                    val pluginLoader = PluginDirectoryClassLoader(entry, loader)

                    plugins += PluginData(pluginDescriptor, pluginLoader)
                }

                entry.endsWith(".jar") || entry.endsWith(".zip") -> {
                    val zip = ZipFile(entry.toFile())
                    val indexEntry = zip.getEntry("index.json")
                        ?: error("in zip file $entry: missing plugin index")

                    val pluginDescriptor = zip
                        .getInputStream(indexEntry)
                        .use { it.bufferedReader().readText() }
                        .let(::parseJson)
                        .fromJson<PluginDescriptor>()

                    val pluginLoader = PluginZipFileClassLoader(entry, zip, loader)

                    plugins += PluginData(pluginDescriptor, pluginLoader)
                }

                else -> continue
            }
        }

        for (entry in Path("plugins").walk()) {
            if (entry.isDirectory())
                continue
            if (!entry.endsWith(".jar") && !entry.endsWith(".zip"))
                continue

            val zip = ZipFile(entry.toFile())
            val indexEntry = zip.getEntry("index.json")
                ?: error("in zip file $entry: missing plugin index entry")

            val pluginDescriptor = zip
                .getInputStream(indexEntry)
                .use { it.bufferedReader().readText() }
                .let(::parseJson)
                .fromJson<PluginDescriptor>()

            val pluginLoader = PluginZipFileClassLoader(entry, zip, loader)

            plugins += PluginData(pluginDescriptor, pluginLoader)
        }

        for (name in listOf(
            "object/plane.json",
            "pipeline/flat.json",
            "pipeline/font.json",
            "shader/flat-vertex.json",
            "shader/flat-fragment.json",
            "shader/font-vertex.json",
            "shader/font-fragment.json",
        )) {
            val resource = Resource.fromOrNull(loader, name)
                ?: continue

            resources.getOrPut(
                resource::class,
                ::mutableMapOf,
            )[resource.key] = resource
        }

        for (plugin in plugins) {
            for (name in plugin.loader.entries) {
                val resource = Resource.fromOrNull(plugin.loader, name)
                    ?: continue

                resources.getOrPut(
                    resource::class,
                    ::mutableMapOf,
                )[resource.key] = resource
            }

            when (val entry = plugin.descriptor.entry) {
                null -> Unit
                else -> {
                    val klass = plugin.loader.loadClass(entry).kotlin
                    require(klass.isSubclassOf(Plugin::class))

                    val constructor =
                        when (val c = klass.primaryConstructor) {
                            null -> klass.constructors.singleOrNull { it.parameters.isEmpty() }
                                ?: error("plugin $plugin: missing primary constructor in $klass")

                            else -> c
                        }

                    instances += constructor.call() as Plugin
                }
            }
        }

        // <root>
        // +- index.json
        // +- some-class.class
        // +- ...
        // +- audio
        //    +- some-audio.json
        //    +- some-audio.mp3
        //    +- ...
        // +- data
        //    +- some-data.json
        //    +- ...
        // +- drawable
        //    +- some-drawable.json
        //    +- some-drawable.png
        //    +- ...
        // +- font
        //    +- some-font.json
        //    +- some-font.ttf
        //    +- ...
        // +- locale
        //    +- some-locale.json
        //    +- ...
        // +- object
        //    +- some-object.json
        //    +- some-object.obj
        //    +- ...
        // +- pipeline
        //    +- some-pipeline.json
        //    +- ...
        // +- shader
        //    +- some-shader.json
        //    +- some-shader.glsl
        //    +- ...

        this.resources = resources
        this.plugins = plugins
        this.instances = instances

        for (instance in instances)
            instance.entry()
    }

    fun <T : Resource> resource(klass: KClass<out T>, name: String): T {
        val entries = resources.getOrDefault(klass, emptyMap())
        val value = entries[name] ?: error("missing resource '$name'")
        return klass.cast(value)
    }

    fun <T : Resource> resources(klass: KClass<out T>): List<T> {
        val entries = resources.getOrDefault(klass, emptyMap())
        return entries.values
            .map(klass::cast)
    }

    fun <T : Resource> resources(klass: KClass<out T>, prefix: String): List<T> {
        val entries = resources.getOrDefault(klass, emptyMap())
        return entries.values
            .filter { it.key.startsWith(prefix) }
            .map(klass::cast)
    }

    inline fun <reified T : Resource> resource(name: String): T {
        return resource(T::class, name)
    }

    inline fun <reified T : Resource> resources(): List<T> {
        return resources(T::class)
    }

    inline fun <reified T : Resource> resources(prefix: String): List<T> {
        return resources(T::class, prefix)
    }

    fun <T> open(loader: ClassLoader, name: String, block: (InputStream) -> T): T {
        return (loader.getResourceAsStream(name) ?: error("failed to open resource $name")).use(block)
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

    fun disableAll() {
        layers.forEach { it.active = false }
    }

    override fun run() {
        onStart.forEach(this::apply)

        val now = Clock.System.now()
        start = now
        frame = now

        while (true) {
            if (frame()) {
                break
            }
        }

        start = Instant.DISTANT_FUTURE
        frame = Instant.DISTANT_FUTURE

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
        delta = now - frame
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
        for (instance in instances)
            instance.close()

        for (plugin in plugins)
            plugin.close()

        for ((_, group) in resources)
            for ((_, resource) in group)
                resource.close()

        window.close()

        glfwTerminate()
        glfwSetErrorCallback(null)?.free()
    }
}
