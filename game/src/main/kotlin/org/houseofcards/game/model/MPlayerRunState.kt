package org.houseofcards.game.model

class MPlayerRunState(
    var maxHealthPoints: Long = 1000L,
    var healthPoints: Long = maxHealthPoints,
    val stash: MutableSet<String> = mutableSetOf(),
    var experience: Long = 0L,
) {
    var health: Double
        get() = healthPoints.toDouble() / maxHealthPoints.toDouble()
        set(value) {
            healthPoints = (value.coerceIn(0.0, 1.0) * maxHealthPoints.toDouble()).toLong()
        }
}
