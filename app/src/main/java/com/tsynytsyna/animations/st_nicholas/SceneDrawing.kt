package com.tsynytsyna.animations.st_nicholas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// The night outside: sky, stars, moon, snowy rooftops and falling snow, in a wooden frame.
internal fun DrawScope.drawWindow(geometry: SillGeometry, boot: Boot) {
    val s = geometry.scale
    val glass = geometry.windowRect
    val random = Random(5)
    clipPath(Path().apply { addRect(glass) }) {
        drawRect(
            Brush.verticalGradient(Sky, startY = glass.top, endY = glass.bottom),
            topLeft = glass.topLeft,
            size = glass.size
        )
        repeat(60) {
            val star = Offset(
                glass.left + random.nextFloat() * glass.width,
                glass.top + random.nextFloat() * glass.height * 0.6f
            )
            val twinkle = 0.5f + 0.5f * sin(boot.time * 2f + it)
            drawCircle(
                Color.White.copy(alpha = 0.3f + 0.5f * twinkle * random.nextFloat()),
                radius = (1.5f + random.nextFloat() * 2f) * s,
                center = star
            )
        }
        val moon = Offset(glass.left + glass.width * 0.8f, glass.top + glass.height * 0.14f)
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0x55FFF6DA), Color.Transparent),
                center = moon,
                radius = 180f * s
            ),
            radius = 180f * s,
            center = moon
        )
        drawCircle(Color(0xFFFFF6DA), radius = 55f * s, center = moon)
        drawRooftops(geometry, random)
        boot.snow.forEach { (p, speed) ->
            val y = glass.top + ((p.y * glass.height + boot.time * 60f * s * speed) % glass.height)
            val x = glass.left + p.x * glass.width + sin(boot.time + p.x * 10f) * 10f * s
            drawCircle(
                Color.White.copy(alpha = 0.85f),
                radius = 3f * s * speed,
                center = Offset(x, y)
            )
        }
    }

    val f = 26f * s
    val wood = Brush.verticalGradient(listOf(FrameWoodLight, FrameWood))
    drawRect(
        wood,
        topLeft = Offset(glass.left - f, glass.top - f),
        size = Size(glass.width + 2f * f, f)
    )
    drawRect(wood, topLeft = Offset(glass.left - f, glass.top), size = Size(f, glass.height))
    drawRect(wood, topLeft = Offset(glass.right, glass.top), size = Size(f, glass.height))
    drawRect(
        wood,
        topLeft = Offset(glass.center.x - f / 2f, glass.top),
        size = Size(f, glass.height)
    )
    drawRect(
        wood,
        topLeft = Offset(glass.left, geometry.crossY - f / 2f),
        size = Size(glass.width, f)
    )
}

private fun DrawScope.drawRooftops(geometry: SillGeometry, random: Random) {
    val s = geometry.scale
    val glass = geometry.windowRect
    val base = glass.bottom
    var x = glass.left - 40f * s
    var house = 0
    while (x < glass.right) {
        val w = (150f + random.nextFloat() * 120f) * s
        val h = (120f + random.nextFloat() * 160f) * s
        val eaves = base - h
        val ridge = eaves - w * 0.45f
        drawRect(Rooftops, topLeft = Offset(x, eaves), size = Size(w, h))
        val roof = Path().apply {
            moveTo(x - 10f * s, eaves)
            lineTo(x + w / 2f, ridge)
            lineTo(x + w + 10f * s, eaves)
            close()
        }
        drawPath(roof, Rooftops)
        val snowCap = Path().apply {
            moveTo(x - 10f * s, eaves)
            lineTo(x + w / 2f, ridge)
            lineTo(x + w + 10f * s, eaves)
            lineTo(x + w * 0.8f, eaves + 8f * s)
            lineTo(x + w / 2f, ridge + 22f * s)
            lineTo(x + w * 0.2f, eaves + 8f * s)
            close()
        }
        drawPath(snowCap, RoofSnow)
        if (house % 2 == 0) {
            drawRect(
                LitWindow,
                topLeft = Offset(x + w * 0.35f, base - h * 0.6f),
                size = Size(w * 0.3f, h * 0.25f)
            )
        }
        x += w + 20f * s
        house++
    }
}

