package com.tsynytsyna.animations.frost_glass.demo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas

internal val SkyTop = Color(0xFF0B1533)
private val SkyBottom = Color(0xFF2C4478)
private val HillFar = Color(0xFFB9C9E6)
private val HillNear = Color(0xFFE6EEF9)
private val Pine = Color(0xFF16302A)
internal val Snow = Color(0xFFF5F9FF)
private val WarmWindow = Color(0xFFFFC46B)
private val Cottage = Color(0xFF5A3A2E)
private val DarkWindow = Color(0xFF231A26)
private val SleighRed = Color(0xFFD7263D)
private val SleighGold = Color(0xFFFFD27A)
private val Sack = Color(0xFFB08A5A)
private val Reindeer = Color(0xFF9A6A45)
private val Antler = Color(0xFFE2C79C)
private val SnowmanShade = Color(0xFFC9D8EE)
private val Coal = Color(0xFF1B1B22)
private val Carrot = Color(0xFFFF8A2B)
private val Scarf = Color(0xFFD7263D)
private val Moon = Color(0xFFFFF6DA)
private val FrameColor = Color(0xFFEDE6DA)
private val FrameShade = Color(0xFFBDB3A3)

internal fun paint(width: Float, height: Float, block: DrawScope.() -> Unit): ImageBitmap {
    val image = ImageBitmap(width.toInt().coerceAtLeast(1), height.toInt().coerceAtLeast(1))
    CanvasDrawScope().draw(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = GraphicsCanvas(image),
        size = Size(width, height),
        block = block,
    )
    return image
}

internal fun DrawScope.drawLandscape(scene: WindowScene) {
    val w = size.width
    val h = size.height
    val s = scene.scale
    val random = Random(31)

    drawRect(Brush.verticalGradient(listOf(SkyTop, SkyBottom), endY = h * 0.75f))
    repeat(120) {
        val p = Offset(random.nextFloat() * w, random.nextFloat() * h * 0.6f)
        drawCircle(
            Color.White.copy(alpha = 0.3f + random.nextFloat() * 0.6f),
            radius = (1f + random.nextFloat() * 2.5f) * s,
            center = p
        )
    }
    val moon = Offset(w * 0.78f, h * 0.15f)
    drawCircle(
        Brush.radialGradient(
            listOf(Moon.copy(alpha = 0.35f), Color.Transparent),
            center = moon,
            radius = 220f * s
        ), radius = 220f * s, center = moon
    )
    drawCircle(Moon, radius = 70f * s, center = moon)

    // Hills, far and near.
    fun hill(baseY: Float, amplitude: Float, phase: Float, color: Color) {
        val path = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w) {
                lineTo(
                    x = x,
                    y = baseY + sin(x / w * 3.1f + phase) * amplitude + sin(x / w * 7.3f + phase * 2f) * amplitude * 0.3f
                )
                x += w / 60f
            }
            lineTo(w, h)
            close()
        }
        drawPath(path, color)
    }
    hill(h * 0.62f, 60f * s, 0.6f, HillFar)

    // Pines along the far ridge.
    repeat(16) {
        val x = random.nextFloat() * w
        val base = h * 0.63f + sin(x / w * 3.1f + 0.6f) * 60f * s + 10f * s
        drawPine(Offset(x, base), (90f + random.nextFloat() * 90f) * s)
    }

    // A cottage with a warm window.
    val cottage = Offset(w * 0.3f, h * 0.72f)
    val cw = 220f * s
    val ch = 150f * s
    drawRect(Cottage, topLeft = cottage - Offset(cw / 2f, ch), size = Size(cw, ch))
    val roof = Path().apply {
        moveTo(cottage.x - cw * 0.65f, cottage.y - ch)
        lineTo(cottage.x, cottage.y - ch - 120f * s)
        lineTo(cottage.x + cw * 0.65f, cottage.y - ch)
        close()
    }
    val chimney = scene.chimneyTop
    drawRect(
        Cottage,
        topLeft = Offset(chimney.x - 18f * s, chimney.y),
        size = Size(36f * s, 110f * s)
    )
    drawRect(
        Snow,
        topLeft = Offset(chimney.x - 22f * s, chimney.y - 8f * s),
        size = Size(44f * s, 14f * s)
    )
    drawPath(roof, Snow)
    // The window is dark until someone looks in: see drawCottageLight.
    val window = scene.cottageWindow
    drawRect(DarkWindow, topLeft = window.topLeft, size = window.size)

    hill(h * 0.74f, 40f * s, 2.2f, HillNear)
    repeat(5) {
        val x = w * (0.55f + it * 0.1f) + random.nextFloat() * 30f * s
        val base = h * 0.75f + sin(x / w * 3.1f + 2.2f) * 40f * s + 20f * s
        drawPine(Offset(x, base), (160f + random.nextFloat() * 120f) * s)
    }
}

