package org.houseofcards.game.model

class MEnemyRoundState(
    var maxHealthPoints: Long = 1000L,
    var healthPoints: Long = maxHealthPoints,
    val deck: MutableSet<String> = mutableSetOf(),
) {
    var health: Double
        get() = healthPoints.toDouble() / maxHealthPoints.toDouble()
        set(value) {
            healthPoints = (value.coerceIn(0.0, 1.0) * maxHealthPoints.toDouble()).toLong()
        }
}
