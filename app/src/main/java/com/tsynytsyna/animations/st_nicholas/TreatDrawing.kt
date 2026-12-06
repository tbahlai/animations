package com.tsynytsyna.animations.st_nicholas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawTreat(geometry: SillGeometry, t: Treat) {
    val s = geometry.scale
    val r = t.radius
    val centre = Offset(t.x, t.y)

    val height = (geometry.sillY - (t.y + r)).coerceAtLeast(0f)
    val shadow = (1f - height / (300f * s)).coerceIn(0f, 1f)
    if (shadow > 0f) {
        drawOval(
            Color.Black.copy(alpha = 0.25f * shadow),
            topLeft = Offset(t.x - r * 0.9f, geometry.sillY - 6f * s),
            size = Size(r * 1.8f, 12f * s)
        )
    }

    val grow = t.emerge
    withTransform({
        rotate(t.angle, pivot = centre)
        scale(grow, grow, pivot = centre)
    }) {
        when (t.kind) {
            TreatKind.Candy -> drawCandy(centre, r * 2.1f)
            TreatKind.Lollipop -> {
                drawLine(
                    Color(0xFFF4E3C3),
                    centre,
                    centre + Offset(0f, r * 1.4f),
                    r * 0.18f,
                    StrokeCap.Round
                )
                drawLollipop(centre, r * 0.85f, 0f)
            }

            TreatKind.Mandarin -> drawMandarin(centre, r)
            TreatKind.Coin -> drawCoin(centre, r)
            TreatKind.Gingerbread -> drawGingerbreadNicholas(centre, r * 1.25f)
            TreatKind.GiftBox -> drawGiftBox(
                centre,
                r * 1.4f,
                BoxColors[t.variant % BoxColors.size]
            )

            TreatKind.CandyCane -> drawCandyCane(centre, r)
            TreatKind.StarCookie -> drawStarCookie(centre, r)
            TreatKind.Bell -> drawBell(centre, r)
            TreatKind.Stocking -> drawStocking(centre, r)
        }
    }
}

