package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.theme.AppSeason
import com.example.ui.theme.LocalAccentGradient
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val CARD_CREEP_DURATION_MS = 3_600f
private const val CARD_MAX_CREEP = 0.78f
private const val CARD_BURST_DURATION_MS = 640f
private const val CARD_RESTART_DELAY_MS = 12_000L

private enum class CardEffectPhase {
    CREEPING,
    SETTLED,
    BURSTING,
    COOLDOWN
}

@Immutable
private data class CardBurstParticle(
    val angleRad: Float,
    val speedPxPerSec: Float,
    val sizeDp: Float,
    val spinDegPerSec: Float,
    val initialRotation: Float,
    val gravityFactor: Float,
    val alphaFactor: Float,
    val originOffsetX: Float,
    val originOffsetY: Float
)

@Immutable
private data class CardCrackRay(
    val angleRad: Float,
    val lengthFraction: Float,
    val jagA: Float,
    val jagB: Float,
    val branchAngleDelta: Float,
    val branchLenFraction: Float
)

@Immutable
private data class CardEdgeMote(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val alphaFactor: Float
)

@Immutable
private data class CardFernSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val depth: Int
)

/**
 * Card-scoped interactive seasonal rim & tap-to-burst container used ONLY on finished-class cards:
 * - Winter: jagged icy frost rim + dendritic corner ferns -> cracks & flying ice shards on tap.
 * - Summer: calm sunlit amber-cream corner halo + warm glints -> warm ripple & shimmer motes on tap.
 * - Monsoon: misty aqua water border + corner droplets/sheen -> expanding ripple & splash drops on tap.
 * - Spring: blush blossom edge + delicate corner petals -> fluttering petals burst outward on tap.
 * - Autumn: airy sky-blue & wispy silver-white breeze -> feathery wisps swirl outward on tap.
 * - Late Autumn: golden harvest mist + corner leaf accents -> tumbling golden leaves on tap.
 * - Ramadan: serene twilight-indigo/gold edge + crescent & pinpoint stars -> gentle golden star ripple on tap.
 *
 * Pointer observation runs on the card's container in [PointerEventPass.Initial] without consuming
 * events, so clicks/scrolls always work on the very first touch. The visual [Canvas] carries zero
 * pointer modifiers and uses [Modifier.matchParentSize] so it never inflates card height.
 */
