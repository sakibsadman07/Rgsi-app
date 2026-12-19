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
        darkVeilColor = Color(0xFF05060A).copy(alpha = 0.24f),
        lightVeilColor = Color.White.copy(alpha = 0.18f),
        darkAmbientGlowColor = Color(0xFFA78BFA).copy(alpha = 0.09f),
        lightAmbientGlowColor = Color.White.copy(alpha = 0.16f)
    )
}
