package org.houseofcards.model

class MCard(
    val id: String,
    /**
     * controls the amount of damage this card deals, range [0,1]
     */
    val level: Float,
    /**
     * list of correct options
     */
    val correct: List<MCardOption> = emptyList(),
    /**
     * list of incorrect options
     */
    val incorrect: List<MCardOption> = emptyList(),
)
