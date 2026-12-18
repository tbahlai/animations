package com.tsynytsyna.animations.frost_glass

import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.createBitmap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Ice ferns: branching crystals growing in from random seeds.
internal fun paintFrost(size: IntSize, density: Float, tint: Color): ImageBitmap {
    val width = size.width.coerceAtLeast(1)
    val height = size.height.coerceAtLeast(1)
    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    canvas.drawColor(tint.toArgb())

    val unit = density * 0.38f
    val areaDp = width * height / (density * density)
    val random = Random(1205)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = android.graphics.Color.WHITE
    }

    fun fern(x: Float, y: Float, angle: Float, length: Float, depth: Int) {
        if (depth == 0 || length < 6f * unit) return
        val steps = 6
        var px = x
        var py = y
        var a = angle
        for (k in 1..steps) {
            a += (random.nextFloat() - 0.5f) * 0.25f
            val nx = px + cos(a) * length / steps
            val ny = py + sin(a) * length / steps
            paint.strokeWidth = (depth * 1.1f + 0.6f) * unit
            paint.alpha = (90 + depth * 35).coerceAtMost(255)
            canvas.drawLine(px, py, nx, ny, paint)
            if (k >= 2) {
                val branch = length * (0.45f - k * 0.04f)
                fern(nx, ny, a + 1.05f, branch, depth - 1)
                fern(nx, ny, a - 1.05f, branch, depth - 1)
            }
            px = nx
            py = ny
        }
    }

    repeat((areaDp / 5300f).toInt().coerceAtLeast(6)) {
        fern(
            x = random.nextFloat() * width,
            y = random.nextFloat() * height,
            angle = random.nextFloat() * 2f * PI.toFloat(),
            length = (120f + random.nextFloat() * 260f) * unit,
            depth = 3,
        )
    }
    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    repeat((areaDp / 150f).toInt()) {
        dot.alpha = 60 + random.nextInt(140)
        canvas.drawCircle(
            random.nextFloat() * width,
            random.nextFloat() * height,
            (0.8f + random.nextFloat() * 1.6f) * unit,
            dot
        )
    }
    return bitmap.asImageBitmap()
}