/** A snow-laden pine: stacked tiers, each with a cap of snow. */
private fun DrawScope.drawPine(base: Offset, height: Float) {
    val tiers = 4
    for (k in 0 until tiers) {
        val top = base.y - height * (0.35f + k * 0.2f)
        val bottom = base.y - height * (k * 0.2f)
        val half = height * (0.32f - k * 0.06f)
        val tier = Path().apply {
            moveTo(base.x, top)
            lineTo(base.x + half, bottom)
            lineTo(base.x - half, bottom)
            close()
        }
        drawPath(tier, Pine)
        val cap = Path().apply {
            moveTo(base.x, top)
            lineTo(base.x + half * 0.45f, top + (bottom - top) * 0.45f)
            quadraticTo(
                base.x,
                top + (bottom - top) * 0.6f,
                base.x - half * 0.45f,
                top + (bottom - top) * 0.45f
            )
            close()
        }
        drawPath(cap, Snow)
    }
}

/** A painted wooden frame and sash, with snow banked in the bottom corners of each pane. */
internal fun DrawScope.drawWindowFrame(scene: WindowScene) {
    val f = scene.frame
    val s = scene.scale
    val w = size.width
    val h = size.height
    val sash = scene.sashY

    // Snow drifts on the sills, inside the glass.
    listOf(sash, h - f).forEach { sill ->
        val drift = Path().apply {
            moveTo(f, sill)
            quadraticTo(f, sill - 70f * s, f + 140f * s, sill - 40f * s)
            quadraticTo(w * 0.5f, sill - 10f * s, w - f - 160f * s, sill - 35f * s)
            quadraticTo(w - f, sill - 80f * s, w - f, sill)
            close()
        }
        drawPath(drift, Snow)
    }

    val wood = Brush.linearGradient(
        listOf(FrameColor, FrameShade),
        start = Offset.Zero,
        end = Offset(w, h)
    )
    drawRect(wood, topLeft = Offset.Zero, size = Size(w, f))
    drawRect(wood, topLeft = Offset(0f, h - f), size = Size(w, f))
    drawRect(wood, topLeft = Offset.Zero, size = Size(f, h))
    drawRect(wood, topLeft = Offset(w - f, 0f), size = Size(f, h))
    drawRect(wood, topLeft = Offset(0f, sash - f * 0.6f), size = Size(w, f * 1.2f))
    // A soft inner shadow where the glass meets the frame.
    val shade = Color.Black.copy(alpha = 0.18f)
    drawRect(shade, topLeft = Offset(f, f), size = Size(w - 2f * f, 6f * s))
    drawRect(shade, topLeft = Offset(f, sash + f * 0.6f), size = Size(w - 2f * f, 6f * s))
    drawRect(shade, topLeft = Offset(f, f), size = Size(6f * s, h - 2f * f))
}

