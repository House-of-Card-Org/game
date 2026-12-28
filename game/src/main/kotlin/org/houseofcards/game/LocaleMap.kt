package org.houseofcards.game

import kotlin.reflect.KProperty

class LocaleMap(val values: Map<String, String>) {

    private class Proxy(
        private val values: Map<String, String>,
        private val key: String,
    ) {
        operator fun getValue(thisRef: Any?, property: KProperty<*>): String {
            return values.getValue(key)
        }
    }

    private fun proxy(key: String): Proxy =
        Proxy(values, key)

    val menuBack by proxy("menu.back")
    val menuTitle by proxy("menu.title")
    val menuMainNewGame by proxy("menu.main.new-game")
    val menuMainSettings by proxy("menu.main.settings")
    val menuMainCredits by proxy("menu.main.credits")
    val menuMainExit by proxy("menu.main.exit")
    val menuNewGameTitle by proxy("menu.new-game.title")
    val menuSettingsTitle by proxy("menu.settings.title")
    val menuCreditsTitle by proxy("menu.credits.title")
    val menuExitTitle by proxy("menu.exit.title")
    val menuExitText by proxy("menu.exit.text")
    val menuExitCancel by proxy("menu.exit.cancel")
    val menuExitConfirm by proxy("menu.exit.confirm")

    fun label(hero: String): String =
        values.getValue("hero.$hero.label")

    fun description(hero: String): String =
        values.getValue("hero.$hero.description")

    fun label(hero: String, card: String): String =
        values.getValue("card.$hero.$card.label")

    fun description(hero: String, card: String): String =
        values.getValue("card.$hero.$card.description")

    fun option(hero: String, card: String, option: String): String =
        values.getValue("option.$hero.$card.$option")
}