@Composable
fun SeasonalFinishedCardHost(
    season: AppSeason,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val active = enabled && season != AppSeason.NONE
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ambientState = LocalAmbientMotionState.current

    var phase by remember { mutableStateOf(CardEffectPhase.CREEPING) }
    val currentPhase by rememberUpdatedState(phase)
    var cycleSeed by remember { mutableIntStateOf(1) }
    var burstOrigin by remember { mutableStateOf(Offset.Unspecified) }

    val creepProgress = remember { mutableFloatStateOf(0f) }
    val burstProgress = remember { mutableFloatStateOf(0f) }
    val animTime = remember { mutableFloatStateOf(0f) }

    val perimeterNoise = remember {
        val rng = Random(20261220)
        FloatArray(64) { i ->
            (sin(i * 0.85f) * 0.45f + cos(i * 2.05f) * 0.35f + (rng.nextFloat() - 0.5f) * 0.85f)
                .coerceIn(-1f, 1f)
        }
    }
    val cornerFern = remember { buildCardCornerFern(seed = 4471) }
    val edgeMotes = remember {
        val rng = Random(8812)
        List(14) {
            val edgeBias = rng.nextBoolean()
            val x = if (edgeBias) {
                if (rng.nextBoolean()) rng.nextFloat() * 0.22f else 0.78f + rng.nextFloat() * 0.22f
            } else rng.nextFloat()
            val y = if (!edgeBias) {
                if (rng.nextBoolean()) rng.nextFloat() * 0.28f else 0.72f + rng.nextFloat() * 0.28f
            } else rng.nextFloat()
            CardEdgeMote(
                xFrac = x,
                yFrac = y,
                radiusDp = 0.9f + rng.nextFloat() * 1.4f,
                phaseOffset = rng.nextFloat() * (PI.toFloat() * 2f),
                alphaFactor = 0.45f + rng.nextFloat() * 0.55f
            )
        }
    }
    val crackRays = remember(cycleSeed) {
        val rng = Random(cycleSeed * 1337 + 91)
        List(8) { i ->
            val baseAngle = (i / 8f) * (PI.toFloat() * 2f)
            CardCrackRay(
                angleRad = baseAngle + (rng.nextFloat() - 0.5f) * 0.34f,
                lengthFraction = 0.32f + rng.nextFloat() * 0.48f,
                jagA = (rng.nextFloat() - 0.5f) * 0.18f,
                jagB = (rng.nextFloat() - 0.5f) * 0.22f,
                branchAngleDelta = (if (rng.nextBoolean()) 1f else -1f) * (0.35f + rng.nextFloat() * 0.4f),
                branchLenFraction = 0.28f + rng.nextFloat() * 0.30f
            )
        }
    }
    val particles = remember(cycleSeed) {
        val rng = Random(cycleSeed * 2029 + 17)
        List(16) {
            CardBurstParticle(
                angleRad = rng.nextFloat() * (PI.toFloat() * 2f),
                speedPxPerSec = 170f + rng.nextFloat() * 320f,
                sizeDp = 3.5f + rng.nextFloat() * 6.0f,
                spinDegPerSec = (if (rng.nextBoolean()) 1f else -1f) * (150f + rng.nextFloat() * 300f),
                initialRotation = rng.nextFloat() * 360f,
                gravityFactor = 160f + rng.nextFloat() * 190f,
                alphaFactor = 0.65f + rng.nextFloat() * 0.35f,
                originOffsetX = (rng.nextFloat() - 0.5f) * 24f,
                originOffsetY = (rng.nextFloat() - 0.5f) * 24f
            )
        }
    }

    LaunchedEffect(active, season) {
        creepProgress.floatValue = 0f
        burstProgress.floatValue = 0f
        burstOrigin = Offset.Unspecified
        phase = CardEffectPhase.CREEPING
    }

    LaunchedEffect(active, season, lifecycleOwner, phase, cycleSeed) {
        if (!active) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            when (phase) {
                CardEffectPhase.CREEPING -> {
                    burstProgress.floatValue = 0f
                    var lastNs = 0L
                    while (isActive && creepProgress.floatValue < CARD_MAX_CREEP) {
                        androidx.compose.runtime.withFrameNanos { ns ->
                            if (lastNs != 0L) {
                                val dtMs = ((ns - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                creepProgress.floatValue = (creepProgress.floatValue +
                                    (dtMs / CARD_CREEP_DURATION_MS) * CARD_MAX_CREEP).coerceAtMost(CARD_MAX_CREEP)
                                animTime.floatValue = (animTime.floatValue + dtMs / 1000f) % 100f
                            }
                            lastNs = ns
                        }
                    }
                    if (isActive && phase == CardEffectPhase.CREEPING) phase = CardEffectPhase.SETTLED
                }

                CardEffectPhase.SETTLED -> {
                    var lastNs = 0L
                    var lastEmitNs = 0L
                    val minEmitIntervalNs = 50_000_000L // ~20fps gentle edge shimmer (6x lighter than 120Hz)
                    while (isActive && phase == CardEffectPhase.SETTLED) {
                        androidx.compose.runtime.withFrameNanos { ns ->
                            if (!ambientState.isScrolling && !ambientState.isThrottledForJank) {
                                if (lastNs != 0L && (lastEmitNs == 0L || (ns - lastEmitNs) >= minEmitIntervalNs)) {
                                    val dtSec = ((ns - (if (lastEmitNs == 0L) lastNs else lastEmitNs)) / 1_000_000_000f)
                                        .coerceIn(0f, 0.08f)
                                    animTime.floatValue = (animTime.floatValue + dtSec) % 100f
                                    lastEmitNs = ns
                                }
                            } else {
                                lastEmitNs = ns
                            }
                            lastNs = ns
                        }
                    }
                }

                CardEffectPhase.BURSTING -> {
                    burstProgress.floatValue = 0f
                    var lastNs = 0L
                    while (isActive && burstProgress.floatValue < 1f) {
                        androidx.compose.runtime.withFrameNanos { ns ->
                            if (lastNs != 0L) {
                                val dtMs = ((ns - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                burstProgress.floatValue =
                                    (burstProgress.floatValue + dtMs / CARD_BURST_DURATION_MS).coerceAtMost(1f)
                            }
                            lastNs = ns
                        }
                    }
                    creepProgress.floatValue = 0f
                    if (isActive && phase == CardEffectPhase.BURSTING) phase = CardEffectPhase.COOLDOWN
                }

                CardEffectPhase.COOLDOWN -> {
                    delay(CARD_RESTART_DELAY_MS)
                    if (isActive && phase == CardEffectPhase.COOLDOWN) {
                        creepProgress.floatValue = 0f
                        burstProgress.floatValue = 0f
                        cycleSeed += 1
                        phase = CardEffectPhase.CREEPING
                    }
                }
            }
        }
    }

    val rimPath = remember { Path() }
    val innerBorderPath = remember { Path() }
    val shapePath = remember { Path() }

    val observerModifier = if (active) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val p = currentPhase
                    if ((p == CardEffectPhase.CREEPING || p == CardEffectPhase.SETTLED) &&
                        creepProgress.floatValue > 0.08f
                    ) {
                        val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                        if (down != null) {
                            burstOrigin = down.position
                            val performed = runCatching {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }.getOrDefault(false)
                            if (!performed) {
                                runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            }
                            phase = CardEffectPhase.BURSTING
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxWidth().then(observerModifier)) {
        content()
        if (active && phase != CardEffectPhase.COOLDOWN) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val rawCreep = creepProgress.floatValue
                val s = burstProgress.floatValue
                val norm = (rawCreep / CARD_MAX_CREEP).coerceIn(0f, 1f)
                val easedCreep = (1f - (1f - norm) * (1f - norm)) * CARD_MAX_CREEP
                val veilFade = if (phase == CardEffectPhase.BURSTING) (1f - s * 1.4f).coerceIn(0f, 1f) else 1f
                val t = animTime.floatValue

                if (easedCreep > 0.01f && veilFade > 0.01f) {
                    drawSeasonalCardRim(
                        season = season,
                        isDark = isDark,
                        creep = easedCreep,
                        veilFade = veilFade,
                        time = t,
                        perimeterNoise = perimeterNoise,
                        cornerFern = cornerFern,
                        motes = edgeMotes,
                        rimPath = rimPath,
                        innerBorderPath = innerBorderPath,
                        shapePath = shapePath
                    )
                }

                if (phase == CardEffectPhase.BURSTING) {
                    val origin = if (burstOrigin != Offset.Unspecified) burstOrigin else Offset(w / 2f, h / 2f)
                    drawSeasonalCardBurst(
                        season = season,
                        isDark = isDark,
                        origin = origin,
                        progress = s,
                        crackRays = crackRays,
                        particles = particles,
                        shapePath = shapePath
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSeasonalCardRim(
    season: AppSeason,
    isDark: Boolean,
    creep: Float,
    veilFade: Float,
    time: Float,
    perimeterNoise: FloatArray,
    cornerFern: List<CardFernSegment>,
    motes: List<CardEdgeMote>,
    rimPath: Path,
    innerBorderPath: Path,
    shapePath: Path
) {
    val w = size.width
    val h = size.height
    val ratio = (creep / CARD_MAX_CREEP).coerceIn(0f, 1f)

    // Restrained organic perimeter rim keeping the card center clean & text crisp
    val insetX = w * (0.14f * creep)
    val insetY = h * (0.28f * creep)
    val jagAmp = when (season) {
        AppSeason.WINTER -> 5.dp.toPx() + 8.dp.toPx() * creep
        AppSeason.MONSOON, AppSeason.AUTUMN -> 4.dp.toPx() + 5.dp.toPx() * creep
        else -> 3.dp.toPx() + 4.dp.toPx() * creep
    }

    rimPath.reset()
    rimPath.fillType = PathFillType.EvenOdd
    rimPath.moveTo(0f, 0f); rimPath.lineTo(w, 0f); rimPath.lineTo(w, h); rimPath.lineTo(0f, h); rimPath.close()

    innerBorderPath.reset()
    val count = perimeterNoise.size
    val perEdge = count / 4
    for (idx in 0 until count) {
        val edge = idx / perEdge
        val localT = (idx % perEdge).toFloat() / perEdge.toFloat()
        val noise = perimeterNoise[idx] * jagAmp
        val pt = when (edge) {
            0 -> Offset(insetX + (w - insetX * 2f) * localT, (insetY + noise).coerceIn(1f, h * 0.42f))
            1 -> Offset((w - insetX + noise).coerceIn(w * 0.72f, w - 1f), insetY + (h - insetY * 2f) * localT)
            2 -> Offset((w - insetX) - (w - insetX * 2f) * localT, (h - insetY + noise).coerceIn(h * 0.58f, h - 1f))
            else -> Offset((insetX + noise).coerceIn(1f, w * 0.28f), (h - insetY) - (h - insetY * 2f) * localT)
        }
        if (idx == 0) innerBorderPath.moveTo(pt.x, pt.y) else innerBorderPath.lineTo(pt.x, pt.y)
    }
    innerBorderPath.close()
    rimPath.addPath(innerBorderPath)

    val (edgeColor, midColor, glowColor, crispColor) = seasonalRimPalette(season, isDark, veilFade)
    drawPath(
        path = rimPath,
        brush = Brush.radialGradient(
            colors = listOf(midColor, edgeColor),
            center = Offset(w / 2f, h / 2f),
            radius = maxOf(w, h) * 0.65f
        )
    )
    drawPath(
        path = innerBorderPath,
        color = glowColor,
        style = Stroke(width = (if (season == AppSeason.WINTER) 4.dp else 3.dp).toPx(), join = StrokeJoin.Round)
    )
    drawPath(
        path = innerBorderPath,
        color = crispColor,
        style = Stroke(width = 1.15.dp.toPx(), join = StrokeJoin.Round)
    )

    // Season-specific corner ornaments
    when (season) {
        AppSeason.WINTER -> {
            val fernScale = (minOf(w, h) * 0.42f) * (0.35f + 0.70f * ratio)
            val fernColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFFFFFFFF)
            val fernAlpha = (if (isDark) 0.50f else 0.62f) * veilFade
            drawCardCornerFern(cornerFern, Offset(0f, 0f), 1f, 1f, fernScale, fernColor, fernAlpha)
            drawCardCornerFern(cornerFern, Offset(w, 0f), -1f, 1f, fernScale, fernColor, fernAlpha)
            drawCardCornerFern(cornerFern, Offset(0f, h), 1f, -1f, fernScale, fernColor, fernAlpha)
            drawCardCornerFern(cornerFern, Offset(w, h), -1f, -1f, fernScale, fernColor, fernAlpha)
        }
        AppSeason.SUMMER -> {
            val r = minOf(w, h) * (0.58f + 0.10f * sin(time * 1.4f)) * ratio
            val sunTint = (if (isDark) Color(0xFFFDE68A) else Color(0xFFF59E0B)).copy(alpha = 0.18f * veilFade)
            drawCircle(Brush.radialGradient(listOf(sunTint, Color.Transparent), Offset(w, 0f), r), r, Offset(w, 0f))
            drawCircle(Brush.radialGradient(listOf(sunTint, Color.Transparent), Offset(0f, h), r * 0.8f), r * 0.8f, Offset(0f, h))
        }
        AppSeason.MONSOON -> {
            val dropColor = (if (isDark) Color(0xFFBAE6FD) else Color(0xFF0284C7)).copy(alpha = 0.36f * veilFade * ratio)
            val streakColor = (if (isDark) Color(0xFFE0F2FE) else Color(0xFF0EA5E9)).copy(alpha = 0.22f * veilFade * ratio)
            for (i in 0..3) {
                val shift = ((time * 18f + i * 27f) % 36f)
                val sx = w * (0.08f + i * 0.28f)
                drawLine(streakColor, Offset(sx, 2.dp.toPx() + shift * 0.3f), Offset(sx - 6.dp.toPx(), 16.dp.toPx() + shift * 0.3f), 1.dp.toPx(), StrokeCap.Round)
            }
            drawCircle(dropColor, 2.6.dp.toPx() * ratio, Offset(14.dp.toPx(), 12.dp.toPx()))
            drawCircle(dropColor, 2.0.dp.toPx() * ratio, Offset(w - 18.dp.toPx(), h - 12.dp.toPx()))
            drawCircle(dropColor, 1.8.dp.toPx() * ratio, Offset(w - 30.dp.toPx(), 11.dp.toPx()))
        }
        AppSeason.SPRING -> {
            val petalCol = (if (isDark) Color(0xFFFBCFE8) else Color(0xFFEC4899)).copy(alpha = 0.48f * veilFade * ratio)
            drawMiniPetal(shapePath, Offset(14.dp.toPx(), 14.dp.toPx()), 4.5.dp.toPx(), 25f + sin(time) * 8f, petalCol)
            drawMiniPetal(shapePath, Offset(w - 16.dp.toPx(), 14.dp.toPx()), 4.dp.toPx(), -30f - sin(time) * 8f, petalCol)
            drawMiniPetal(shapePath, Offset(w - 14.dp.toPx(), h - 14.dp.toPx()), 4.5.dp.toPx(), 140f + sin(time) * 8f, petalCol)
        }
        AppSeason.AUTUMN -> {
            val wispCol = (if (isDark) Color(0xFFE0F2FE) else Color(0xFFFFFFFF)).copy(alpha = 0.48f * veilFade * ratio)
            for (i in 0..2) {
                val y = 10.dp.toPx() + i * 7.dp.toPx()
                val drift = sin(time * 1.5f + i) * 3.dp.toPx()
                drawLine(wispCol, Offset(w - 34.dp.toPx() + drift, y), Offset(w - 10.dp.toPx() + drift, y - 3.dp.toPx()), 1.1.dp.toPx(), StrokeCap.Round)
            }
        }
        AppSeason.LATE_AUTUMN -> {
            val leafCol = (if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706)).copy(alpha = 0.46f * veilFade * ratio)
            drawMiniLeaf(shapePath, Offset(14.dp.toPx(), h - 14.dp.toPx()), 5.dp.toPx(), -22f + sin(time) * 6f, leafCol)
            drawMiniLeaf(shapePath, Offset(w - 16.dp.toPx(), 14.dp.toPx()), 4.8.dp.toPx(), 32f - sin(time) * 6f, leafCol)
        }
        AppSeason.RAMADAN -> {
            val gold = (if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)).copy(alpha = 0.56f * veilFade * ratio)
            val cutColor = if (isDark) Color(0xFF172033) else Color(0xFFF8FAFC)
            val cx = w - 20.dp.toPx(); val cy = 18.dp.toPx(); val r = 6.5.dp.toPx()
            drawCircle(gold, r, Offset(cx, cy))
            drawCircle(cutColor, r * 0.80f, Offset(cx + r * 0.34f, cy - r * 0.16f))
            drawCircle(gold, 1.3.dp.toPx(), Offset(cx - 12.dp.toPx(), cy - 3.dp.toPx()))
            drawCircle(gold, 1.0.dp.toPx(), Offset(14.dp.toPx(), 16.dp.toPx()))
        }
        AppSeason.NONE -> Unit
    }

    // Gentle rim sparkles/motes
    val moteColor = when (season) {
        AppSeason.SUMMER, AppSeason.LATE_AUTUMN, AppSeason.RAMADAN -> if (isDark) Color(0xFFFDE68A) else Color(0xFFF59E0B)
        AppSeason.SPRING -> if (isDark) Color(0xFFFBCFE8) else Color(0xFFF472B6)
        else -> Color.White
    }
    motes.forEach { m ->
        val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(time * 2.3f + m.phaseOffset))
        val alpha = (if (isDark) 0.58f else 0.74f) * m.alphaFactor * twinkle * veilFade * ratio
        drawCircle(moteColor.copy(alpha = alpha), m.radiusDp.dp.toPx(), Offset(m.xFrac * w, m.yFrac * h))
    }
}

private fun DrawScope.drawSeasonalCardBurst(
    season: AppSeason,
    isDark: Boolean,
    origin: Offset,
    progress: Float,
    crackRays: List<CardCrackRay>,
    particles: List<CardBurstParticle>,
    shapePath: Path
) {
    val w = size.width
    val h = size.height
    val elapsedSec = progress * (CARD_BURST_DURATION_MS / 1000f)
    val fade = (1f - progress * progress).coerceIn(0f, 1f)

    if (season == AppSeason.WINTER) {
        val maxRayLen = maxOf(w, h) * 0.75f
        val crackGrow = (progress / 0.24f).coerceIn(0f, 1f)
        val crackFade = (1f - ((progress - 0.16f) / 0.56f).coerceIn(0f, 1f))
        val crackColor = if (isDark) Color(0xFFF0F9FF) else Color(0xFFFFFFFF)
        val crackHalo = if (isDark) Color(0xFF7DD3FC) else Color(0xFF38BDF8)
        if (crackFade > 0.01f) {
            if (progress < 0.28f) {
                val fa = (1f - progress / 0.28f) * 0.34f
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = fa), Color.Transparent), origin, 52.dp.toPx()), 52.dp.toPx(), origin)
            }
            crackRays.forEach { ray ->
                val len = maxRayLen * ray.lengthFraction * crackGrow
                val mid1 = Offset(origin.x + cos(ray.angleRad + ray.jagA) * len * 0.45f, origin.y + sin(ray.angleRad + ray.jagA) * len * 0.45f)
                val end = Offset(origin.x + cos(ray.angleRad + ray.jagB) * len, origin.y + sin(ray.angleRad + ray.jagB) * len)
                drawLine(crackHalo.copy(alpha = 0.44f * crackFade), origin, mid1, 2.6.dp.toPx(), StrokeCap.Round)
                drawLine(crackColor.copy(alpha = 0.92f * crackFade), origin, mid1, 1.15.dp.toPx(), StrokeCap.Round)
                drawLine(crackColor.copy(alpha = 0.82f * crackFade), mid1, end, 0.85.dp.toPx(), StrokeCap.Round)
                val bLen = len * ray.branchLenFraction
                val bEnd = Offset(mid1.x + cos(ray.angleRad + ray.branchAngleDelta) * bLen, mid1.y + sin(ray.angleRad + ray.branchAngleDelta) * bLen)
                drawLine(crackColor.copy(alpha = 0.64f * crackFade), mid1, bEnd, 0.75.dp.toPx(), StrokeCap.Round)
            }
        }
    } else {
        // Soft expanding ripple ring for non-winter seasons
        val rippleColor = when (season) {
            AppSeason.SUMMER -> if (isDark) Color(0xFFFDE68A) else Color(0xFFF59E0B)
            AppSeason.MONSOON -> if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
            AppSeason.SPRING -> if (isDark) Color(0xFFFBCFE8) else Color(0xFFEC4899)
            AppSeason.AUTUMN -> if (isDark) Color(0xFFE0F2FE) else Color(0xFF38BDF8)
            AppSeason.LATE_AUTUMN -> if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706)
            AppSeason.RAMADAN -> if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
            else -> Color.White
        }
        val radius = 12.dp.toPx() + progress * (maxOf(w, h) * 0.46f)
        drawCircle(rippleColor.copy(alpha = 0.48f * fade), radius, origin, style = Stroke(width = 1.6.dp.toPx()))
        if (season == AppSeason.MONSOON) {
            drawCircle(rippleColor.copy(alpha = 0.28f * fade), radius * 0.68f, origin, style = Stroke(width = 1.0.dp.toPx()))
        }
    }

    particles.forEach { p ->
        val px = origin.x + p.originOffsetX + cos(p.angleRad) * p.speedPxPerSec * elapsedSec
        val grav = if (season == AppSeason.AUTUMN || season == AppSeason.SPRING) p.gravityFactor * 0.45f else p.gravityFactor
        val py = origin.y + p.originOffsetY + sin(p.angleRad) * p.speedPxPerSec * elapsedSec + 0.5f * grav * elapsedSec * elapsedSec
        val r = p.sizeDp.dp.toPx()
        val alpha = (if (isDark) 0.84f else 0.90f) * p.alphaFactor * fade
        if (alpha <= 0.02f) return@forEach
        val rot = p.initialRotation + p.spinDegPerSec * elapsedSec

        when (season) {
            AppSeason.WINTER -> {
                shapePath.reset()
                shapePath.moveTo(px, py - r); shapePath.lineTo(px + r * 0.65f, py + r * 0.25f); shapePath.lineTo(px - r * 0.3f, py + r * 0.85f); shapePath.close()
                rotate(rot, Offset(px, py)) {
                    drawPath(shapePath, (if (isDark) Color(0xFFBAE6FD) else Color(0xFFFFFFFF)).copy(alpha = alpha * 0.76f))
                    drawPath(shapePath, (if (isDark) Color(0xFFE0F2FE) else Color(0xFF38BDF8)).copy(alpha = alpha * 0.88f), style = Stroke(0.8.dp.toPx()))
                }
            }
            AppSeason.MONSOON -> drawCircle((if (isDark) Color(0xFFBAE6FD) else Color(0xFF0EA5E9)).copy(alpha = alpha * 0.75f), r * 0.46f, Offset(px, py))
            AppSeason.SPRING -> drawMiniPetal(shapePath, Offset(px, py), r * 0.85f, rot, (if (isDark) Color(0xFFFBCFE8) else Color(0xFFEC4899)).copy(alpha = alpha * 0.82f))
            AppSeason.LATE_AUTUMN -> drawMiniLeaf(shapePath, Offset(px, py), r * 0.95f, rot, (if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706)).copy(alpha = alpha * 0.82f))
            AppSeason.SUMMER, AppSeason.RAMADAN -> drawCircle((if (isDark) Color(0xFFFDE68A) else Color(0xFFF59E0B)).copy(alpha = alpha * 0.82f), r * 0.38f, Offset(px, py))
            AppSeason.AUTUMN -> rotate(rot, Offset(px, py)) {
                drawLine((if (isDark) Color(0xFFE0F2FE) else Color(0xFF38BDF8)).copy(alpha = alpha * 0.72f), Offset(px - r, py), Offset(px + r, py), 1.3.dp.toPx(), StrokeCap.Round)
            }
            AppSeason.NONE -> Unit
        }
    }
}