internal fun DrawScope.drawSill(geometry: SillGeometry) {
    val s = geometry.scale
    val top = geometry.sillY
    val left = geometry.width * 0.02f
    val width = geometry.width * 0.96f
    drawRect(SillTop, topLeft = Offset(left, top - 6f * s), size = Size(width, 40f * s))
    drawRect(SillFront, topLeft = Offset(left, top + 34f * s), size = Size(width, 46f * s))
    drawRect(
        Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(left, top + 80f * s),
        size = Size(width, 18f * s)
    )
}

// A deep crouch, a stretching leap and a squash on landing.
private fun hopPose(boot: Boot, b: Float): Pair<Float, Float> {
    val t = boot.hopTime
    return when {
        t < 0f -> 0f to 0f
        t < 0.18f -> {
            val k = t / 0.18f
            0f to 0.2f * k * k
        }

        t < 0.48f -> {
            val k = (t - 0.18f) / 0.3f
            val leap = if (boot.bigHop) 0.5f else 0.32f
            val arc = sin(PI.toFloat() * k)
            arc * b * leap to 0.2f * (1f - k * 4f).coerceAtLeast(0f) - 0.14f * arc
        }

        else -> {
            val k = ((t - 0.48f) / (HOP_SECONDS - 0.48f)).coerceIn(0f, 1f)
            0f to 0.1f * sin(PI.toFloat() * k)
        }
    }
}

internal fun DrawScope.drawBoot(geometry: SillGeometry, boot: Boot) {
    val b = geometry.b
    val s = geometry.scale
    val (lift, squash) = hopPose(boot, b)

    val shadowScale = 1f - lift / (b * 0.6f)
    drawOval(
        Color.Black.copy(alpha = 0.3f * shadowScale),
        topLeft = Offset(geometry.bootX - b * 0.5f * shadowScale, geometry.sillY - 10f * s),
        size = Size(b * 1.6f * shadowScale, 24f * s),
    )

    drawFlash(geometry, boot, lift)

    withTransform({
        translate(geometry.bootX, geometry.sillY - lift)
        scale(1f + squash, 1f - squash, pivot = Offset.Zero)
    }) {
        if (boot.inBoot > 0) drawBootTop(b)

        val shape = Path().apply {
            moveTo(-0.34f * b, -1.5f * b)
            lineTo(-0.37f * b, -0.12f * b)
            quadraticTo(-0.37f * b, 0f, -0.25f * b, 0f)
            lineTo(0.82f * b, 0f)
            quadraticTo(1.02f * b, 0f, 1.0f * b, -0.2f * b)
            quadraticTo(0.98f * b, -0.42f * b, 0.68f * b, -0.44f * b)
            quadraticTo(0.36f * b, -0.46f * b, 0.33f * b, -0.62f * b)
            lineTo(0.34f * b, -1.5f * b)
            close()
        }
        drawPath(
            shape,
            Brush.horizontalGradient(
                listOf(BootRed, BootRedDark),
                startX = -0.4f * b,
                endX = 1.0f * b
            )
        )
        clipPath(shape) {
            drawRect(Sole, topLeft = Offset(-0.5f * b, -0.07f * b), size = Size(1.6f * b, 0.1f * b))
            drawRect(
                Color.White.copy(alpha = 0.12f),
                topLeft = Offset(-0.24f * b, -1.5f * b),
                size = Size(0.1f * b, 1.3f * b)
            )
        }

        val flake = Offset(0f, -0.9f * b)
        repeat(6) { k ->
            val a = k * PI.toFloat() / 3f
            drawLine(
                Fur,
                flake,
                flake + Offset(sin(a), -cos(a)) * 0.12f * b,
                0.018f * b,
                StrokeCap.Round
            )
        }

        drawRoundRect(
            FurShade,
            topLeft = Offset(-0.44f * b, -1.66f * b),
            size = Size(0.88f * b, 0.3f * b),
            cornerRadius = CornerRadius(0.15f * b)
        )
        for (k in 0..6) {
            val x = -0.38f * b + k * 0.127f * b
            val y = -1.55f * b + if (k % 2 == 0) -0.02f * b else 0.03f * b
            drawCircle(Fur, radius = 0.1f * b, center = Offset(x, y))
        }
    }
}

