package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.example.data.ClassStatus
import com.example.ui.theme.FeaturedGlassCardShape
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.GlassLavenderSoft
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveBg
import com.example.ui.theme.StatusLiveBgDark
import com.example.ui.theme.AppSeason
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.TimelineCardShape
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.pastelSubjectBorderColor
import com.example.ui.theme.pastelSubjectCardFill
import com.example.ui.theme.pastelSubjectPillBg
import com.example.ui.theme.seasonalPaletteFor
import com.example.ui.theme.frostedGlassBorderBrush
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.util.AppStrings
import com.example.util.LocaleUtils

/** Shared refined rounded-rectangle corner shape (16.dp) for cards. */
val ScheduleCardShape = FrostedCardShape

/**
 * Clean card surface fill:
 * - Light mode: crisp solid white for maximum readability over any wallpaper.
 * - Dark mode: high-opacity obsidian glass allowing background contours to show subtly.
 */
fun scheduleCardSurfaceColor(
    isDark: Boolean,
    isLiteMode: Boolean,
    elevated: Boolean = false
): Color = frostedCardFill(isDark = isDark, isLiteMode = isLiteMode, strong = elevated)

/** Thin, understated hairline border; Light Mode relies on subtle soft shadows instead of heavy borders. */
fun scheduleCardBorder(
    isDark: Boolean,
    isLiteMode: Boolean = false,
    isLive: Boolean = false,
    accentHint: Color? = null
): BorderStroke {
    if (isLive) {
        val liveBrush = Brush.verticalGradient(
            listOf(
                if (isDark) StatusLiveFgDark.copy(alpha = 0.55f) else StatusLiveFg.copy(alpha = 0.45f),
                if (isDark) GlassCyan.copy(alpha = 0.24f) else StatusLiveFg.copy(alpha = 0.22f)
            )
        )
        return BorderStroke(if (isDark) 1.dp else 0.9.dp, liveBrush)
    }
    return BorderStroke(
        width = if (isDark) 0.9.dp else 0.65.dp,
        brush = frostedGlassBorderBrush(isDark = isDark, isLiteMode = isLiteMode, accentHint = accentHint)
    )
}

/**
 * Clean card surface finish drawn behind content:
 * - Light mode: stays pure solid white (zero hazy tint), adding only the whisper-thin top subject accent.
 * - Dark mode: subtle vertical obsidian glass sheen + top specular hairline or subject accent line.
 */
fun Modifier.glassPanelFinish(
    isDark: Boolean,
    isLiteMode: Boolean,
    accentLineColor: Color? = null,
    accentLineHeight: Dp = 2.5.dp
): Modifier {
    if (isLiteMode || !isDark) {
        if (accentLineColor == null) return this
        return drawWithCache {
            val lineSize = Size(size.width, accentLineHeight.toPx())
            onDrawBehind {
                drawRect(color = accentLineColor, topLeft = Offset.Zero, size = lineSize)
            }
        }
    }
    return drawWithCache {
        val frostBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.065f),
                Color.White.copy(alpha = 0.01f),
                GlassLavenderSoft.copy(alpha = 0.035f)
            )
        )
        val topHighlight = Color.White.copy(alpha = 0.16f)
        val hairlinePx = 0.9.dp.toPx()
        val inset = size.width * 0.04f
        val barSize = Size(size.width, accentLineHeight.toPx())
        onDrawBehind {
            drawRect(brush = frostBrush)
            if (accentLineColor != null) {
                drawRect(color = accentLineColor, topLeft = Offset.Zero, size = barSize)
            } else {
                drawLine(
                    color = topHighlight,
                    start = Offset(inset, hairlinePx),
                    end = Offset(size.width - inset, hairlinePx),
                    strokeWidth = hairlinePx
                )
            }
        }
    }
}

/**
 * Soft multi-layer elevation shadow rendered strictly via DrawScope (zero Android clipping artifacts).
 * Gives solid white Light Mode cards crisp separation against light/gray wallpapers without heavy borders.
 */
