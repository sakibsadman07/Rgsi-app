package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Native Android equivalent of CSS `prefers-reduced-motion: reduce`.
 * Returns true when the user disabled system animations in Accessibility / Developer Options.
 */
fun isSystemReducedMotion(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale <= 0f
    } catch (_: Throwable) {
        false
    }
}

/** Lightweight check used only by [com.example.data.PerformanceMode.AUTO]. */
fun isLowRamAndroidDevice(context: Context): Boolean {
    return try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true
    } catch (_: Throwable) {
        false
    }
}

/**
 * Shared scroll/jank coordinator so ambient background motion pauses immediately
 * during active scrolling/touch flings or repeated slow frames, while essential
 * UI transitions (tab fade, button press feedback) remain smooth and enabled.
 */
@Stable
class AmbientMotionState {
    var isScrolling by mutableStateOf(false)
        internal set

    var isThrottledForJank by mutableStateOf(false)
        internal set

    var lastScrollEventMillis by mutableStateOf(0L)
        internal set

    fun markScrollActive(nowMillis: Long = System.currentTimeMillis()) {
        lastScrollEventMillis = nowMillis
        if (!isScrolling) isScrolling = true
    }

    fun markScrollIdle() {
        if (isScrolling) isScrolling = false
    }

    fun throttleAmbientForSession() {
        if (!isThrottledForJank) isThrottledForJank = true
    }
}

val LocalAmbientMotionState = compositionLocalOf { AmbientMotionState() }

/**
 * Consistent, subtle GPU-only tab switch transition (`opacity` + tiny `scale`).
 * Zero layout thrashing; switches instantaneously when [reduceMotion] is true.
 */
fun tabTransitionSpec(reduceMotion: Boolean): ContentTransform {
    if (reduceMotion) {
        return EnterTransition.None togetherWith ExitTransition.None
    }
    val enter = fadeIn(
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
    ) + scaleIn(
        initialScale = 0.992f,
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
    )
    val exit = fadeOut(
        animationSpec = tween(durationMillis = 115, easing = FastOutSlowInEasing)
    )
    return enter togetherWith exit
}

/**
 * Subtle GPU-composited tap feedback (`scaleX`/`scaleY` via [graphicsLayer]).
 * No bouncy overshoot; no-op when [reduceMotion] is true.
 */
fun Modifier.pressScaleFeedback(
    interactionSource: InteractionSource,
    reduceMotion: Boolean,
    pressedScale: Float = 0.965f
): Modifier = if (reduceMotion) {
    this
} else {
    composed {
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) pressedScale else 1f,
            animationSpec = tween(
                durationMillis = if (isPressed) 80 else 130,
                easing = FastOutSlowInEasing
            ),
            label = "press_scale"
        )
        this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }
}

/**
 * One-shot subtle entrance animation (`opacity` + tiny Y translation via [graphicsLayer]).
 * Intended strictly for the first few visible cards (`enabled = index < 4`) so fast scrolling
 * never animates dozens of items at once or triggers layout passes.
 */
fun Modifier.subtleCardEntrance(
    reduceMotion: Boolean,
    enabled: Boolean = true,
    delayMs: Int = 0
): Modifier = if (reduceMotion || !enabled) {
    this
} else {
    composed {
        val progress = remember { Animatable(0f) }
        val offsetPx = with(LocalDensity.current) { 8.dp.toPx() }
        LaunchedEffect(Unit) {
            if (delayMs > 0) delay(delayMs.toLong().coerceAtMost(120L))
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
        this.graphicsLayer {
            val p = progress.value
            alpha = 0.88f + (0.12f * p)
            translationY = (1f - p) * offsetPx
        }
    }
}