internal fun DrawScope.drawSparkle(centre: Offset, radius: Float, color: Color) {
    val star = Path().apply {
        for (k in 0 until 8) {
            val r = if (k % 2 == 0) radius else radius * 0.32f
            val a = k * PI.toFloat() / 4f
            val p = centre + Offset(sin(a), -cos(a)) * r
            if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(star, color)
}

internal fun DrawScope.drawLollipop(centre: Offset, radius: Float, degrees: Float) {
    rotate(degrees, pivot = centre) {
        drawCircle(Color(0xFFFF7AB6), radius = radius, center = centre)
        val swirl = Path()
        for (k in 0..40) {
            val a = k * 0.45f
            val p = centre + Offset(cos(a), sin(a)) * (radius * k / 40f)
            if (k == 0) swirl.moveTo(p.x, p.y) else swirl.lineTo(p.x, p.y)
        }
        drawPath(swirl, Color.White, style = Stroke(radius * 0.16f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCoin(centre: Offset, r: Float) {
    drawCircle(CoinDark, radius = r, center = centre)
    drawCircle(CoinGold, radius = r * 0.86f, center = centre)
    drawSparkle(centre, r * 0.55f, CoinDark)
}

private fun DrawScope.drawCandyCane(centre: Offset, r: Float) {
    val cane = Path().apply {
        moveTo(centre.x - r * 0.15f, centre.y + r * 0.9f)
        lineTo(centre.x - r * 0.15f, centre.y - r * 0.3f)
        quadraticTo(
            centre.x - r * 0.15f,
            centre.y - r * 0.9f,
            centre.x + r * 0.3f,
            centre.y - r * 0.9f
        )
        quadraticTo(
            centre.x + r * 0.65f,
            centre.y - r * 0.9f,
            centre.x + r * 0.65f,
            centre.y - r * 0.45f
        )
    }
    drawPath(cane, Color.White, style = Stroke(r * 0.3f, cap = StrokeCap.Round))
    drawPath(
        cane,
        CandyRed,
        style = Stroke(
            r * 0.3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.22f, r * 0.22f))
        )
    )
}

// A gingerbread St. Nicholas: a mitre, a face, a beard and a robe, all in white icing.
private fun DrawScope.drawGingerbreadNicholas(centre: Offset, unit: Float) {
    withTransform({
        translate(centre.x, centre.y)
        scale(unit, unit, pivot = Offset.Zero)
    }) {
        val body = Path().apply {
            moveTo(-0.28f, -0.42f)
            quadraticTo(-0.25f, -0.75f, 0f, -0.82f)
            quadraticTo(0.25f, -0.75f, 0.28f, -0.42f)
            cubicTo(0.45f, -0.2f, 0.5f, 0.4f, 0.45f, 0.62f)
            quadraticTo(0f, 0.74f, -0.45f, 0.62f)
            cubicTo(-0.5f, 0.4f, -0.45f, -0.2f, -0.28f, -0.42f)
            close()
        }
        drawPath(body, Color.Black.copy(alpha = 0.2f), style = Stroke(0.06f))
        drawPath(
            body,
            Brush.radialGradient(
                listOf(GingerLight, GingerDark),
                center = Offset(-0.1f, -0.2f),
                radius = 0.9f
            )
        )

        val icing = Stroke(0.028f, cap = StrokeCap.Round)
        withTransform({ scale(0.86f, 0.9f, pivot = Offset(0f, -0.04f)) }) {
            drawPath(body, Icing, style = icing)
        }
        val band = Path().apply {
            moveTo(-0.25f, -0.44f)
            quadraticTo(0f, -0.38f, 0.25f, -0.44f)
        }
        drawPath(band, Icing, style = icing)
        drawLine(Icing, Offset(0f, -0.68f), Offset(0f, -0.5f), 0.028f, StrokeCap.Round)
        drawLine(Icing, Offset(-0.07f, -0.6f), Offset(0.07f, -0.6f), 0.028f, StrokeCap.Round)

        drawCircle(Icing, radius = 0.025f, center = Offset(-0.07f, -0.27f))
        drawCircle(Icing, radius = 0.025f, center = Offset(0.07f, -0.27f))
        drawCircle(SugarRed, radius = 0.03f, center = Offset(0f, -0.2f))
        val beard = Path().apply {
            moveTo(-0.18f, -0.2f)
            for (k in 0..5) {
                val x = -0.18f + k * 0.072f
                quadraticTo(
                    x + 0.036f, 0.02f + 0.04f * sin(k.toFloat()),
                    x + 0.072f, -0.16f + 0.08f * (1f - abs(k - 2.5f) / 2.5f),
                )
            }
        }
        drawPath(beard, Icing, style = icing)

        drawLine(Icing, Offset(0f, 0.12f), Offset(0f, 0.58f), 0.028f, StrokeCap.Round)
        listOf(0.22f, 0.36f, 0.5f).forEach {
            drawCircle(SugarRed, radius = 0.032f, center = Offset(0.1f, it))
        }
    }
}

private fun DrawScope.drawMandarin(centre: Offset, radius: Float) {
    drawCircle(
        Color.Black.copy(alpha = 0.18f),
        radius = radius * 1.04f,
        center = centre + Offset(radius * 0.08f, radius * 0.12f)
    )
    drawCircle(
        Brush.radialGradient(
            listOf(MandarinLight, MandarinDark),
            center = centre - Offset(radius * 0.35f, radius * 0.35f),
            radius = radius * 1.4f,
        ),
        radius = radius,
        center = centre,
    )
    for (k in 0 until 14) {
        val a = k * 2.4f
        val r = radius * (0.25f + 0.6f * ((k * 37) % 10) / 10f)
        drawCircle(
            MandarinDark.copy(alpha = 0.5f),
            radius = radius * 0.03f,
            center = centre + Offset(cos(a), sin(a)) * r
        )
    }
    val stem = centre + Offset(radius * 0.1f, -radius * 0.9f)
    rotate(-35f, pivot = stem) {
        drawOval(
            MandarinLeaf,
            topLeft = stem - Offset(0f, radius * 0.18f),
            size = Size(radius * 0.8f, radius * 0.36f)
        )
    }
    drawCircle(Color(0xFF6B4A2B), radius = radius * 0.08f, center = stem)
}

// A wrapped sweet: a striped body with twisted ends.
private fun DrawScope.drawCandy(centre: Offset, unit: Float) {
    withTransform({
        translate(centre.x, centre.y)
        scale(unit, unit, pivot = Offset.Zero)
    }) {
        listOf(-1f, 1f).forEach { side ->
            val end = Path().apply {
                moveTo(side * 0.24f, 0f)
                lineTo(side * 0.44f, -0.13f)
                quadraticTo(side * 0.4f, 0f, side * 0.44f, 0.13f)
                close()
            }
            drawPath(end, CandyRed.copy(alpha = 0.85f))
        }
        val body = Path().apply {
            addRoundRect(
                RoundRect(
                    -0.26f,
                    -0.11f,
                    0.26f,
                    0.11f,
                    CornerRadius(0.1f)
                )
            )
        }
        drawPath(body, Color.White)
        clipPath(body) {
            for (k in -4..4) {
                drawLine(
                    CandyRed,
                    Offset(k * 0.08f - 0.1f, -0.15f),
                    Offset(k * 0.08f + 0.1f, 0.15f),
                    0.035f
                )
            }
        }
        drawPath(body, Color.Black.copy(alpha = 0.15f), style = Stroke(0.012f))
    }
}

private fun DrawScope.drawGiftBox(centre: Offset, side: Float, color: Color) {
    withTransform({
        translate(centre.x, centre.y)
        scale(side, side, pivot = Offset.Zero)
    }) {
        drawRect(
            Color.Black.copy(alpha = 0.2f),
            topLeft = Offset(-0.47f, -0.45f),
            size = Size(1f, 1f)
        )
        drawRect(
            Brush.linearGradient(
                listOf(color, lerp(color, Color.Black, 0.3f)),
                start = Offset(-0.5f, -0.5f),
                end = Offset(0.5f, 0.5f)
            ),
            topLeft = Offset(-0.5f, -0.5f),
            size = Size(1f, 1f),
        )
        drawRect(Ribbon, topLeft = Offset(-0.07f, -0.5f), size = Size(0.14f, 1f))
        drawRect(Ribbon, topLeft = Offset(-0.5f, -0.07f), size = Size(1f, 0.14f))
        listOf(-1f, 1f).forEach { s ->
            rotate(s * 30f, pivot = Offset.Zero) {
                drawOval(
                    Ribbon,
                    topLeft = Offset(if (s < 0) -0.34f else 0.02f, -0.12f),
                    size = Size(0.32f, 0.2f),
                    style = Stroke(0.07f)
                )
            }
        }
        drawCircle(Ribbon, radius = 0.08f, center = Offset.Zero)
    }
}

// A star-shaped butter cookie, iced round the edge and sprinkled with sugar.
private fun DrawScope.drawStarCookie(centre: Offset, r: Float) {
    val star = Path().apply {
        for (k in 0 until 10) {
            val radius = if (k % 2 == 0) r else r * 0.5f
            val a = k * PI.toFloat() / 5f
            val p = centre + Offset(sin(a), -cos(a)) * radius
            if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(star, Color.Black.copy(alpha = 0.18f), style = Stroke(r * 0.1f))
    drawPath(star, CookieDough)
    withTransform({ scale(0.78f, 0.78f, pivot = centre) }) {
        drawPath(star, Icing, style = Stroke(r * 0.07f, cap = StrokeCap.Round))
    }
    listOf(Offset(-0.15f, -0.1f), Offset(0.18f, 0.05f), Offset(0f, 0.2f)).forEachIndexed { i, o ->
        drawCircle(
            if (i == 1) SugarRed else Color(0xFF4DB8FF),
            radius = r * 0.06f,
            center = centre + o * r
        )
    }
}

private fun DrawScope.drawBell(centre: Offset, r: Float) {
    val (x, y) = centre
    val bell = Path().apply {
        moveTo(x - r * 0.15f, y - r * 0.75f)
        cubicTo(
            x - r * 0.65f,
            y - r * 0.65f,
            x - r * 0.55f,
            y + r * 0.2f,
            x - r * 0.85f,
            y + r * 0.55f
        )
        lineTo(x + r * 0.85f, y + r * 0.55f)
        cubicTo(
            x + r * 0.55f,
            y + r * 0.2f,
            x + r * 0.65f,
            y - r * 0.65f,
            x + r * 0.15f,
            y - r * 0.75f
        )
        close()
    }
    drawPath(
        bell,
        Brush.linearGradient(
            listOf(Color(0xFFFFE9A6), BellGold, Color(0xFFB8862A)),
            start = centre - Offset(r, r),
            end = centre + Offset(r, r)
        )
    )
    drawCircle(Color(0xFFB8862A), radius = r * 0.16f, center = centre + Offset(0f, r * 0.62f))
    listOf(-1f, 1f).forEach { side ->
        drawOval(
            SugarRed,
            topLeft = centre + Offset(if (side < 0) -r * 0.5f else 0f, -r * 0.98f),
            size = Size(r * 0.5f, r * 0.3f)
        )
    }
    drawCircle(SugarRed, radius = r * 0.1f, center = centre + Offset(0f, -r * 0.83f))
}

// A tiny red stocking with a white cuff: a boot within the boot.
private fun DrawScope.drawStocking(centre: Offset, r: Float) {
    val (x, y) = centre
    val sock = Path().apply {
        moveTo(x - r * 0.35f, y - r * 0.8f)
        lineTo(x - r * 0.35f, y + r * 0.35f)
        quadraticTo(x - r * 0.35f, y + r * 0.75f, x + r * 0.1f, y + r * 0.75f)
        lineTo(x + r * 0.55f, y + r * 0.75f)
        quadraticTo(x + r * 0.85f, y + r * 0.6f, x + r * 0.6f, y + r * 0.35f)
        lineTo(x + r * 0.3f, y + r * 0.2f)
        lineTo(x + r * 0.3f, y - r * 0.8f)
        close()
    }
    drawPath(
        sock,
        Brush.horizontalGradient(
            listOf(BootRed, BootRedDark),
            startX = x - r * 0.4f,
            endX = x + r * 0.8f
        )
    )
    drawRoundRect(
        Fur,
        topLeft = centre + Offset(-r * 0.45f, -r * 0.95f),
        size = Size(r * 0.85f, r * 0.32f),
        cornerRadius = CornerRadius(r * 0.14f)
    )
}
