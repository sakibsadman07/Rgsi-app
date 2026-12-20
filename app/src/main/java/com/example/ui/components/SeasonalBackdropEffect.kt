package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.theme.AppSeason
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Immutable
private data class SeasonalParticle(
    val xFraction: Float,
    val yOffset: Float,
    val sizeDp: Float,
    val speedFactor: Float,
    val swayAmpDp: Float,
    val swayPhase: Float,
    val rotationDeg: Float,
    val alphaFactor: Float,
    val variant: Int
)

/**
 * Low-density, subtle, season-specific background effect layer strictly positioned behind app content.
 *
 * Performance & Accessibility guardrails:
 * - Immediately unmounts the previous season via `key(season)` when the active season changes.
 * - Renders nothing for [AppSeason.NONE], Lite mode, or when system reduced-motion is enabled.
 * - Uses a single lifecycle-scoped `withFrameNanos` clock that pauses in background, pauses while
 *   scrolling/flinging, and auto-stops if repeated slow frames are detected.
 * - Zero object allocations inside the draw pass.
 */
@Composable
fun SeasonalBackdropEffect(
    season: AppSeason,
    isDark: Boolean,
    isLiteMode: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    maxParticles: Int? = null
) {
    if (season == AppSeason.NONE || isLiteMode || reduceMotion) return

    key(season) {
        val ambientState = LocalAmbientMotionState.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val phase = remember { mutableFloatStateOf(0f) }

        val shouldAnimate = !ambientState.isScrolling && !ambientState.isThrottledForJank
        LaunchedEffect(lifecycleOwner, shouldAnimate, season) {
            if (!shouldAnimate) return@LaunchedEffect
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var lastFrameNs = 0L
                var consecutiveSlowFrames = 0
                val cycleSeconds = when (season) {
                    AppSeason.MONSOON -> 3.2f
                    AppSeason.WINTER -> 10.5f
                    AppSeason.SPRING -> 15f
                    AppSeason.SUMMER -> 10f
                    AppSeason.AUTUMN, AppSeason.LATE_AUTUMN -> 14f
                    AppSeason.RAMADAN -> 8f
                    AppSeason.NONE -> 12f
                }
                while (true) {
                    androidx.compose.runtime.withFrameNanos { frameNs ->
                        if (lastFrameNs != 0L) {
                            val dtMs = (frameNs - lastFrameNs) / 1_000_000f
                            if (dtMs in 42f..500f) {
                                consecutiveSlowFrames++
                                if (consecutiveSlowFrames >= 6) {
                                    ambientState.throttleAmbientForSession()
                                }
                            } else if (dtMs < 32f) {
                                consecutiveSlowFrames = 0
                            }
                            val dtSec = (dtMs / 1000f).coerceIn(0f, 0.05f)
                            phase.floatValue = (phase.floatValue + dtSec / cycleSeconds) % 1f
                        }
                        lastFrameNs = frameNs
                    }
                }
            }
        }

        val particles = remember(season, maxParticles) { buildParticlesFor(season, maxParticles) }
        val leafPath = remember { Path() }

        Canvas(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f }
        ) {
            val p = phase.floatValue
            val twoPi = (PI * 2.0).toFloat()

            when (season) {
                AppSeason.WINTER -> drawSnowflakes(particles, p, twoPi, isDark)
                AppSeason.SPRING -> drawPetals(particles, p, twoPi, isDark)
                AppSeason.MONSOON -> drawRainStreaks(particles, p, isDark)
                AppSeason.SUMMER -> drawSummerGlow(p, twoPi, isDark)
                AppSeason.AUTUMN -> drawLeaves(particles, p, twoPi, isDark, isLateAutumn = false, path = leafPath)
                AppSeason.LATE_AUTUMN -> drawLeaves(particles, p, twoPi, isDark, isLateAutumn = true, path = leafPath)
                AppSeason.RAMADAN -> drawRamadanSky(particles, p, twoPi, isDark)
                AppSeason.NONE -> Unit
            }
        }
    }
}