private data class RimPalette(val edge: Color, val mid: Color, val glow: Color, val crisp: Color)

private fun seasonalRimPalette(season: AppSeason, isDark: Boolean, fade: Float): RimPalette = when (season) {
    AppSeason.WINTER -> if (isDark) {
        RimPalette(Color(0xFF38BDF8).copy(0.34f * fade), Color(0xFFBAE6FD).copy(0.14f * fade), Color(0xFF7DD3FC).copy(0.36f * fade), Color(0xFFE0F2FE).copy(0.72f * fade))
    } else {
        RimPalette(Color(0xFF7DD3FC).copy(0.38f * fade), Color(0xFFE0F2FE).copy(0.48f * fade), Color(0xFF38BDF8).copy(0.32f * fade), Color(0xFFFFFFFF).copy(0.88f * fade))
    }
    AppSeason.SUMMER -> if (isDark) {
        RimPalette(Color(0xFFF59E0B).copy(0.24f * fade), Color(0xFFFDE68A).copy(0.10f * fade), Color(0xFFFCD34D).copy(0.26f * fade), Color(0xFFFEF3C7).copy(0.60f * fade))
    } else {
        RimPalette(Color(0xFFFCD34D).copy(0.26f * fade), Color(0xFFFFFBEB).copy(0.36f * fade), Color(0xFFF59E0B).copy(0.22f * fade), Color(0xFFFFFFFF).copy(0.78f * fade))
    }
    AppSeason.MONSOON -> if (isDark) {
        RimPalette(Color(0xFF0284C7).copy(0.30f * fade), Color(0xFF7DD3FC).copy(0.12f * fade), Color(0xFF38BDF8).copy(0.30f * fade), Color(0xFFE0F2FE).copy(0.64f * fade))
    } else {
        RimPalette(Color(0xFF38BDF8).copy(0.28f * fade), Color(0xFFE0F2FE).copy(0.38f * fade), Color(0xFF0284C7).copy(0.24f * fade), Color(0xFFFFFFFF).copy(0.80f * fade))
    }
    AppSeason.SPRING -> if (isDark) {
        RimPalette(Color(0xFFEC4899).copy(0.24f * fade), Color(0xFFFBCFE8).copy(0.10f * fade), Color(0xFFF472B6).copy(0.26f * fade), Color(0xFFFCE7F3).copy(0.62f * fade))
    } else {
        RimPalette(Color(0xFFF9A8D4).copy(0.28f * fade), Color(0xFFFDF2F8).copy(0.40f * fade), Color(0xFFEC4899).copy(0.22f * fade), Color(0xFFFFFFFF).copy(0.82f * fade))
    }
    AppSeason.AUTUMN -> if (isDark) {
        RimPalette(Color(0xFF60A5FA).copy(0.24f * fade), Color(0xFFE0F2FE).copy(0.10f * fade), Color(0xFF93C5FD).copy(0.28f * fade), Color(0xFFF0F9FF).copy(0.66f * fade))
    } else {
        RimPalette(Color(0xFF93C5FD).copy(0.26f * fade), Color(0xFFF0F9FF).copy(0.40f * fade), Color(0xFF38BDF8).copy(0.22f * fade), Color(0xFFFFFFFF).copy(0.84f * fade))
    }
    AppSeason.LATE_AUTUMN -> if (isDark) {
        RimPalette(Color(0xFFD97706).copy(0.24f * fade), Color(0xFFFDE68A).copy(0.10f * fade), Color(0xFFFBBF24).copy(0.26f * fade), Color(0xFFFEF3C7).copy(0.60f * fade))
    } else {
        RimPalette(Color(0xFFFBBF24).copy(0.26f * fade), Color(0xFFFFFBEB).copy(0.36f * fade), Color(0xFFD97706).copy(0.22f * fade), Color(0xFFFFFFFF).copy(0.78f * fade))
    }
    AppSeason.RAMADAN -> if (isDark) {
        RimPalette(Color(0xFF1E3A5F).copy(0.38f * fade), Color(0xFFE6C67A).copy(0.12f * fade), Color(0xFFE6C67A).copy(0.30f * fade), Color(0xFFFEF3C7).copy(0.66f * fade))
    } else {
        RimPalette(Color(0xFF334155).copy(0.20f * fade), Color(0xFFFEF3C7).copy(0.32f * fade), Color(0xFFB45309).copy(0.22f * fade), Color(0xFFFEF3C7).copy(0.80f * fade))
    }
    AppSeason.NONE -> RimPalette(Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent)
}