fun Modifier.subtleGlassDepth(
    isDark: Boolean,
    isLiteMode: Boolean,
    cornerRadius: Dp = 16.dp
): Modifier {
    if (isLiteMode) return this
    return if (isDark) {
        val shadowColor = Color(0x52000000)
        drawWithCache {
            val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            val yOffset = 2.5.dp.toPx()
            onDrawBehind {
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(0f, yOffset),
                    size = size,
                    cornerRadius = cr
                )
            }
        }
    } else {
        val softAmbient = Color(0x0B0F172A)
        val softDrop = Color(0x140F172A)
        drawWithCache {
            val basePx = cornerRadius.toPx()
            val ambientCr = CornerRadius(basePx + 1.dp.toPx(), basePx + 1.dp.toPx())
            val dropCr = CornerRadius(basePx, basePx)
            val ambientPad = 1.dp.toPx()
            val ambientY = 1.dp.toPx()
            val dropY = 3.dp.toPx()
            onDrawBehind {
                drawRoundRect(
                    color = softAmbient,
                    topLeft = Offset(-ambientPad, ambientY),
                    size = Size(size.width + ambientPad * 2f, size.height + ambientPad),
                    cornerRadius = ambientCr
                )
                drawRoundRect(
                    color = softDrop,
                    topLeft = Offset(0f, dropY),
                    size = size,
                    cornerRadius = dropCr
                )
            }
        }
    }
}

/** Very subtle horizontal accent line along the top edge of a clipped card. */
fun Modifier.topAccentIndicator(
    color: Color,
    height: Dp = 2.5.dp
): Modifier = drawWithCache {
    val barSize = Size(size.width, height.toPx())
    onDrawBehind {
        drawRect(
            color = color,
            topLeft = Offset.Zero,
            size = barSize
        )
    }
}

/**
 * Subtle, season-matched treatment painted strictly behind finished-class cards.
 * - Winter: frosted/icy crystalline veil, diagonal frost sheen & tiny corner crystal.
 * - Summer: calm, restrained sunlit amber-cream corner glow (no flames or overheating colors).
 * - Monsoon: soft misty aqua sheen with faint diagonal rain glints.
 * - Spring: whisper-light blossom tint with delicate corner petals.
 * - Autumn / Late Autumn: airy clear/golden mist with a faint leaf accent.
 * - Ramadan: calm twilight-indigo/gold wash with minimal crescent moon & stars.
 *
 * Uses only DrawScope gradients/opacity (no heavy blur or continuous loops).
 */