/** The cottage window warming up, with a flicker as the lamp catches, and smoke from the chimney. */
internal fun DrawScope.drawCottageLight(scene: WindowScene) {
    val s = scene.scale
    val light = scene.cottageLight
    scene.smoke.forEach {
        val k = it.age / 4f
        val radius = (16f + 50f * k) * s
        drawCircle(
            color = Color(0xFFB8C4DA).copy(
                alpha = 0.45f * (1f - k) * (it.age / 0.3f).coerceAtMost(
                    1f
                )
            ),
            radius = radius,
            center = Offset(it.x, it.y)
        )
    }
    if (light <= 0f) return
    val flicker = if (light < 1f) {
        (0.6f + 0.4f * sin(scene.time * 40f)) * light
    } else {
        0.95f + 0.05f * sin(scene.time * 6f)
    }
    val window = scene.cottageWindow
    drawCircle(
        Brush.radialGradient(
            listOf(WarmWindow.copy(alpha = 0.55f * flicker), Color.Transparent),
            center = window.center,
            radius = 170f * s
        ),
        radius = 170f * s,
        center = window.center,
    )
    drawRect(WarmWindow.copy(alpha = flicker), topLeft = window.topLeft, size = window.size)
    drawLine(
        color = Cottage,
        start = Offset(window.center.x, window.top),
        end = Offset(window.center.x, window.bottom),
        strokeWidth = 5f * s
    )
    drawLine(
        color = Cottage,
        start = Offset(window.left, window.center.y),
        end = Offset(window.right, window.center.y),
        strokeWidth = 5f * s
    )
}

internal fun DrawScope.drawFallingStar(scene: WindowScene) {
    val t = scene.starTime
    if (t < 0f) return
    val s = scene.scale
    val k = t / STAR_SECONDS
    val direction = Offset(1f, 0.45f)
    val head = scene.starFrom + direction * (k * 520f * s)
    val tail = head - direction * (220f * s * (1f - k * 0.5f))
    val fade = sin(PI.toFloat() * k)
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.9f * fade)),
            start = tail,
            end = head
        ),
        start = tail,
        end = head,
        strokeWidth = 4f * s,
        cap = androidx.compose.ui.graphics.StrokeCap.Round,
    )
    drawCircle(Color.White.copy(alpha = fade), radius = 5f * s, center = head)
    drawCircle(Color.White.copy(alpha = 0.3f * fade), radius = 16f * s, center = head)
}

/**
 * The sleigh: two reindeer at a gallop and a laden sleigh behind, a dark silhouette crossing in
 * front of the moon on a gentle arc, with a trail of gold glitter.
 */
