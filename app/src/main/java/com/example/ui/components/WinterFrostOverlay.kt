package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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

private const val FROST_CREEP_DURATION_MS = 4_200f
private const val FROST_MAX_CREEP = 0.80f
private const val FROST_SHATTER_DURATION_MS = 720f
private const val FROST_RESTART_DELAY_MS = 12_000L

private enum class FrostPhase {
    CREEPING,
    FROSTED,
    SHATTERING,
    COOLDOWN
}

@Immutable
private data class FrostShard(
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
private data class FrostCrackRay(
    val angleRad: Float,
    val lengthFraction: Float,
    val jagA: Float,
    val jagB: Float,
    val branchAngleDelta: Float,
    val branchLenFraction: Float
)

@Immutable
private data class FrostSparkle(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val twinklePhase: Float,
    val alphaFactor: Float
)

@Immutable
private data class FrostFernSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val depth: Int
)

/**
 * Full-screen interactive Winter Frost creep & tap-to-shatter container:
 * - On app entry (and after a short cooldown), jagged translucent frost creeps inward from all
 *   4 edges with branching corner frost ferns and a glowing icy-white frontier.
 * - Because pointer observation runs on the **ancestor** Box in [PointerEventPass.Initial] without
 *   consuming events, 100% of taps, clicks, selections, and scrolls pass straight through to
 *   [content] on the very first touch — while simultaneously cracking & shattering the frost right
 *   from the user's finger coordinates.
 * - The frost [Canvas] itself carries zero pointer modifiers, so it can never block hit-testing.
 * - After a quiet pause (~12s), frost gently begins creeping back in.
 * - Automatically disabled outside [AppSeason.WINTER], in Lite mode, or when reduced motion is active.
 */