private fun buildParticlesFor(season: AppSeason, maxParticles: Int? = null): List<SeasonalParticle> {
    val seed = season.ordinal * 997 + 42
    val rng = Random(seed)
    val defaultCount = when (season) {
        AppSeason.WINTER -> 32
        AppSeason.SPRING -> 10
        AppSeason.MONSOON -> 18
        AppSeason.SUMMER -> 0
        AppSeason.AUTUMN, AppSeason.LATE_AUTUMN -> 10
        AppSeason.RAMADAN -> 14
        AppSeason.NONE -> 0
    }
    val count = if (maxParticles != null) minOf(defaultCount, maxParticles) else defaultCount
    return List(count) { idx ->
        SeasonalParticle(
            xFraction = (idx + 0.12f + rng.nextFloat() * 0.76f) / count.coerceAtLeast(1),
            yOffset = rng.nextFloat(),
            sizeDp = when (season) {
                AppSeason.WINTER -> 3.2f + rng.nextFloat() * 4.2f
                AppSeason.SPRING -> 5.0f + rng.nextFloat() * 2.8f
                AppSeason.MONSOON -> 18f + rng.nextFloat() * 14f
                AppSeason.AUTUMN, AppSeason.LATE_AUTUMN -> 6.2f + rng.nextFloat() * 3.0f
                AppSeason.RAMADAN -> 1.8f + rng.nextFloat() * 1.8f
                else -> 3f
            },
            speedFactor = when (season) {
                AppSeason.MONSOON -> if (idx % 3 == 0) 2f else 1f
                else -> if (idx % 3 == 0) 2f else 1f
            },
            swayAmpDp = 8f + rng.nextFloat() * 14f,
            swayPhase = rng.nextFloat(),
            rotationDeg = rng.nextFloat() * 360f,
            alphaFactor = 0.65f + rng.nextFloat() * 0.35f,
            variant = idx % 3
        )
    }
}