private fun Modifier.finishedClassSeasonalFinish(
    season: AppSeason,
    progress: Float,
    isDark: Boolean,
    isLiteMode: Boolean
): Modifier {
    if (isLiteMode || season == AppSeason.NONE || progress <= 0.01f) return this
    return drawWithCache {
        val w = size.width
        val h = size.height
        val leafPath = Path()
        val crescentPath = Path()
        val frostBrush = when (season) {
            AppSeason.WINTER -> Brush.linearGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFFBAE6FD).copy(alpha = 0.14f * progress),
                        Color(0xFF7DD3FC).copy(alpha = 0.06f * progress),
                        Color(0xFFE0F2FE).copy(alpha = 0.09f * progress)
                    )
                } else {
                    listOf(
                        Color(0xFFE0F2FE).copy(alpha = 0.72f * progress),
                        Color(0xFFF0F9FF).copy(alpha = 0.56f * progress),
                        Color(0xFFBAE6FD).copy(alpha = 0.34f * progress)
                    )
                },
                start = Offset.Zero,
                end = Offset(w, h)
            )
            AppSeason.SUMMER -> Brush.radialGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFFFDE68A).copy(alpha = 0.13f * progress),
                        Color(0xFFFCD34D).copy(alpha = 0.04f * progress),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        Color(0xFFFEF3C7).copy(alpha = 0.62f * progress),
                        Color(0xFFFFFBEB).copy(alpha = 0.28f * progress),
                        Color.Transparent
                    )
                },
                center = Offset(w * 0.90f, h * 0.16f),
                radius = maxOf(w, h) * 0.68f
            )
            AppSeason.MONSOON -> Brush.linearGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.09f * progress),
                        Color(0xFF0EA5E9).copy(alpha = 0.04f * progress),
                        Color(0xFF64748B).copy(alpha = 0.07f * progress)
                    )
                } else {
                    listOf(
                        Color(0xFFE0F2FE).copy(alpha = 0.48f * progress),
                        Color(0xFFF1F5F9).copy(alpha = 0.34f * progress),
                        Color(0xFFBAE6FD).copy(alpha = 0.20f * progress)
                    )
                },
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
            AppSeason.SPRING -> Brush.radialGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFFF9A8D4).copy(alpha = 0.10f * progress),
                        Color(0xFFC4B5FD).copy(alpha = 0.03f * progress),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        Color(0xFFFCE7F3).copy(alpha = 0.56f * progress),
                        Color(0xFFFFF7ED).copy(alpha = 0.20f * progress),
                        Color.Transparent
                    )
                },
                center = Offset(w * 0.88f, h * 0.22f),
                radius = maxOf(w, h) * 0.62f
            )
            AppSeason.AUTUMN -> Brush.linearGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFF93C5FD).copy(alpha = 0.09f * progress),
                        Color.Transparent,
                        Color(0xFFC7D2FE).copy(alpha = 0.05f * progress)
                    )
                } else {
                    listOf(
                        Color(0xFFEFF6FF).copy(alpha = 0.56f * progress),
                        Color(0xFFF8FAFC).copy(alpha = 0.24f * progress),
                        Color.Transparent
                    )
                },
                start = Offset(w, 0f),
                end = Offset(0f, h)
            )
            AppSeason.LATE_AUTUMN -> Brush.radialGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFFFDE68A).copy(alpha = 0.09f * progress),
                        Color(0xFF94A3B8).copy(alpha = 0.03f * progress),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        Color(0xFFFEF9C3).copy(alpha = 0.45f * progress),
                        Color(0xFFFDFBF4).copy(alpha = 0.20f * progress),
                        Color.Transparent
                    )
                },
                center = Offset(w * 0.86f, h * 0.20f),
                radius = maxOf(w, h) * 0.62f
            )
            AppSeason.RAMADAN -> Brush.linearGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFF1E3A5F).copy(alpha = 0.34f * progress),
                        Color(0xFF12233E).copy(alpha = 0.16f * progress),
                        Color(0xFFE6C67A).copy(alpha = 0.07f * progress)
                    )
                } else {
                    listOf(
                        Color(0xFFEEF2FF).copy(alpha = 0.56f * progress),
                        Color(0xFFF8FAFC).copy(alpha = 0.30f * progress),
                        Color(0xFFFEF3C7).copy(alpha = 0.36f * progress)
                    )
                },
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
            AppSeason.NONE -> null
        }

        // Subtle Winter diagonal crystalline sheen band
        val winterSheen = if (season == AppSeason.WINTER) {
            Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = (if (isDark) 0.10f else 0.48f) * progress),
                    Color.Transparent
                ),
                start = Offset(w * 0.35f, 0f),
                end = Offset(w * 0.72f, h)
            )
        } else null

        val topEdgeTint = when (season) {
            AppSeason.WINTER -> Color(if (isDark) 0xFFBAE6FD else 0xFF7DD3FC).copy(alpha = 0.45f * progress)
            AppSeason.SUMMER -> Color(if (isDark) 0xFFFDE68A else 0xFFF59E0B).copy(alpha = 0.28f * progress)
            AppSeason.MONSOON -> Color(if (isDark) 0xFF7DD3FC else 0xFF0284C7).copy(alpha = 0.25f * progress)
            AppSeason.SPRING -> Color(if (isDark) 0xFFF9A8D4 else 0xFFEC4899).copy(alpha = 0.22f * progress)
            AppSeason.AUTUMN -> Color(if (isDark) 0xFF93C5FD else 0xFF38BDF8).copy(alpha = 0.24f * progress)
            AppSeason.LATE_AUTUMN -> Color(if (isDark) 0xFFFDE68A else 0xFFD97706).copy(alpha = 0.24f * progress)
            AppSeason.RAMADAN -> Color(if (isDark) 0xFFE6C67A else 0xFFB45309).copy(alpha = 0.32f * progress)
            AppSeason.NONE -> Color.Transparent
        }

        val crystalStroke = 1.dp.toPx()
        val motifCenter = Offset(w - 22.dp.toPx(), h - 18.dp.toPx())

        // Precompute clean leaf path for Autumn / Late Autumn
        if (season == AppSeason.AUTUMN || season == AppSeason.LATE_AUTUMN) {
            val r = 7.dp.toPx()
            leafPath.moveTo(0f, -r)
            leafPath.quadraticTo(r * 0.85f, -r * 0.1f, 0f, r)
            leafPath.quadraticTo(-r * 0.85f, -r * 0.1f, 0f, -r)
            leafPath.close()
        }

        // Precompute minimal crescent moon silhouette for Ramadan (no saveLayer needed)
        if (season == AppSeason.RAMADAN) {
            val outerR = 7.5.dp.toPx()
            val innerR = 6.2.dp.toPx()
            val cx = motifCenter.x
            val cy = motifCenter.y - 2.dp.toPx()
            val pathOuter = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - outerR, cy - outerR, cx + outerR, cy + outerR))
            }
            val pathCut = Path().apply {
                val shiftX = outerR * 0.42f
                val shiftY = -outerR * 0.22f
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        cx + shiftX - innerR,
                        cy + shiftY - innerR,
                        cx + shiftX + innerR,
                        cy + shiftY + innerR
                    )
                )
            }
            crescentPath.op(pathOuter, pathCut, androidx.compose.ui.graphics.PathOperation.Difference)
        }

        onDrawBehind {
            if (frostBrush != null) {
                drawRect(brush = frostBrush)
            }
            if (winterSheen != null) {
                drawRect(brush = winterSheen)
            }
            // Delicate hairline highlight right below the top accent strip
            drawLine(
                color = topEdgeTint,
                start = Offset(0f, 3.dp.toPx()),
                end = Offset(w, 3.dp.toPx()),
                strokeWidth = 0.85.dp.toPx()
            )
            when (season) {
                AppSeason.WINTER -> drawFinishedFrostMotif(
                    center = motifCenter,
                    radius = 7.5.dp.toPx(),
                    color = Color(if (isDark) 0xFFE0F2FE else 0xFF38BDF8).copy(alpha = (if (isDark) 0.34f else 0.42f) * progress),
                    stroke = crystalStroke
                )
                AppSeason.MONSOON -> {
                    val streakColor = Color(if (isDark) 0xFFBAE6FD else 0xFF0284C7)
                        .copy(alpha = (if (isDark) 0.14f else 0.15f) * progress)
                    val sStroke = 1.dp.toPx()
                    listOf(0.76f, 0.83f, 0.90f, 0.95f).forEachIndexed { idx, xFrac ->
                        val topX = w * xFrac
                        val topY = h * (0.14f + (idx % 2) * 0.18f)
                        drawLine(
                            color = streakColor,
                            start = Offset(topX, topY),
                            end = Offset(topX - 8.dp.toPx(), topY + 22.dp.toPx()),
                            strokeWidth = sStroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
                AppSeason.SPRING -> {
                    val petalColor = Color(if (isDark) 0xFFFBCFE8 else 0xFFF472B6)
                        .copy(alpha = (if (isDark) 0.24f else 0.30f) * progress)
                    rotate(degrees = -24f, pivot = motifCenter) {
                        drawOval(
                            color = petalColor,
                            topLeft = Offset(motifCenter.x - 5.5.dp.toPx(), motifCenter.y - 3.dp.toPx()),
                            size = Size(11.dp.toPx(), 6.dp.toPx())
                        )
                    }
                    val p2 = Offset(motifCenter.x - 13.dp.toPx(), motifCenter.y + 4.dp.toPx())
                    rotate(degrees = 22f, pivot = p2) {
                        drawOval(
                            color = petalColor.copy(alpha = petalColor.alpha * 0.72f),
                            topLeft = Offset(p2.x - 4.dp.toPx(), p2.y - 2.2.dp.toPx()),
                            size = Size(8.dp.toPx(), 4.4.dp.toPx())
                        )
                    }
                }
                AppSeason.AUTUMN, AppSeason.LATE_AUTUMN -> {
                    val leafTint = if (season == AppSeason.AUTUMN) {
                        Color(if (isDark) 0xFF93C5FD else 0xFF38BDF8)
                    } else {
                        Color(if (isDark) 0xFFFDE68A else 0xFFD97706)
                    }.copy(alpha = (if (isDark) 0.26f else 0.30f) * progress)
                    drawContext.canvas.save()
                    drawContext.canvas.translate(motifCenter.x, motifCenter.y)
                    drawContext.canvas.rotate(28f)
                    drawPath(path = leafPath, color = leafTint)
                    drawContext.canvas.restore()
                }
                AppSeason.RAMADAN -> {
                    val gold = Color(if (isDark) 0xFFE6C67A else 0xFFB45309)
                        .copy(alpha = (if (isDark) 0.38f else 0.34f) * progress)
                    drawPath(path = crescentPath, color = gold)
                    // Subtle pinpoint star accents
                    drawCircle(
                        color = gold.copy(alpha = gold.alpha * 0.90f),
                        radius = 1.4.dp.toPx(),
                        center = Offset(motifCenter.x + 7.dp.toPx(), motifCenter.y - 9.dp.toPx())
                    )
                    drawCircle(
                        color = gold.copy(alpha = gold.alpha * 0.68f),
                        radius = 1.0.dp.toPx(),
                        center = Offset(motifCenter.x - 11.dp.toPx(), motifCenter.y - 6.dp.toPx())
                    )
                    // Minimal lantern diamond glint (subtle, respectful)
                    val lCenter = Offset(motifCenter.x - 17.dp.toPx(), motifCenter.y + 3.dp.toPx())
                    drawCircle(
                        color = gold.copy(alpha = gold.alpha * 0.28f),
                        radius = 4.2.dp.toPx(),
                        center = lCenter
                    )
                    drawCircle(
                        color = gold.copy(alpha = gold.alpha * 0.65f),
                        radius = 1.3.dp.toPx(),
                        center = lCenter
                    )
                }
                AppSeason.SUMMER, AppSeason.NONE -> Unit
            }
        }
    }
}

private fun DrawScope.drawFinishedFrostMotif(
    center: Offset,
    radius: Float,
    color: Color,
    stroke: Float
) {
    val arm = radius
    for (i in 0 until 3) {
        val rad = (i * 60.0) * PI / 180.0
        val dx = (cos(rad) * arm).toFloat()
        val dy = (sin(rad) * arm).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = color.copy(alpha = color.alpha * 0.45f),
        radius = radius * 0.36f,
        center = center,
        style = Stroke(width = stroke * 0.85f)
    )
}

/**
 * Unified, proportionate card container shared across Home, Routine, Teacher, Calendar, Exams, and Notices.
 * Uses crisp solid white + soft shadow in Light Mode, and rich obsidian glass in Dark Mode.
 * When [isFinished] is true on class cards, applies a gentle, season-matched treatment
 * (frosted winter, calm sunlit summer, monsoon rain sheen, petal/leaf, or Ramadan night-sky accent).
 */
@Composable
fun CompactScheduleCardShell(
    accentColor: Color?,
    modifier: Modifier = Modifier,
    isLive: Boolean = false,
    isMuted: Boolean = false,
    isFinished: Boolean = false,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 13.dp,
    verticalSpacing: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = LocalAccentGradient.current
    val activeSeason = if (isFinished && !accent.isLiteMode) accent.activeSeason else AppSeason.NONE
    val finishedProgress by if (accent.reduceMotion || accent.isLiteMode) {
        androidx.compose.runtime.rememberUpdatedState(if (activeSeason != AppSeason.NONE) 1f else 0f)
    } else {
        animateFloatAsState(
            targetValue = if (activeSeason != AppSeason.NONE) 1f else 0f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            label = "finished_card_season_transition"
        )
    }
    val seasonBorderHint = when (activeSeason) {
        AppSeason.WINTER -> if (accent.isDark) Color(0xFFBAE6FD) else Color(0xFF38BDF8)
        AppSeason.SUMMER -> if (accent.isDark) Color(0xFFFDE68A) else Color(0xFFF59E0B)
        AppSeason.MONSOON -> if (accent.isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        AppSeason.SPRING -> if (accent.isDark) Color(0xFFF9A8D4) else Color(0xFFEC4899)
        AppSeason.AUTUMN -> if (accent.isDark) Color(0xFF93C5FD) else Color(0xFF38BDF8)
        AppSeason.LATE_AUTUMN -> if (accent.isDark) Color(0xFFFDE68A) else Color(0xFFD97706)
        AppSeason.RAMADAN -> if (accent.isDark) Color(0xFFE6C67A) else Color(0xFF1E3A5F)
        AppSeason.NONE -> null
    }

    val surfaceColor = remember(accent.isDark, accent.isLiteMode, elevated) {
        scheduleCardSurfaceColor(accent.isDark, accent.isLiteMode, elevated)
    }
    val borderStroke = remember(accent.isDark, accent.isLiteMode, isLive, seasonBorderHint) {
        scheduleCardBorder(
            isDark = accent.isDark,
            isLiteMode = accent.isLiteMode,
            isLive = isLive,
            accentHint = if (isLive) null else seasonBorderHint
        )
    }
    val indicatorColor = when {
        accentColor == null -> null
        isMuted -> accentColor.copy(alpha = 0.34f)
        else -> accentColor.copy(alpha = if (accent.isDark) 0.78f else 0.76f)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(ScheduleCardShape)
                        .pressScaleFeedback(interactionSource, accent.reduceMotion, pressedScale = 0.985f)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(),
                            onClickLabel = onClickLabel,
                            onClick = onClick
                        )
                } else Modifier
            ),
        shape = ScheduleCardShape,
        color = surfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = borderStroke
    ) {
        SeasonalFinishedCardHost(
            season = activeSeason,
            enabled = isFinished &&
                activeSeason != AppSeason.NONE &&
                !accent.isLiteMode &&
                !accent.reduceMotion,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanelFinish(
                        isDark = accent.isDark,
                        isLiteMode = accent.isLiteMode,
                        accentLineColor = indicatorColor,
                        accentLineHeight = 2.5.dp
                    )
                    .finishedClassSeasonalFinish(
                        season = if (isFinished) accent.activeSeason else AppSeason.NONE,
                        progress = finishedProgress,
                        isDark = accent.isDark,
                        isLiteMode = accent.isLiteMode
                    )
                    .then(if (isMuted) Modifier.alpha(if (accent.isDark) 0.80f else 0.84f) else Modifier)
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                content = content
            )
        }
    }
}

