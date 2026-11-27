package org.houseofcards.engine

import java.io.InputStream

sealed interface Resource {

    companion object {
        fun from(name: String): Resource = when {
            name.startsWith("${Audio.PREFIX}/") -> Audio(name)
            name.startsWith("${Data.PREFIX}/") -> Data(name)
            name.startsWith("${Drawable.PREFIX}/") -> Drawable(name)
            name.startsWith("${Font.PREFIX}/") -> Font(name)
            name.startsWith("${Locale.PREFIX}/") -> Locale(name)
            name.startsWith("${Object.PREFIX}/") -> Object(name)
            name.startsWith("${Pipeline.PREFIX}/") -> Pipeline(name)
            name.startsWith("${Shader.PREFIX}/") -> Shader(name)
            else -> error("invalid resource name '$name'")
        }
    }

    val key: String
    val name: String

    fun <T> open(block: (InputStream) -> T): T =
        (Thread.currentThread().contextClassLoader.getResourceAsStream(name)
            ?: error("failed to open resource $name")).use(block)

    class Audio(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "audio"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }

    class Data(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "data"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }

    class Drawable(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "drawable"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }

    class Font(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "font"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }

    class Locale(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "locale"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }

    class Object(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "object"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }

    class Pipeline(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "pipeline"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }

    class Shader(
        override val name: String,
    ) : Resource {
        companion object {
            const val PREFIX = "shader"
        }

        override val key: String = name
            .replace('/', '.')
            .substringAfter("$PREFIX.")
            .substringBeforeLast('.')
    }
}