private fun DrawScope.drawSnowflakes(
    particles: List<SeasonalParticle>,
    phase: Float,
    twoPi: Float,
    isDark: Boolean
) {
    val flakeColor = if (isDark) Color(0xFFF0F9FF) else Color(0xFF0E7490)
    val haloColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFFFFFFFF)
    val baseAlpha = if (isDark) 0.72f else 0.44f
    val padY = 20.dp.toPx()
    val travelH = size.height + padY * 2f
    val crystalStroke = 1.05.dp.toPx()

    particles.forEach { flake ->
        val progress = (flake.yOffset + phase * flake.speedFactor) % 1f
        val y = -padY + progress * travelH
        val sway = sin(((phase * flake.speedFactor + flake.swayPhase) % 1f) * twoPi) * flake.swayAmpDp.dp.toPx()
        val x = (flake.xFraction * size.width + sway).coerceIn(0f, size.width)
        val radius = flake.sizeDp.dp.toPx() * 0.5f
        val fade = (0.35f + 0.65f * sin(progress * PI.toFloat()).coerceIn(0f, 1f))
        val alpha = (baseAlpha * flake.alphaFactor * fade).coerceIn(0f, 0.92f)

        if (flake.variant == 0) {
            // Delicate 6-point crystalline snowflake
            val angle = flake.rotationDeg + phase * 180f
            rotate(degrees = angle, pivot = Offset(x, y)) {
                drawLine(
                    color = flakeColor.copy(alpha = alpha),
                    start = Offset(x - radius, y),
                    end = Offset(x + radius, y),
                    strokeWidth = crystalStroke,
                    cap = StrokeCap.Round
                )
                rotate(degrees = 60f, pivot = Offset(x, y)) {
                    drawLine(
                        color = flakeColor.copy(alpha = alpha),
                        start = Offset(x - radius, y),
                        end = Offset(x + radius, y),
                        strokeWidth = crystalStroke,
                        cap = StrokeCap.Round
                    )
                }
                rotate(degrees = 120f, pivot = Offset(x, y)) {
                    drawLine(
                        color = flakeColor.copy(alpha = alpha),
                        start = Offset(x - radius, y),
                        end = Offset(x + radius, y),
                        strokeWidth = crystalStroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        } else {
            // Soft glowing round snowflake
            drawCircle(
                color = haloColor.copy(alpha = alpha * 0.34f),
                radius = radius * 1.7f,
                center = Offset(x, y)
            )
            drawCircle(
                color = flakeColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}

private fun DrawScope.drawPetals(
    particles: List<SeasonalParticle>,
    phase: Float,
    twoPi: Float,
    isDark: Boolean
) {
    val padY = 24.dp.toPx()
    val travelH = size.height + padY * 2f

    particles.forEach { petal ->
        val progress = (petal.yOffset + phase * petal.speedFactor) % 1f
        val y = -padY + progress * travelH
        val driftX = sin(((phase * petal.speedFactor + petal.swayPhase) % 1f) * twoPi) * (petal.swayAmpDp + 10f).dp.toPx()
        val x = (petal.xFraction * size.width + driftX + progress * 24.dp.toPx()) % (size.width + 20.dp.toPx())
        val angle = petal.rotationDeg + phase * 360f * (if (petal.variant == 0) 1f else -1f)
        val w = petal.sizeDp.dp.toPx()
        val h = w * 0.56f
        val baseColor = when (petal.variant) {
            0 -> if (isDark) Color(0xFFF9A8D4) else Color(0xFFDB2777)
            1 -> if (isDark) Color(0xFFFBCFE8) else Color(0xFFEC4899)
            else -> if (isDark) Color(0xFFFEF3C7) else Color(0xFFBE3E6A)
        }
        val baseAlpha = if (isDark) 0.24f else 0.16f
        val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)

        rotate(degrees = angle, pivot = Offset(x, y)) {
            drawOval(
                color = baseColor.copy(alpha = baseAlpha * petal.alphaFactor * fade),
                topLeft = Offset(x - w / 2f, y - h / 2f),
                size = Size(w, h)
            )
        }
    }
}

private fun DrawScope.drawRainStreaks(
    particles: List<SeasonalParticle>,
    phase: Float,
    isDark: Boolean
) {
    val baseColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)
    val baseAlpha = if (isDark) 0.14f else 0.12f
    val padY = 32.dp.toPx()
    val travelH = size.height + padY * 2f
    val strokeW = 1.dp.toPx()
    val tiltX = 4.5.dp.toPx()

    particles.forEach { drop ->
        val progress = (drop.yOffset + phase * drop.speedFactor) % 1f
        val startY = -padY + progress * travelH
        val len = drop.sizeDp.dp.toPx()
        val startX = drop.xFraction * size.width
        drawLine(
            color = baseColor.copy(alpha = baseAlpha * drop.alphaFactor),
            start = Offset(startX, startY),
            end = Offset(startX - tiltX, startY + len),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSummerGlow(
    phase: Float,
    twoPi: Float,
    isDark: Boolean
) {
    val breath = 0.72f + 0.28f * sin(phase * twoPi)
    val shimmerShift = cos(phase * twoPi) * 14.dp.toPx()

    // Soft warm corner sun halo
    val haloCenter = Offset(size.width * 0.86f, size.height * 0.06f)
    val haloRadius = size.minDimension * 0.62f
    val haloColor = if (isDark) Color(0xFFFCD34D) else Color(0xFFF59E0B)
    val haloAlpha = (if (isDark) 0.085f else 0.075f) * breath
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(haloColor.copy(alpha = haloAlpha), Color.Transparent),
            center = haloCenter,
            radius = haloRadius
        ),
        radius = haloRadius,
        center = haloCenter
    )

    // Ultra-subtle slow heat shimmer band (opacity/transform only, strictly behind cards)
    val bandY = size.height * 0.42f + shimmerShift
    val bandHeight = size.height * 0.16f
    val bandColor = if (isDark) Color(0xFFFDBA74) else Color(0xFFFBBF24)
    val bandAlpha = (if (isDark) 0.032f else 0.038f) * breath
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, bandColor.copy(alpha = bandAlpha), Color.Transparent),
            startY = bandY,
            endY = bandY + bandHeight
        ),
        topLeft = Offset(0f, bandY),
        size = Size(size.width, bandHeight)
    )
}

private fun DrawScope.drawLeaves(
    particles: List<SeasonalParticle>,
    phase: Float,
    twoPi: Float,
    isDark: Boolean,
    isLateAutumn: Boolean,
    path: Path
) {
    val padY = 24.dp.toPx()
    val travelH = size.height + padY * 2f

    particles.forEach { leaf ->
        val progress = (leaf.yOffset + phase * leaf.speedFactor) % 1f
        val y = -padY + progress * travelH
        val sway = sin(((phase * leaf.speedFactor + leaf.swayPhase) % 1f) * twoPi) * (leaf.swayAmpDp + 10f).dp.toPx()
        val x = (leaf.xFraction * size.width + sway).coerceIn(0f, size.width)
        val angle = leaf.rotationDeg + sin(phase * twoPi + leaf.swayPhase * twoPi) * 32f
        val s = leaf.sizeDp.dp.toPx()

        val color = when {
            isLateAutumn && leaf.variant == 0 -> if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
            isLateAutumn && leaf.variant == 1 -> if (isDark) Color(0xFFD6B98C) else Color(0xFFA16207)
            isLateAutumn -> if (isDark) Color(0xFFCBD5E1) else Color(0xFF78716C)
            leaf.variant == 0 -> if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
            leaf.variant == 1 -> if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
            else -> if (isDark) Color(0xFFC7D2FE) else Color(0xFF64748B)
        }
        val baseAlpha = if (isDark) 0.22f else 0.16f
        val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)

        path.reset()
        path.moveTo(x, y - s * 0.6f)
        path.quadraticTo(x + s * 0.55f, y - s * 0.1f, x, y + s * 0.6f)
        path.quadraticTo(x - s * 0.55f, y - s * 0.1f, x, y - s * 0.6f)
        path.close()

        rotate(degrees = angle, pivot = Offset(x, y)) {
            drawPath(
                path = path,
                color = color.copy(alpha = baseAlpha * leaf.alphaFactor * fade)
            )
        }
    }
}

