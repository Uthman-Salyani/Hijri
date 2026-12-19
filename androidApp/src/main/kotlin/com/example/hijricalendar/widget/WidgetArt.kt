package com.example.hijricalendar.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader

/** Draws the same moon and skyline as the in-app Hero card, for use in RemoteViews. */
object WidgetArt {

    fun moonBitmap(day: Int, sizePx: Int): Bitmap {
        val d = day.coerceIn(1, 30)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val size = sizePx.toFloat()
        val radius = size * 0.38f
        val cx = size * 0.48f
        val cy = size * 0.52f

        // Halo glow
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius * 1.55f,
                intArrayOf(0x55E9D9AA, 0x1AE9D9AA, Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius * 1.55f, halo)

        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - radius, cy - radius, cx + radius, cy + radius,
                Color.parseColor("#F6EED9"), Color.parseColor("#D7BC76"),
                Shader.TileMode.CLAMP,
            )
        }

        val full = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }

        if (d in 13..15) {
            canvas.drawPath(full, moonPaint)
        } else {
            val isWaxing = d <= 14
            val phaseFraction = if (isWaxing) d / 14f else (30 - d).coerceAtLeast(1) / 15f
            val shift = if (isWaxing) 1f else -1f
            val cutoutOffset = radius * (0.42f + phaseFraction * 0.95f) * shift
            val cutoutRadius = radius * (1.02f - phaseFraction * 0.14f)

            val cutout = Path().apply {
                addCircle(cx + cutoutOffset, cy - radius * 0.12f, cutoutRadius, Path.Direction.CW)
            }
            val crescent = Path(full)
            crescent.op(cutout, Path.Op.DIFFERENCE)
            canvas.drawPath(crescent, moonPaint)
        }

        // Small star accent
        val sx = cx + radius * 0.98f
        val sy = cy - radius * 0.72f
        val r = radius * 0.14f
        val star = Path().apply {
            moveTo(sx, sy - r)
            lineTo(sx + r * 0.28f, sy - r * 0.28f)
            lineTo(sx + r, sy)
            lineTo(sx + r * 0.28f, sy + r * 0.28f)
            lineTo(sx, sy + r)
            lineTo(sx - r * 0.28f, sy + r * 0.28f)
            lineTo(sx - r, sy)
            lineTo(sx - r * 0.28f, sy - r * 0.28f)
            close()
        }
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EBD9A5") }
        canvas.drawPath(star, starPaint)

        return bmp
    }

    fun skylineBitmap(widthPx: Int, heightPx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()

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
            quadTo(w * 0.27f, h * 0.56f, w * 0.32f, h * 0.74f)

            // Central grand dome
            lineTo(w * 0.38f, h * 0.72f)
            cubicTo(w * 0.38f, h * 0.40f, w * 0.47f, h * 0.28f, w * 0.50f, h * 0.20f)
            cubicTo(w * 0.53f, h * 0.28f, w * 0.62f, h * 0.40f, w * 0.62f, h * 0.72f)

            // Right side arch
            lineTo(w * 0.68f, h * 0.74f)
            quadTo(w * 0.73f, h * 0.56f, w * 0.78f, h * 0.74f)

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

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(15, 255, 255, 255) // white at 6%, same as the app
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)

        // Spire finial on the central dome
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(15, 255, 255, 255)
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(w * 0.50f, h * 0.20f, w * 0.50f, h * 0.12f, line)

        return bmp
    }
}
