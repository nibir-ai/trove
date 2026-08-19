package com.trove.journal.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

object TroveMotion {
    const val Quick = 180
    const val Standard = 240
    const val Deliberate = 320

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> responsiveSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )

    fun <T> tactilePressSpring() = spring<T>(
        dampingRatio = 0.7f,
        stiffness = 500f
    )
}