internal fun DrawScope.drawSleigh(scene: WindowScene) {
    val t = scene.sleighTime
    if (t < 0f) return
    val s = scene.scale
    val w = size.width
    val k = t / SLEIGH_SECONDS

    // Right to left across the sky, rising slightly, so it passes in front of the moon.
    fun pathAt(u: Float) = Offset(
        w * (1.25f - 1.6f * u),
        scene.moon.y + 70f * s - sin(PI.toFloat() * u) * 90f * s + (u - 0.3f) * 60f * s,
    )

    val lead = pathAt(k)

    // Glitter trail behind the sleigh.
    for (i in 1..28) {
        val u = k - i * 0.006f
        if (u < 0f) break
        val p = pathAt(u) + Offset(300f * s, 30f * s) + Offset(
            sin(i * 2.1f) * 10f * s,
            kotlin.math.cos(i * 1.7f) * 10f * s
        )
        val a = (1f - i / 28f) * (0.5f + 0.5f * sin(scene.time * 20f + i))
        drawCircle(
            Color(0xFFFFE08A).copy(alpha = a),
            radius = (2f + 3f * (1f - i / 28f)) * s,
            center = p
        )
    }

    val gallop = sin(scene.time * 14f)
    // Two reindeer in line, then the sleigh.
    listOf(0f, 120f).forEach { offset ->
        val deer = lead + Offset(offset * s, gallop * 4f * s)
        drawOval(Reindeer, topLeft = deer - Offset(40f * s, 16f * s), size = Size(80f * s, 32f * s))
        // Neck and head, facing the way it flies.
        drawLine(
            color = Reindeer,
            start = deer + Offset(-30f * s, -6f * s),
            end = deer + Offset(-52f * s, -34f * s),
            strokeWidth = 12f * s,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawOval(
            color = Reindeer,
            topLeft = deer + Offset(-74f * s, -46f * s),
            size = Size(30f * s, 16f * s)
        )
        // Antlers.
        drawLine(
            color = Antler,
            start = deer + Offset(-54f * s, -44f * s),
            end = deer + Offset(-46f * s, -70f * s),
            strokeWidth = 4f * s
        )
        drawLine(
            color = Antler,
            start = deer + Offset(-48f * s, -60f * s),
            end = deer + Offset(-34f * s, -66f * s),
            strokeWidth = 4f * s
        )
        drawLine(
            color = Antler,
            start = deer + Offset(-58f * s, -44f * s),
            end = deer + Offset(-66f * s, -66f * s),
            strokeWidth = 4f * s
        )
        // Legs, scissoring.
        listOf(-24f, 24f).forEach { x ->
            val swing = gallop * 18f * s * (if (x < 0f) 1f else -1f)
            drawLine(
                color = Reindeer,
                start = deer + Offset(x * s, 10f * s),
                end = deer + Offset(x * s + swing, 40f * s),
                strokeWidth = 5f * s
            )
        }
    }
    // Reins.
    drawLine(Antler, lead + Offset(30f * s, 0f), lead + Offset(250f * s, 10f * s), 2f * s)
    // The sleigh, with a curled runner and a sack in the back.
    val sleigh = lead + Offset(280f * s, 10f * s)
    val body = Path().apply {
        moveTo(sleigh.x - 30f * s, sleigh.y - 10f * s)
        lineTo(sleigh.x + 70f * s, sleigh.y - 10f * s)
        lineTo(sleigh.x + 80f * s, sleigh.y - 46f * s)
        lineTo(sleigh.x + 50f * s, sleigh.y - 40f * s)
        lineTo(sleigh.x + 40f * s, sleigh.y - 20f * s)
        lineTo(sleigh.x - 20f * s, sleigh.y - 20f * s)
        quadraticTo(sleigh.x - 40f * s, sleigh.y - 40f * s, sleigh.x - 30f * s, sleigh.y - 10f * s)
        close()
    }
    drawPath(body, SleighRed)
    drawCircle(Sack, radius = 22f * s, center = sleigh + Offset(60f * s, -58f * s))
    drawCircle(SleighRed, radius = 14f * s, center = sleigh + Offset(10f * s, -40f * s))
    val runner = Path().apply {
        moveTo(sleigh.x - 50f * s, sleigh.y - 6f * s)
        quadraticTo(sleigh.x - 60f * s, sleigh.y + 6f * s, sleigh.x - 40f * s, sleigh.y + 6f * s)
        lineTo(sleigh.x + 80f * s, sleigh.y + 6f * s)
    }
    drawPath(runner, SleighGold, style = androidx.compose.ui.graphics.drawscope.Stroke(5f * s))
}

/** The snowman: three balls of snow, a hat, a scarf, coal and a carrot — and a twig arm to wave. */
internal fun DrawScope.drawSnowman(scene: WindowScene) {
    val s = scene.scale
    val u = scene.snowmanSize
    val t = scene.waveTime
    val waving = if (t < 0f) 0f else sin(PI.toFloat() * (t / WAVE_SECONDS).coerceIn(0f, 1f))
    val hop = if (t in 0f..0.5f) sin(PI.toFloat() * t / 0.5f) * 0.25f * u else 0f
    val base = scene.snowman - Offset(0f, hop)

    fun ball(centre: Offset, radius: Float) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, SnowmanShade),
                center = centre - Offset(radius * 0.3f, radius * 0.35f),
                radius = radius * 1.3f
            ),
            radius = radius,
            center = centre,
        )
    }

    val bottom = base - Offset(0f, u * 0.55f)
    val middle = bottom - Offset(0f, u * 0.82f)
    val head = middle - Offset(0f, u * 0.6f)
    drawOval(
        color = Color(0xFF8EA3C4).copy(alpha = 0.5f),
        topLeft = scene.snowman - Offset(u * 0.6f, u * 0.08f),
        size = Size(u * 1.2f, u * 0.16f)
    )

    // Arms: the left one still, the right one waving when he is seen.
    val shoulderL = middle + Offset(-u * 0.38f, -u * 0.08f)
    drawLine(
        color = Cottage,
        start = shoulderL,
        end = shoulderL + Offset(-u * 0.55f, u * 0.12f),
        strokeWidth = 6f * s,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    val shoulderR = middle + Offset(u * 0.38f, -u * 0.08f)
    val armAngle = -0.35f - waving * (0.9f + 0.5f * sin(scene.time * 9f))
    val hand = shoulderR + Offset(cos(armAngle), sin(armAngle)) * (u * 0.6f)
    drawLine(Cottage, shoulderR, hand, 6f * s, androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(
        Cottage,
        shoulderR + (hand - shoulderR) * 0.7f,
        shoulderR + (hand - shoulderR) * 0.7f + Offset(
            cos(armAngle - 0.7f),
            sin(armAngle - 0.7f)
        ) * (u * 0.18f),
        4f * s,
        androidx.compose.ui.graphics.StrokeCap.Round
    )

    ball(bottom, u * 0.55f)
    ball(middle, u * 0.42f)
    ball(head, u * 0.3f)

    // Scarf, its tail fluttering.
    drawRoundRect(
        Scarf,
        topLeft = head + Offset(-u * 0.3f, u * 0.2f),
        size = Size(u * 0.6f, u * 0.13f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(u * 0.06f)
    )
    val flutter = sin(scene.time * 5f) * 0.08f * u
    val tail = Path().apply {
        moveTo(head.x + u * 0.12f, head.y + u * 0.28f)
        lineTo(head.x + u * 0.26f + flutter, head.y + u * 0.62f)
        lineTo(head.x + u * 0.12f + flutter, head.y + u * 0.64f)
        lineTo(head.x + u * 0.02f, head.y + u * 0.3f)
        close()
    }
    drawPath(tail, Scarf)

    // Face.
    drawCircle(Coal, radius = u * 0.035f, center = head + Offset(-u * 0.1f, -u * 0.06f))
    drawCircle(Coal, radius = u * 0.035f, center = head + Offset(u * 0.1f, -u * 0.06f))
    val nose = Path().apply {
        moveTo(head.x - u * 0.02f, head.y + u * 0.01f)
        lineTo(head.x + u * 0.22f, head.y + u * 0.05f)
        lineTo(head.x - u * 0.02f, head.y + u * 0.07f)
        close()
    }
    drawPath(nose, Carrot)
    for (i in -2..2) {
        drawCircle(
            color = Coal,
            radius = u * 0.018f,
            center = head + Offset(i * u * 0.06f, u * 0.14f + abs(i) * -u * 0.02f)
        )
    }
    // Buttons.
    for (i in 0..2) {
        drawCircle(
            Coal,
            radius = u * 0.035f,
            center = middle + Offset(0f, -u * 0.18f + i * u * 0.18f)
        )
    }

    // Top hat, tipped a little.
    rotate(-8f, pivot = head) {
        drawRect(
            color = Coal,
            topLeft = head + Offset(-u * 0.34f, -u * 0.32f),
            size = Size(u * 0.68f, u * 0.06f)
        )
        drawRect(
            color = Coal,
            topLeft = head + Offset(-u * 0.22f, -u * 0.72f),
            size = Size(u * 0.44f, u * 0.42f)
        )
        drawRect(
            color = Scarf,
            topLeft = head + Offset(-u * 0.22f, -u * 0.4f),
            size = Size(u * 0.44f, u * 0.07f)
        )
    }
}

private val SnowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    color = Snow.copy(alpha = 0.85f).toArgb()
    strokeCap = android.graphics.Paint.Cap.ROUND
}

/** Falling snow: one batch of round points per flake size. */
internal fun DrawScope.drawSnow(scene: WindowScene) {
    drawIntoCanvas { canvas ->
        scene.snowPoints.forEachIndexed { size, points ->
            SnowPaint.strokeWidth = SnowflakeRadii[size] * 2f * scene.scale
            canvas.nativeCanvas.drawPoints(points, SnowPaint)
        }
    }
}