@Composable
fun WinterFrostCreepHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val accent = LocalAccentGradient.current
    val enabled = accent.activeSeason == AppSeason.WINTER && !accent.isLiteMode && !accent.reduceMotion

    val isDark = accent.isDark
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var phase by remember { mutableStateOf(FrostPhase.CREEPING) }
    val currentPhase by rememberUpdatedState(phase)
    var cycleSeed by remember { mutableIntStateOf(1) }
    var crackOrigin by remember { mutableStateOf(Offset.Unspecified) }

    val frostProgress = remember { mutableFloatStateOf(0f) }
    val shatterProgress = remember { mutableFloatStateOf(0f) }
    val sparkleTime = remember { mutableFloatStateOf(0f) }

    // Precomputed deterministic geometry (zero allocations inside draw pass)
    val perimeterNoise = remember {
        val rng = Random(20261220)
        FloatArray(96) { i ->
            val h1 = sin(i * 0.72f) * 0.45f
            val h2 = cos(i * 1.95f) * 0.35f
            val n = (rng.nextFloat() - 0.5f) * 0.90f
            (h1 + h2 + n).coerceIn(-1f, 1f)
        }
    }
    val cornerFern = remember { buildCornerFrostFern(seed = 4471) }
    val sparkles = remember {
        val rng = Random(8812)
        List(30) {
            val edgeBias = rng.nextBoolean()
            val x = if (edgeBias) {
                if (rng.nextBoolean()) rng.nextFloat() * 0.24f else 0.76f + rng.nextFloat() * 0.24f
            } else {
                rng.nextFloat()
            }
            val y = if (!edgeBias) {
                if (rng.nextBoolean()) rng.nextFloat() * 0.22f else 0.78f + rng.nextFloat() * 0.22f
            } else {
                rng.nextFloat()
            }
            FrostSparkle(
                xFrac = x,
                yFrac = y,
                radiusDp = 1.0f + rng.nextFloat() * 1.8f,
                twinklePhase = rng.nextFloat() * (PI.toFloat() * 2f),
                alphaFactor = 0.45f + rng.nextFloat() * 0.55f
            )
        }
    }
    val crackRays = remember(cycleSeed) {
        val rng = Random(cycleSeed * 1337 + 91)
        List(10) { i ->
            val baseAngle = (i / 10f) * (PI.toFloat() * 2f)
            FrostCrackRay(
                angleRad = baseAngle + (rng.nextFloat() - 0.5f) * 0.32f,
                lengthFraction = 0.28f + rng.nextFloat() * 0.48f,
                jagA = (rng.nextFloat() - 0.5f) * 0.18f,
                jagB = (rng.nextFloat() - 0.5f) * 0.22f,
                branchAngleDelta = (if (rng.nextBoolean()) 1f else -1f) * (0.35f + rng.nextFloat() * 0.4f),
                branchLenFraction = 0.28f + rng.nextFloat() * 0.30f
            )
        }
    }
    val shards = remember(cycleSeed) {
        val rng = Random(cycleSeed * 2029 + 17)
        List(26) {
            FrostShard(
                angleRad = rng.nextFloat() * (PI.toFloat() * 2f),
                speedPxPerSec = 260f + rng.nextFloat() * 520f,
                sizeDp = 5f + rng.nextFloat() * 10f,
                spinDegPerSec = (if (rng.nextBoolean()) 1f else -1f) * (180f + rng.nextFloat() * 340f),
                initialRotation = rng.nextFloat() * 360f,
                gravityFactor = 240f + rng.nextFloat() * 260f,
                alphaFactor = 0.65f + rng.nextFloat() * 0.35f,
                originOffsetX = (rng.nextFloat() - 0.5f) * 44f,
                originOffsetY = (rng.nextFloat() - 0.5f) * 44f
            )
        }
    }

    // Reset cleanly if seasonal frost is turned off
    LaunchedEffect(enabled) {
        if (!enabled) {
            frostProgress.floatValue = 0f
            shatterProgress.floatValue = 0f
            crackOrigin = Offset.Unspecified
            phase = FrostPhase.CREEPING
        }
    }

    // Main lifecycle-aware animation clock for creep, gentle twinkle, shatter, and restart cooldown
    LaunchedEffect(enabled, lifecycleOwner, phase, cycleSeed) {
        if (!enabled) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            when (phase) {
                FrostPhase.CREEPING -> {
                    shatterProgress.floatValue = 0f
                    var lastNs = 0L
                    while (isActive && frostProgress.floatValue < FROST_MAX_CREEP) {
                        androidx.compose.runtime.withFrameNanos { ns ->
                            if (lastNs != 0L) {
                                val dtMs = ((ns - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                val next = (frostProgress.floatValue + (dtMs / FROST_CREEP_DURATION_MS) * FROST_MAX_CREEP)
                                    .coerceAtMost(FROST_MAX_CREEP)
                                frostProgress.floatValue = next
                                sparkleTime.floatValue = (sparkleTime.floatValue + dtMs / 1000f) % 100f
                            }
                            lastNs = ns
                        }
                    }
                    if (isActive && phase == FrostPhase.CREEPING) {
                        phase = FrostPhase.FROSTED
                    }
                }

                FrostPhase.FROSTED -> {
                    var lastNs = 0L
                    while (isActive && phase == FrostPhase.FROSTED) {
                        androidx.compose.runtime.withFrameNanos { ns ->
                            if (lastNs != 0L) {
                                val dtSec = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                sparkleTime.floatValue = (sparkleTime.floatValue + dtSec) % 100f
                            }
                            lastNs = ns
                        }
                    }
                }

                FrostPhase.SHATTERING -> {
                    shatterProgress.floatValue = 0f
                    var lastNs = 0L
                    while (isActive && shatterProgress.floatValue < 1f) {
                        androidx.compose.runtime.withFrameNanos { ns ->
                            if (lastNs != 0L) {
                                val dtMs = ((ns - lastNs) / 1_000_000f).coerceIn(0f, 50f)
                                shatterProgress.floatValue =
                                    (shatterProgress.floatValue + dtMs / FROST_SHATTER_DURATION_MS)
                                        .coerceAtMost(1f)
                            }
                            lastNs = ns
                        }
                    }
                    frostProgress.floatValue = 0f
                    if (isActive && phase == FrostPhase.SHATTERING) {
                        phase = FrostPhase.COOLDOWN
                    }
                }

                FrostPhase.COOLDOWN -> {
                    delay(FROST_RESTART_DELAY_MS)
                    if (isActive && phase == FrostPhase.COOLDOWN) {
                        frostProgress.floatValue = 0f
                        shatterProgress.floatValue = 0f
                        cycleSeed += 1
                        phase = FrostPhase.CREEPING
                    }
                }
            }
        }
    }

    val frostPath = remember { Path() }
    val innerBorderPath = remember { Path() }
    val shardPath = remember { Path() }

    // Observe touches ONLY on the ancestor Box in Initial pass (top-down before children) and
    // NEVER consume events, so every tap/scroll/selection inside content() works immediately.
    val observerModifier = if (enabled) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val p = currentPhase
                    if ((p == FrostPhase.CREEPING || p == FrostPhase.FROSTED) &&
                        frostProgress.floatValue > 0.06f
                    ) {
                        val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                        if (down != null) {
                            crackOrigin = down.position
                            val performed = runCatching {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }.getOrDefault(false)
                            if (!performed) {
                                runCatching {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            phase = FrostPhase.SHATTERING
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(observerModifier)
    ) {
        content()
        // Purely visual Canvas overlay — zero pointerInput modifiers, never intercepts hit-testing.
        if (enabled && phase != FrostPhase.COOLDOWN) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val rawFrost = frostProgress.floatValue
                val s = shatterProgress.floatValue
                // Smooth ease-out curve so frost creeps decisively from the edges then eases gracefully
                val easedFrost = 1f - (1f - (rawFrost / FROST_MAX_CREEP).coerceIn(0f, 1f)).let { it * it }
                val creep = easedFrost * FROST_MAX_CREEP
                val veilFade = if (phase == FrostPhase.SHATTERING) (1f - s * 1.35f).coerceIn(0f, 1f) else 1f

                if (creep > 0.01f && veilFade > 0.01f) {
                    // Build jagged organic ice perimeter using EvenOdd hole cutout (zero saveLayer!)
                    val insetX = w * (0.28f * creep)
                    val insetY = h * (0.22f * creep)
                    val jagAmp = (18.dp.toPx() + 26.dp.toPx() * creep)

                    frostPath.reset()
                    frostPath.fillType = PathFillType.EvenOdd
                    frostPath.moveTo(0f, 0f)
                    frostPath.lineTo(w, 0f)
                    frostPath.lineTo(w, h)
                    frostPath.lineTo(0f, h)
                    frostPath.close()

                    innerBorderPath.reset()
                    val count = perimeterNoise.size
                    val perEdge = count / 4
                    for (idx in 0 until count) {
                        val edge = idx / perEdge
                        val localT = (idx % perEdge).toFloat() / perEdge.toFloat()
                        val noise = perimeterNoise[idx] * jagAmp
                        val pt = when (edge) {
                            0 -> Offset(
                                x = insetX + (w - insetX * 2f) * localT,
                                y = (insetY + noise).coerceIn(2f, h * 0.44f)
                            )
                            1 -> Offset(
                                x = (w - insetX + noise).coerceIn(w * 0.56f, w - 2f),
                                y = insetY + (h - insetY * 2f) * localT
                            )
                            2 -> Offset(
                                x = (w - insetX) - (w - insetX * 2f) * localT,
                                y = (h - insetY + noise).coerceIn(h * 0.56f, h - 2f)
                            )
                            else -> Offset(
                                x = (insetX + noise).coerceIn(2f, w * 0.44f),
                                y = (h - insetY) - (h - insetY * 2f) * localT
                            )
                        }
                        if (idx == 0) {
                            innerBorderPath.moveTo(pt.x, pt.y)
                        } else {
                            innerBorderPath.lineTo(pt.x, pt.y)
                        }
                    }
                    innerBorderPath.close()
                    frostPath.addPath(innerBorderPath)

                    // 1. Soft translucent crystalline frost wash creeping inward from the viewport edges
                    val edgeIceColor = if (isDark) {
                        Color(0xFF152E47).copy(alpha = 0.54f * veilFade)
                    } else {
                        Color(0xFF8CD3F8).copy(alpha = 0.44f * veilFade)
                    }
                    val midIceColor = if (isDark) {
                        Color(0xFF7DD3FC).copy(alpha = 0.18f * veilFade)
                    } else {
                        Color(0xFFE0F2FE).copy(alpha = 0.56f * veilFade)
                    }
                    drawPath(
                        path = frostPath,
                        brush = Brush.radialGradient(
                            colors = listOf(midIceColor, edgeIceColor),
                            center = Offset(w / 2f, h / 2f),
                            radius = maxOf(w, h) * 0.72f
                        )
                    )

                    // 2. Glowing jagged icy-white frontier (signature look from the reference video!)
                    drawPath(
                        path = innerBorderPath,
                        color = (if (isDark) Color(0xFF7DD3FC) else Color(0xFF38BDF8))
                            .copy(alpha = (if (isDark) 0.42f else 0.36f) * veilFade),
                        style = Stroke(width = 7.dp.toPx(), join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = innerBorderPath,
                        color = Color(if (isDark) 0xFFE0F2FE else 0xFFFFFFFF)
                            .copy(alpha = (if (isDark) 0.78f else 0.90f) * veilFade),
                        style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
                    )

                    // 3. Delicate branching dendritic frost ferns growing inward from all 4 corners
                    val fernScale = (minOf(w, h) * 0.30f) * (0.35f + 0.75f * (creep / FROST_MAX_CREEP))
                    val fernAlpha = (if (isDark) 0.56f else 0.68f) * veilFade
                    val fernColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFFFFFFFF)
                    drawCornerFern(cornerFern, Offset(0f, 0f), 1f, 1f, fernScale, fernColor, fernAlpha)
                    drawCornerFern(cornerFern, Offset(w, 0f), -1f, 1f, fernScale, fernColor, fernAlpha)
                    drawCornerFern(cornerFern, Offset(0f, h), 1f, -1f, fernScale, fernColor, fernAlpha)
                    drawCornerFern(cornerFern, Offset(w, h), -1f, -1f, fernScale, fernColor, fernAlpha)

                    // 4. Tiny shimmering frost motes along the icy rim
                    val t = sparkleTime.floatValue
                    sparkles.forEach { sp ->
                        val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(t * 2.4f + sp.twinklePhase))
                        val alpha = (if (isDark) 0.72f else 0.85f) * sp.alphaFactor * twinkle * veilFade *
                            (creep / FROST_MAX_CREEP).coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = sp.radiusDp.dp.toPx(),
                            center = Offset(sp.xFrac * w, sp.yFrac * h)
                        )
                    }
                }

                // 5. Tap-to-shatter radial fracture cracks + flying crystalline ice shards
                if (phase == FrostPhase.SHATTERING) {
                    val origin = if (crackOrigin != Offset.Unspecified) crackOrigin else Offset(w / 2f, h / 2f)
                    val maxRayLen = maxOf(w, h) * 0.65f
                    val crackGrow = (s / 0.22f).coerceIn(0f, 1f)
                    val crackFade = (1f - ((s - 0.16f) / 0.56f).coerceIn(0f, 1f))
                    val crackColor = if (isDark) Color(0xFFF0F9FF) else Color(0xFFFFFFFF)
                    val crackHalo = if (isDark) Color(0xFF7DD3FC) else Color(0xFF38BDF8)

                    if (crackFade > 0.01f) {
                        // Subtle flash right around the impact point
                        if (s < 0.28f) {
                            val flashAlpha = (1f - s / 0.28f) * 0.34f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White.copy(alpha = flashAlpha), Color.Transparent),
                                    center = origin,
                                    radius = 96.dp.toPx()
                                ),
                                radius = 96.dp.toPx(),
                                center = origin
                            )
                        }

                        crackRays.forEach { ray ->
                            val len = maxRayLen * ray.lengthFraction * crackGrow
                            val mid1 = Offset(
                                origin.x + cos(ray.angleRad + ray.jagA) * (len * 0.45f),
                                origin.y + sin(ray.angleRad + ray.jagA) * (len * 0.45f)
                            )
                            val end = Offset(
                                origin.x + cos(ray.angleRad + ray.jagB) * len,
                                origin.y + sin(ray.angleRad + ray.jagB) * len
                            )
                            drawLine(
                                color = crackHalo.copy(alpha = 0.48f * crackFade),
                                start = origin,
                                end = mid1,
                                strokeWidth = 3.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = crackColor.copy(alpha = 0.94f * crackFade),
                                start = origin,
                                end = mid1,
                                strokeWidth = 1.3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = crackColor.copy(alpha = 0.85f * crackFade),
                                start = mid1,
                                end = end,
                                strokeWidth = 1.0.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            // Secondary branching crack fork
                            val branchLen = len * ray.branchLenFraction
                            val bAngle = ray.angleRad + ray.branchAngleDelta
                            val bEnd = Offset(
                                mid1.x + cos(bAngle) * branchLen,
                                mid1.y + sin(bAngle) * branchLen
                            )
                            drawLine(
                                color = crackColor.copy(alpha = 0.68f * crackFade),
                                start = mid1,
                                end = bEnd,
                                strokeWidth = 0.85.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Flying crystalline ice shards bursting outward from the tap point
                    val elapsedSec = s * (FROST_SHATTER_DURATION_MS / 1000f)
                    val shardFade = (1f - s * s).coerceIn(0f, 1f)
                    shards.forEach { shard ->
                        val px = origin.x + shard.originOffsetX +
                            cos(shard.angleRad) * shard.speedPxPerSec * elapsedSec
                        val py = origin.y + shard.originOffsetY +
                            sin(shard.angleRad) * shard.speedPxPerSec * elapsedSec +
                            0.5f * shard.gravityFactor * elapsedSec * elapsedSec
                        val r = shard.sizeDp.dp.toPx()
                        val alpha = (if (isDark) 0.86f else 0.92f) * shard.alphaFactor * shardFade
                        if (alpha > 0.02f) {
                            shardPath.reset()
                            shardPath.moveTo(px, py - r)
                            shardPath.lineTo(px + r * 0.65f, py + r * 0.25f)
                            shardPath.lineTo(px - r * 0.3f, py + r * 0.85f)
                            shardPath.close()
                            rotate(
                                degrees = shard.initialRotation + shard.spinDegPerSec * elapsedSec,
                                pivot = Offset(px, py)
                            ) {
                                drawPath(
                                    path = shardPath,
                                    color = (if (isDark) Color(0xFFBAE6FD) else Color(0xFFFFFFFF))
                                        .copy(alpha = alpha * 0.78f)
                                )
                                drawPath(
                                    path = shardPath,
                                    color = (if (isDark) Color(0xFFE0F2FE) else Color(0xFF38BDF8))
                                        .copy(alpha = alpha * 0.90f),
                                    style = Stroke(width = 0.9.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildCornerFrostFern(seed: Int): List<FrostFernSegment> {
    val rng = Random(seed)
    val segments = mutableListOf<FrostFernSegment>()

    fun branch(x: Float, y: Float, angleRad: Float, len: Float, depth: Int) {
        if (depth <= 0 || len < 0.08f) return
        val nx = x + cos(angleRad) * len
        val ny = y + sin(angleRad) * len
        segments.add(FrostFernSegment(x, y, nx, ny, depth))
        val spread = 0.42f + rng.nextFloat() * 0.22f
        branch(nx, ny, angleRad - spread, len * 0.62f, depth - 1)
        branch(nx, ny, angleRad + spread, len * 0.60f, depth - 1)
        if (depth >= 3) {
            branch(nx, ny, angleRad + (rng.nextFloat() - 0.5f) * 0.16f, len * 0.74f, depth - 1)
        }
    }

    branch(0f, 0f, 0.76f, 0.42f, 4)
    branch(0f, 0f, 0.26f, 0.34f, 3)
    branch(0f, 0f, 1.24f, 0.34f, 3)
    return segments
}

private fun DrawScope.drawCornerFern(
    segments: List<FrostFernSegment>,
    corner: Offset,
    dirX: Float,
    dirY: Float,
    scale: Float,
    color: Color,
    baseAlpha: Float
) {
    segments.forEach { seg ->
        val alpha = baseAlpha * (0.45f + 0.14f * seg.depth).coerceAtMost(1f)
        val strokeW = (0.55f + seg.depth * 0.22f).dp.toPx()
        drawLine(
            color = color.copy(alpha = alpha),
            start = Offset(corner.x + seg.x1 * scale * dirX, corner.y + seg.y1 * scale * dirY),
            end = Offset(corner.x + seg.x2 * scale * dirX, corner.y + seg.y2 * scale * dirY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
