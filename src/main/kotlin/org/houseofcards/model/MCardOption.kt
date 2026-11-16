package org.houseofcards.model

class MCardOption(
    val id: String,
    /**
     * weight of the option in the resulting damage counter
     */
    val weight: Float = 1.0f,
)