/**
 * Timeline-style pastel schedule card container matching the redesigned card look:
 * - Left time rail displaying the short start time (e.g. "8:00", "8:45", "11:00").
 * - Right rounded pastel subject card (`20.dp` radius), borderless by default or framed with
 *   a crisp `1.8.dp` solid subject-colored outline when [isHighlighted] (live / next class).
 * - Preserves [SeasonalFinishedCardHost] and [finishedClassSeasonalFinish] on finished classes.
 */
@Composable
fun TimelinePastelCardShell(
    startTimeLabel: String,
    subjectColor: Color?,
    modifier: Modifier = Modifier,
    endTimeLabel: String? = null,
    isHighlighted: Boolean = false,
    isFinished: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    horizontalPadding: Dp = 19.dp,
    verticalPadding: Dp = 19.dp,
    verticalSpacing: Dp = 7.5.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = LocalAccentGradient.current
    val activeSeason = if (isFinished && !accent.isLiteMode) accent.activeSeason else AppSeason.NONE
    val finishedProgress by if (accent.reduceMotion || accent.isLiteMode) {
        androidx.compose.runtime.rememberUpdatedState(if (activeSeason != AppSeason.NONE) 1f else 0f)
    } else {
        animateFloatAsState(
            targetValue = if (activeSeason != AppSeason.NONE) 1f else 0f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            label = "timeline_finished_season_transition"
        )
    }

    val cardFill = if (subjectColor != null) {
        pastelSubjectCardFill(subjectColor, accent.isDark, accent.isLiteMode)
    } else {
        if (accent.isDark) Color(0xD81B2030) else Color(0xFFF1F5F9)
    }
    val cardBorder: BorderStroke? = when {
        isHighlighted && subjectColor != null -> BorderStroke(
            width = 1.8.dp,
            color = pastelSubjectBorderColor(subjectColor, accent.isDark)
        )
        accent.isDark && !accent.isLiteMode -> BorderStroke(
            width = 0.8.dp,
            color = Color.White.copy(alpha = 0.10f)
        )
        else -> null
    }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left timeline start-to-end time rail (+50% larger for quick scanning)
        Column(
            modifier = Modifier
                .width(82.dp)
                .padding(top = verticalPadding - 1.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = startTimeLabel,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 22.5.sp,
                    lineHeight = 26.sp,
                    letterSpacing = (-0.3).sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(
                    alpha = if (isFinished) 0.62f else 0.95f
                ),
                maxLines = 1,
                softWrap = false
            )
            if (!endTimeLabel.isNullOrBlank()) {
                Text(
                    text = endTimeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground.copy(
                        alpha = if (isFinished) 0.45f else 0.68f
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Right pastel rounded subject card
        Surface(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(TimelineCardShape)
                            .pressScaleFeedback(interactionSource, accent.reduceMotion, pressedScale = 0.985f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(),
                                onClickLabel = onClickLabel,
                                onClick = onClick
                            )
                    } else Modifier
                ),
            shape = TimelineCardShape,
            color = cardFill,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 0.dp,
            border = cardBorder
        ) {
            SeasonalFinishedCardHost(
                season = activeSeason,
                enabled = isFinished &&
                    activeSeason != AppSeason.NONE &&
                    !accent.isLiteMode &&
                    !accent.reduceMotion,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 108.dp)
                        .finishedClassSeasonalFinish(
                            season = if (isFinished) accent.activeSeason else AppSeason.NONE,
                            progress = finishedProgress,
                            isDark = accent.isDark,
                            isLiteMode = accent.isLiteMode
                        )
                        .then(if (isFinished) Modifier.alpha(if (accent.isDark) 0.80f else 0.86f) else Modifier)
                        .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                    verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                    content = content
                )
            }
        }
    }
}

