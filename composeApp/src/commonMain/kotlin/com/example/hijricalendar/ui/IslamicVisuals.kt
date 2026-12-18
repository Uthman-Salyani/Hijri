package com.example.hijricalendar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.hijricalendar.ui.theme.GoldAccent
import com.example.hijricalendar.ui.theme.PrimaryGreen
import kotlin.math.abs

fun lunarPhaseLabel(day: Int): String = when (day.coerceIn(1, 30)) {
    1 -> "New Crescent (Hilal)"
    in 2..6 -> "Waxing Crescent"
    in 7..8 -> "First Quarter"
    in 9..12 -> "Waxing Gibbous"
    in 13..15 -> "Full Moon (Ayyam al-Bid)"
    in 16..20 -> "Waning Gibbous"
    in 21..22 -> "Last Quarter"
    in 23..28 -> "Waning Crescent"
    else -> "Balsamic / Moon Sighting"
}

/**
 * Renders a luminous crescent / lunar phase illustration calibrated to the Hijri day (1..30).
 */
@Composable
fun LunarPhaseIllustration(
    day: Int,
    modifier: Modifier = Modifier,
) {
    val clampedDay = day.coerceIn(1, 30)
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.38f
        val center = Offset(size.width * 0.48f, size.height * 0.52f)

        // Subtle halo glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x55E9D9AA),
                    Color(0x1AE9D9AA),
                    Color.Transparent,
                ),
                center = center,
                radius = radius * 1.55f,
            ),
            radius = radius * 1.55f,
            center = center,
        )

        val moonBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFF6EED9), Color(0xFFD7BC76)),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius),
        )

        val fullCircle = Path().apply {
            addOval(Rect(center = center, radius = radius))
        }

        when {
            clampedDay in 13..15 -> {
                drawPath(path = fullCircle, brush = moonBrush)
            }
            else -> {
                // Smoothly approximate waxing (1..12) vs waning (16..30) crescent geometry.
                val isWaxing = clampedDay <= 14
                val phaseFraction = if (isWaxing) {
                    clampedDay / 14f
                } else {
                    (30 - clampedDay).coerceAtLeast(1) / 15f
                }
                val shiftDirection = if (isWaxing) 1f else -1f
                val cutoutOffset = radius * (0.42f + phaseFraction * 0.95f) * shiftDirection
                val cutoutRadius = radius * (1.02f - phaseFraction * 0.14f)

                val cutoutCircle = Path().apply {
                    addOval(
                        Rect(
                            center = Offset(center.x + cutoutOffset, center.y - radius * 0.12f),
                            radius = cutoutRadius,
                        )
                    )
                }

                val crescentPath = Path().apply {
                    op(fullCircle, cutoutCircle, PathOperation.Difference)
                }
                drawPath(path = crescentPath, brush = moonBrush)
            }
        }

        // Small star accents
        val starCenter = Offset(center.x + radius * 0.98f, center.y - radius * 0.72f)
        val starR = radius * 0.14f
        val starPath = Path().apply {
            moveTo(starCenter.x, starCenter.y - starR)
            lineTo(starCenter.x + starR * 0.28f, starCenter.y - starR * 0.28f)
            lineTo(starCenter.x + starR, starCenter.y)
            lineTo(starCenter.x + starR * 0.28f, starCenter.y + starR * 0.28f)
            lineTo(starCenter.x, starCenter.y + starR)
            lineTo(starCenter.x - starR * 0.28f, starCenter.y + starR * 0.28f)
            lineTo(starCenter.x - starR, starCenter.y)
            lineTo(starCenter.x - starR * 0.28f, starCenter.y - starR * 0.28f)
            close()
        }
        drawPath(path = starPath, color = Color(0xFFEBD9A5))
    }
}

/**
 * Draws a subtle architectural mosque dome and minaret silhouette watermark.
 */
@Composable
fun MosqueSkylineWatermark(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.76f)
            lineTo(w * 0.08f, h * 0.76f)

            // Left minaret
            lineTo(w * 0.08f, h * 0.42f)
            lineTo(w * 0.095f, h * 0.26f)
            lineTo(w * 0.11f, h * 0.42f)
            lineTo(w * 0.11f, h * 0.74f)

            // Side arch
            lineTo(w * 0.22f, h * 0.74f)
            quadraticTo(w * 0.27f, h * 0.56f, w * 0.32f, h * 0.74f)

            // Central grand dome
            lineTo(w * 0.38f, h * 0.72f)
            cubicTo(
                w * 0.38f, h * 0.40f,
                w * 0.47f, h * 0.28f,
                w * 0.50f, h * 0.20f,
            )
            cubicTo(
                w * 0.53f, h * 0.28f,
                w * 0.62f, h * 0.40f,
                w * 0.62f, h * 0.72f,
            )

            // Right side arch
            lineTo(w * 0.68f, h * 0.74f)
            quadraticTo(w * 0.73f, h * 0.56f, w * 0.78f, h * 0.74f)

            // Tall right minaret
            lineTo(w * 0.87f, h * 0.74f)
            lineTo(w * 0.87f, h * 0.34f)
            lineTo(w * 0.888f, h * 0.14f)
            lineTo(w * 0.906f, h * 0.34f)
            lineTo(w * 0.906f, h * 0.76f)

            lineTo(w, h * 0.76f)
            lineTo(w, h)
            close()
        }
        drawPath(path = path, color = color)

        // Small spire finial on central dome
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.20f),
            end = Offset(w * 0.50f, h * 0.12f),
            strokeWidth = 2.5f,
        )
    }
}

/**
 * Draws a decorative Islamic lantern accent for the astronomical disclaimer banner.
 */
@Composable
fun LanternDecoration(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Finial ring
        drawCircle(
            color = GoldAccent,
            radius = w * 0.10f,
            center = Offset(cx, h * 0.10f),
            style = Stroke(width = 2.5f),
        )

        // Dome cap
        val cap = Path().apply {
            moveTo(cx - w * 0.28f, h * 0.34f)
            quadraticTo(cx, h * 0.14f, cx + w * 0.28f, h * 0.34f)
            close()
        }
        drawPath(path = cap, color = PrimaryGreen)

        // Lantern glass body
        val bodyLeft = cx - w * 0.24f
        val bodyTop = h * 0.34f
        val bodyWidth = w * 0.48f
        val bodyHeight = h * 0.44f
        drawRect(
            color = PrimaryGreen,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyWidth, bodyHeight),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF3C4), GoldAccent),
                center = Offset(cx, bodyTop + bodyHeight * 0.5f),
                radius = bodyWidth * 0.45f,
            ),
            topLeft = Offset(cx - w * 0.13f, bodyTop + h * 0.06f),
            size = Size(w * 0.26f, bodyHeight - h * 0.12f),
        )

        // Base pedestal
        val base = Path().apply {
            moveTo(cx - w * 0.28f, h * 0.78f)
            lineTo(cx + w * 0.28f, h * 0.78f)
            lineTo(cx + w * 0.18f, h * 0.90f)
            lineTo(cx - w * 0.18f, h * 0.90f)
            close()
        }
        drawPath(path = base, color = PrimaryGreen)
    }
}
