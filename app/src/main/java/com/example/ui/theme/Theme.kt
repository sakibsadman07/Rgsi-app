package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DefaultScheduleData
import com.example.data.PerformanceMode
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.parseHexColor
import com.example.ui.components.isLowRamAndroidDevice
import com.example.ui.components.isSystemReducedMotion

@Immutable
data class AccentGradient(
    val start: Color,
    val end: Color,
    val isLiteMode: Boolean,
    val isDark: Boolean,
    val reduceMotion: Boolean = isLiteMode,
    val winterThemeEnabled: Boolean = false,
    val activeSeason: AppSeason = AppSeason.NONE
)

val LocalAccentGradient = staticCompositionLocalOf {
    AccentGradient(
        start = Color(0xFF0F766E),
        end = Color(0xFF0284C7),
        isLiteMode = false,
        isDark = false,
        reduceMotion = false
    )
}

@Composable
fun RgsiAppTheme(
    preferences: UserPreferences,
    content: @Composable () -> Unit
) {
    val isDark = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Keep system status bar & navigation bar icon colors synced with app theme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    val basePrimary: Color
    val baseSecondary: Color
    val colorScheme = remember(isDark, preferences.swatchIndex, preferences.customColorHex) {
        val swatch = DefaultScheduleData.presetSwatches
            .getOrElse(preferences.swatchIndex) { DefaultScheduleData.presetSwatches.first() }
        val customColor = preferences.customColorHex?.let { parseHexColor(it, swatch.primaryColor) }
        val primary = customColor ?: swatch.primaryColor
        val secondary = if (customColor != null) {
            lerp(customColor, Color(0xFF0EA5E9), 0.35f)
        } else {
            swatch.secondaryColor
        }
        Triple(
            primary,
            secondary,
            if (isDark) {
                val liftedPrimary = lerp(primary, Color.White, 0.32f)
                val liftedSecondary = lerp(secondary, Color.White, 0.28f)
                darkColorScheme(
                    primary = liftedPrimary,
                    onPrimary = Color(0xFF061316),
                    primaryContainer = lerp(primary, DarkSurface, 0.62f),
                    onPrimaryContainer = lerp(primary, Color.White, 0.78f),
                    secondary = liftedSecondary,
                    onSecondary = Color(0xFF061316),
                    secondaryContainer = lerp(secondary, DarkSurface, 0.68f),
                    onSecondaryContainer = lerp(secondary, Color.White, 0.80f),
                    background = DarkBackground,
                    onBackground = DarkOnSurface,
                    surface = DarkSurface,
                    onSurface = DarkOnSurface,
                    surfaceVariant = DarkSurfaceVariant,
                    onSurfaceVariant = DarkOnSurfaceVariant,
                    surfaceTint = Color.Transparent,
                    surfaceContainerLowest = DarkBackground,
                    surfaceContainerLow = DarkSurfaceLow,
                    surfaceContainer = DarkSurfaceContainer,
                    surfaceContainerHigh = DarkSurfaceHigh,
                    surfaceContainerHighest = DarkSurfaceVariant,
                    outline = DarkOutline,
                    outlineVariant = DarkOutlineVariant,
                    error = Color(0xFFF87171),
                    onError = Color(0xFF2B0707),
                    errorContainer = Color(0xFF450A0A),
                    onErrorContainer = Color(0xFFFECACA)
                )
            } else {
                lightColorScheme(
                    primary = primary,
                    onPrimary = Color.White,
                    primaryContainer = lerp(primary, Color.White, 0.86f),
                    onPrimaryContainer = lerp(primary, Color.Black, 0.36f),
                    secondary = secondary,
                    onSecondary = Color.White,
                    secondaryContainer = lerp(secondary, Color.White, 0.87f),
                    onSecondaryContainer = lerp(secondary, Color.Black, 0.36f),
                    background = LightBackground,
                    onBackground = LightOnSurface,
                    surface = LightSurface,
                    onSurface = LightOnSurface,
                    surfaceVariant = LightSurfaceVariant,
                    onSurfaceVariant = LightOnSurfaceVariant,
                    surfaceTint = Color.Transparent,
                    surfaceContainerLowest = LightSurface,
                    surfaceContainerLow = LightSurfaceLow,
                    surfaceContainer = LightSurfaceContainer,
                    surfaceContainerHigh = LightSurfaceHigh,
                    surfaceContainerHighest = LightSurfaceVariant,
                    outline = LightOutline,
                    outlineVariant = LightOutlineVariant,
                    error = Color(0xFFDC2626),
                    onError = Color.White,
                    errorContainer = Color(0xFFFEE2E2),
                    onErrorContainer = Color(0xFF991B1B)
                )
            }
        )
    }.let { (p, s, scheme) ->
        basePrimary = p
        baseSecondary = s
        scheme
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isLowRam = remember(context) { isLowRamAndroidDevice(context) }
    var systemReducedMotion by remember(context) {
        mutableStateOf(isSystemReducedMotion(context))
    }
    var localDateKey by remember {
        mutableStateOf(RajshahiSeasonCalendar.localDateKey(System.currentTimeMillis()))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                systemReducedMotion = isSystemReducedMotion(context)
                localDateKey = RajshahiSeasonCalendar.localDateKey(System.currentTimeMillis())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isLiteMode = preferences.performanceMode == PerformanceMode.LITE ||
        (preferences.performanceMode == PerformanceMode.AUTO && isLowRam)
    val reduceMotion = isLiteMode || systemReducedMotion
    val detectedSeason = remember(
        localDateKey,
        preferences.winterThemeEnabled,
        isLiteMode,
        preferences.ramadanConfig
    ) {
        resolveEffectiveSeason(
            timeMillis = System.currentTimeMillis(),
            seasonalEnabled = preferences.winterThemeEnabled,
            isLiteMode = isLiteMode,
            ramadanConfig = preferences.ramadanConfig
        )
    }
    val accentGradient = remember(
        basePrimary,
        baseSecondary,
        isLiteMode,
        isDark,
        reduceMotion,
        preferences.winterThemeEnabled,
        detectedSeason
    ) {
        AccentGradient(
            start = basePrimary,
            end = baseSecondary,
            isLiteMode = isLiteMode,
            isDark = isDark,
            reduceMotion = reduceMotion,
            winterThemeEnabled = preferences.winterThemeEnabled && detectedSeason != AppSeason.NONE,
            activeSeason = detectedSeason
        )
    }

    val baseDensity = LocalDensity.current
    val safeScale = preferences.uiScale.coerceIn(0.80f, 1.25f)
    val scaledDensity = remember(baseDensity.density, baseDensity.fontScale, safeScale) {
        Density(
            density = baseDensity.density * safeScale,
            fontScale = baseDensity.fontScale
        )
    }
    val typography = remember(preferences.language) {
        buildAppTypography(preferences.language)
    }

    CompositionLocalProvider(
        LocalAccentGradient provides accentGradient,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