/** Solid subject-colored pill badge used inside highlighted Live / Next class cards. */
@Composable
fun TimelineHighlightPill(
    label: String,
    subjectColor: Color,
    isLive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val bg = remember(subjectColor, isDark) { pastelSubjectPillBg(subjectColor, isDark) }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Slightly larger Weekend panel with immediate visual recognition,
 * subtle blue/lavender accent, crisp date chip, and clean description.
 */
@Composable
fun WeekendGlassCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    dateLine: String? = null,
    secondaryLine: String? = null,
    badgeLabel: String? = null
) {
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val isLite = accent.isLiteMode
    val seasonPalette = if (!isLite && accent.activeSeason != AppSeason.NONE) {
        seasonalPaletteFor(accent.activeSeason, isDark)
    } else null
    val blueAccent = seasonPalette?.primary ?: if (isDark) GlassElectricBlueSoft else GlassElectricBlue
    val secondaryAccent = seasonPalette?.secondary ?: if (isDark) GlassCyan else Color(0xFF0369A1)

    val borderStroke = remember(isDark, isLite, accent.activeSeason) {
        BorderStroke(
            width = if (isDark) 1.dp else 0.75.dp,
            brush = frostedGlassBorderBrush(
                isDark = isDark,
                isLiteMode = isLite,
                accentHint = if (seasonPalette != null && isDark) seasonPalette.mutedAccent else blueAccent
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .subtleGlassDepth(isDark, isLite, cornerRadius = 18.dp),
        shape = FeaturedGlassCardShape,
        color = frostedCardFill(isDark, isLite, strong = true),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isLite) Modifier else Modifier.drawWithCache {
                        val radialGlow = Brush.radialGradient(
                            colors = listOf(
                                blueAccent.copy(alpha = if (isDark) 0.14f else 0.06f),
                                secondaryAccent.copy(alpha = if (isDark) 0.05f else 0.02f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.16f, size.height * 0.22f),
                            radius = size.maxDimension * 0.72f
                        )
                        val frostSheen = if (isDark) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.06f),
                                    Color.Transparent,
                                    GlassLavenderSoft.copy(alpha = 0.05f)
                                )
                            )
                        } else null
                        val topBar = Brush.horizontalGradient(
                            listOf(
                                blueAccent.copy(alpha = if (isDark) 0.80f else 0.78f),
                                secondaryAccent.copy(alpha = if (isDark) 0.60f else 0.56f)
                            )
                        )
                        val barSize = Size(size.width, 3.dp.toPx())
                        onDrawBehind {
                            if (frostSheen != null) drawRect(brush = frostSheen)
                            drawRect(brush = radialGlow)
                            drawRect(brush = topBar, topLeft = Offset.Zero, size = barSize)
                        }
                    }
                )
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Weekend,
                    contentDescription = title,
                    tint = blueAccent,
                    modifier = Modifier.size(25.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (!badgeLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(blueAccent.copy(alpha = if (isDark) 0.20f else 0.10f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = blueAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (!dateLine.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isDark -> Color.White.copy(alpha = 0.06f)
                                seasonPalette != null -> seasonPalette.lightChipBg
                                else -> Color(0xFFF1F5F9)
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = blueAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = dateLine,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!secondaryLine.isNullOrBlank()) {
                            Text(
                                text = secondaryLine,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryAccent
                            )
                        }
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Small, clear status label for Live / Upcoming / Finished classes. */
@Composable
fun CompactStatusLabel(
    status: ClassStatus,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val (bg, fg, label) = when (status) {
        ClassStatus.LIVE -> Triple(
            if (isDark) StatusLiveBgDark.copy(alpha = 0.85f) else StatusLiveBg,
            if (isDark) StatusLiveFgDark else StatusLiveFg,
            strings.statusLive
        )
        ClassStatus.UPCOMING -> Triple(
            if (isDark) GlassElectricBlue.copy(alpha = 0.22f) else Color(0xFFDBEAFE),
            if (isDark) GlassElectricBlueSoft else Color(0xFF1D4ED8),
            strings.statusUpcoming
        )
        ClassStatus.FINISHED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 1f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.statusFinished
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (status == ClassStatus.LIVE) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Matching compact status label for exams (Live / Completed). */
@Composable
fun CompactExamStatusLabel(
    isLive: Boolean,
    isCompleted: Boolean,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    if (!isLive && !isCompleted) return
    val isDark = LocalAccentGradient.current.isDark
    val bg = if (isLive) {
        if (isDark) StatusLiveBgDark.copy(alpha = 0.85f) else StatusLiveBg
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 1f)
    }
    val fg = if (isLive) {
        if (isDark) StatusLiveFgDark else StatusLiveFg
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val label = if (isLive) strings.statusInProgress else strings.statusCompleted

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Compact inline countdown chip ("Ends in …" / "Starts in …") placed cleanly beside class time. */
@Composable
fun CompactCountdownLabel(
    countdown: LocaleUtils.ClassCountdown,
    subjectColor: Color,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val bg = if (countdown.isLive) {
        if (isDark) StatusLiveBgDark.copy(alpha = 0.82f) else StatusLiveBg
    } else {
        subjectBadgeBg(subjectColor, isDark)
    }
    val fg = if (countdown.isLive) {
        if (isDark) StatusLiveFgDark else StatusLiveFg
    } else {
        subjectBadgeFg(subjectColor, isDark)
    }
    val icon = if (countdown.isLive) Icons.Outlined.Timer else Icons.Outlined.HourglassTop
    val label = if (countdown.isLive) {
        strings.endsInLabel(countdown.remainingMinutes)
    } else {
        strings.startsInLabel(countdown.remainingMinutes)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag(if (countdown.isLive) "live_countdown_pill" else "upcoming_countdown_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.5.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