private fun DrawScope.drawMiniPetal(path: Path, center: Offset, r: Float, rotationDeg: Float, color: Color) {
    path.reset()
    path.moveTo(center.x, center.y - r)
    path.quadraticTo(center.x + r * 0.9f, center.y - r * 0.1f, center.x, center.y + r * 0.7f)
    path.quadraticTo(center.x - r * 0.9f, center.y - r * 0.1f, center.x, center.y - r)
    path.close()
    rotate(rotationDeg, center) { drawPath(path, color) }
}

private fun DrawScope.drawMiniLeaf(path: Path, center: Offset, r: Float, rotationDeg: Float, color: Color) {
    path.reset()
    path.moveTo(center.x, center.y - r)
    path.quadraticTo(center.x + r * 0.95f, center.y, center.x, center.y + r)
    path.quadraticTo(center.x - r * 0.95f, center.y, center.x, center.y - r)
    path.close()
    rotate(rotationDeg, center) { drawPath(path, color) }
}

private fun buildCardCornerFern(seed: Int): List<CardFernSegment> {
    val rng = Random(seed)
    val segments = mutableListOf<CardFernSegment>()
    fun branch(x: Float, y: Float, angleRad: Float, len: Float, depth: Int) {
        if (depth <= 0 || len < 0.10f) return
        val nx = x + cos(angleRad) * len
        val ny = y + sin(angleRad) * len
        segments.add(CardFernSegment(x, y, nx, ny, depth))
        val spread = 0.42f + rng.nextFloat() * 0.22f
        branch(nx, ny, angleRad - spread, len * 0.62f, depth - 1)
        branch(nx, ny, angleRad + spread, len * 0.60f, depth - 1)
    }
    branch(0f, 0f, 0.72f, 0.42f, 3)
    branch(0f, 0f, 0.28f, 0.32f, 2)
    branch(0f, 0f, 1.22f, 0.30f, 2)
    return segments
}

private fun DrawScope.drawCardCornerFern(
    segments: List<CardFernSegment>,
    corner: Offset,
    dirX: Float,
    dirY: Float,
    scale: Float,
    color: Color,
    baseAlpha: Float
) {
    segments.forEach { seg ->
        drawLine(
            color = color.copy(alpha = (baseAlpha * (0.45f + seg.depth * 0.18f)).coerceIn(0f, 1f)),
            start = Offset(corner.x + seg.x1 * scale * dirX, corner.y + seg.y1 * scale * dirY),
            end = Offset(corner.x + seg.x2 * scale * dirX, corner.y + seg.y2 * scale * dirY),
            strokeWidth = (0.55f + seg.depth * 0.25f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
