package org.houseofcards.core.ui

sealed interface UiDimension {

    object Auto : UiDimension
    object Fill : UiDimension

    class Fixed(val size: Float) : UiDimension
    class Ratio(val ratio: Float) : UiDimension
}