// A candy cane and a lollipop poking out above the cuff while the boot is still full.
private fun DrawScope.drawBootTop(b: Float) {
    val cane = Path().apply {
        moveTo(-0.12f * b, -1.5f * b)
        lineTo(-0.12f * b, -2.05f * b)
        quadraticTo(-0.12f * b, -2.25f * b, 0.05f * b, -2.25f * b)
        quadraticTo(0.18f * b, -2.25f * b, 0.18f * b, -2.1f * b)
    }
    drawPath(cane, Color.White, style = Stroke(0.08f * b, cap = StrokeCap.Round))
    drawPath(
        cane,
        CandyRed,
        style = Stroke(
            0.08f * b,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.06f * b, 0.06f * b))
        )
    )
    drawLine(
        Color(0xFFF4E3C3),
        Offset(0.2f * b, -1.5f * b),
        Offset(0.24f * b, -1.95f * b),
        0.03f * b
    )
    drawLollipop(Offset(0.25f * b, -2.02f * b), 0.15f * b, -12f)
}

// Light pouring out of the boot as the treats fly: a glow and a fan of soft rays.
private fun DrawScope.drawFlash(geometry: SillGeometry, boot: Boot, lift: Float) {
    val t = boot.flashTime
    if (t < 0f) return
    val k = t / FLASH_SECONDS
    val power = boot.flashPower
    val intensity = (if (k < 0.15f) k / 0.15f else 1f - (k - 0.15f) / 0.85f) * min(power, 1.3f)
    val b = geometry.b * power
    val origin = geometry.opening - Offset(0f, lift)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFE08A).copy(alpha = 0.7f * intensity), Color.Transparent),
            center = origin,
            radius = b * 1.1f
        ),
        radius = b * 1.1f,
        center = origin,
        blendMode = BlendMode.Plus,
    )
    val length = b * (1.2f + 0.8f * k)
    val rayGlow = Brush.radialGradient(
        listOf(Color(0xFFFFF3C4).copy(alpha = 0.45f * intensity), Color.Transparent),
        center = origin,
        radius = length
    )
    for (i in 0 until 9) {
        val a = -PI.toFloat() / 2f + (i - 4) * 0.22f + sin(t * 3f + i) * 0.03f
        val half = 0.045f
        val ray = Path().apply {
            moveTo(origin.x, origin.y)
            lineTo(origin.x + cos(a - half) * length, origin.y + sin(a - half) * length)
            lineTo(origin.x + cos(a + half) * length, origin.y + sin(a + half) * length)
            close()
        }
        drawPath(ray, rayGlow, blendMode = BlendMode.Plus)
    }
}

internal fun DrawScope.drawGlints(boot: Boot) {
    boot.glints.forEach { g ->
        val k = g.age / g.life
        val alpha = (1f - k).coerceIn(0f, 1f) * (0.6f + 0.4f * sin(g.age * 30f + g.size))
        if (alpha <= 0.02f) return@forEach
        val centre = Offset(g.x, g.y)
        drawCircle(
            g.color.copy(alpha = 0.3f * alpha),
            radius = g.size * 0.9f,
            center = centre,
            blendMode = BlendMode.Plus
        )
        drawSparkle(centre, g.size * (1f - 0.4f * k), g.color.copy(alpha = alpha))
    }
}