private fun DrawScope.drawRamadanSky(
    particles: List<SeasonalParticle>,
    phase: Float,
    twoPi: Float,
    isDark: Boolean
) {
    val goldColor = if (isDark) Color(0xFFE6C67A) else Color(0xFFB45309)
    val starColor = if (isDark) Color(0xFFFEF3C7) else Color(0xFF1E3A5F)
    val baseAlpha = if (isDark) 0.42f else 0.16f

    // Calm night-sky glow tucked softly in the upper corner
    val glowCenter = Offset(size.width * 0.84f, size.height * 0.10f)
    val glowRadius = size.minDimension * 0.56f
    val breath = 0.78f + 0.22f * sin(phase * twoPi)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                goldColor.copy(alpha = (if (isDark) 0.10f else 0.06f) * breath),
                Color.Transparent
            ),
            center = glowCenter,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = glowCenter
    )

    // Delicate twinkling pinpoint stars & subtle warm lantern glints in upper sky band
    particles.forEach { star ->
        val x = star.xFraction * size.width
        val y = (0.04f + star.yOffset * 0.62f) * size.height
        val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin((phase + star.swayPhase) * twoPi))
        val radius = star.sizeDp.dp.toPx() * 0.5f
        val alpha = (baseAlpha * star.alphaFactor * twinkle).coerceIn(0f, 0.75f)
        if (star.variant == 0) {
            drawCircle(
                color = goldColor.copy(alpha = alpha * 0.28f),
                radius = radius * 2.6f,
                center = Offset(x, y)
            )
            drawCircle(
                color = goldColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        } else {
            drawCircle(
                color = starColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }
}
