package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R

/**
 * Centralized, standalone background configuration decoupled from card styling.
 * To swap or remove the app wallpaper later, update only the resource IDs or colors here.
 */
@Immutable
data class AppBackgroundSpec(
    @DrawableRes val darkBackgroundRes: Int?,
    @DrawableRes val lightBackgroundRes: Int?,
    val darkFallbackColor: Color,
    val lightFallbackColor: Color,
    val darkVeilColor: Color,
    val lightVeilColor: Color,
    val darkAmbientGlowColor: Color,
    val lightAmbientGlowColor: Color
)

object AppBackgroundConfig {
    val default = AppBackgroundSpec(
        darkBackgroundRes = R.drawable.bg_dark_topo,
        lightBackgroundRes = R.drawable.bg_light_topo,
        darkFallbackColor = DarkBackground,
        lightFallbackColor = LightBackground,
        darkVeilColor = Color(0xFF04060D).copy(alpha = 0.28f),
        lightVeilColor = Color.White.copy(alpha = 0.18f),
        darkAmbientGlowColor = Color(0xFF60A5FA).copy(alpha = 0.08f),
        lightAmbientGlowColor = Color.White.copy(alpha = 0.16f)
    )
}
