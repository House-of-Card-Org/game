package org.houseofcards.engine

import org.houseofcards.core.Engine

fun main(args: Array<String>) {
    val injectedPlugins = mutableListOf<String>()

    var i = 0
    while (i < args.size) {
        when (args[i++]) {
            "--plugin" -> {
                require(i < args.size)
                injectedPlugins += args[i++]
            }

            else -> Unit
        }
    }

    Engine(injectedPlugins).use(Engine::run)
}
