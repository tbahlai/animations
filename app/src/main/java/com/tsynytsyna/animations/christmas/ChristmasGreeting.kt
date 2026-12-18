package com.tsynytsyna.animations.christmas

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas

/** The lettering stays as bright as the lights: their colours, swept across the words. */
private val GreetingLights = listOf(
    Color(0xFFFF4D5E),
    Color(0xFFFFC23D),
    Color(0xFF4DE38A),
    Color(0xFF4DB8FF),
    Color(0xFFFF7AD9),
    Color(0xFFFF4D5E),
)

/**
 * "Merry Christmas" as a swarm of coloured dots rising from the lights — garland and tree —
 * and settling into the letters before fusing into lettering in the same bright colours, the same
 * way the Thanksgiving greeting does.
 */
internal fun buildChristmasGreeting(
    room: Room,
    density: Density,
    measurer: TextMeasurer
): Greeting {
    val h = room.height
    // Where the garland bulbs hang once the swags have settled, near enough.
    val garlandBulbs = room.bulbs.map { bulb ->
        val chain = bulb.chain
        val u = bulb.index / (chain.count - 1f)
        val sag = (if (chain === room.garlands[2]) 0.11f else 0.08f) * h * sin(PI.toFloat() * u)
        chain.start + (chain.end - chain.start) * u + Offset(0f, sag)
    }
    return buildGreeting(
        width = room.width,
        height = room.height,
        sources = garlandBulbs + room.treeLights.map { it.position },
        scale = room.scale,
        density = density,
        measurer = measurer,
        text = "Merry\nChristmas",
        anchor = 0.36f,
        palette = GreetingLights,
        fontSize = 0.15f,
        lineHeight = 0.17f,
        fontWeight = FontWeight.Bold,
        shadow = Shadow(color = Color.White.copy(alpha = 0.55f), blurRadius = room.width * 0.035f),
    )
}

/** How long the greeting takes to fly up from the lights and settle into lettering. */
internal const val GREETING_SECONDS = 2.6f

/** Text is rasterised at half size for sampling — plenty of detail, a quarter of the pixels. */
private const val RASTER_SCALE = 0.5f

/** Sampling stride over the raster, in raster px. Smaller = denser swarm, more to draw. */
private const val SAMPLE_STEP = 3

/** Radius every dot settles at, in screen px — just under half the 6px spacing of the stride. */
private const val REST_RADIUS = 2.9f

/** Point in the reveal where the settled dots start dissolving into solid lettering. */
private const val FUSE_START = 0.85f

/** One dot, flying from a light at [startX], [startY] to its pixel of a letter at [x], [y]. */
internal class GreetingDot(
    val x: Float,
    val y: Float,
    val startX: Float,
    val startY: Float,
    val delay: Float,
    val color: Color,
    val radius: Float,
    /** Sideways bulge at the peak of the flight, so the swarm avoids straight lines. */
    val bulge: Float,
)

internal class Greeting(
    val dots: List<GreetingDot>,
    val letters: TextLayoutResult,
    val lettersTopLeft: Offset,
)

/**
 * Builds the swarm for a canvas of [width] x [height]. Each dot is born at a random point of
 * [sources] — the garland bulbs and tree lights — and [scale] sizes them to the screen.
 */
internal fun buildGreeting(
    width: Float,
    height: Float,
    sources: List<Offset>,
    scale: Float,
    density: Density,
    measurer: TextMeasurer,
    text: String,
    /** Fraction of the height the text is centred on. */
    anchor: Float,
    /** Colours of the lettering and the dots, swept left to right. */
    palette: List<Color>,
    /** Font size and line height, as fractions of the width. */
    fontSize: Float,
    lineHeight: Float,
    fontWeight: FontWeight,
    /** A glow behind the finished lettering. */
    shadow: Shadow?,
): Greeting {
    val rasterWidth = (width * RASTER_SCALE).toInt().coerceAtLeast(1)
    val rasterHeight = (height * RASTER_SCALE).toInt().coerceAtLeast(1)
    val random = Random(1126)

    // Every dimension of the layout is a fraction of its width, so the half-size raster used for
    // sampling and the full-size letters drawn at the end land on exactly the same pixels.
    fun layout(layoutWidth: Float, brush: Brush, glow: Shadow? = null) = measurer.measure(
        text = text,
        style = TextStyle(
            fontSize = with(density) { (layoutWidth * fontSize).toSp() },
            lineHeight = with(density) { (layoutWidth * lineHeight).toSp() },
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            fontWeight = fontWeight,
            brush = brush,
            textAlign = TextAlign.Center,
            shadow = glow,
        ),
        constraints = Constraints.fixedWidth(layoutWidth.toInt()),
        density = density,
        layoutDirection = LayoutDirection.Ltr,
    )

    val rasterLayout = layout(rasterWidth.toFloat(), SolidColor(Color.White))
    val rasterTop = rasterHeight * anchor - rasterLayout.size.height / 2f
    val pixels = rasterize(rasterWidth, rasterHeight, density) {
        drawText(rasterLayout, topLeft = Offset(0f, rasterTop))
    }

    val letters = layout(
        layoutWidth = width,
        brush = Brush.linearGradient(palette, start = Offset.Zero, end = Offset(width, 0f)),
        glow = shadow,
    )

    val dots = buildList {
        // Only the band the text occupies is worth scanning; the rest of the raster is empty.
        forEachOpaquePixel(
            pixels = pixels,
            width = rasterWidth,
            fromY = rasterTop.toInt().coerceAtLeast(0),
            toY = (rasterTop + rasterLayout.size.height).toInt().coerceAtMost(rasterHeight),
        ) { rasterX, rasterY ->
            val x = rasterX / RASTER_SCALE
            val source = sources[random.nextInt(sources.size)]
            add(
                GreetingDot(
                    x = x,
                    y = rasterY / RASTER_SCALE,
                    startX = source.x + (random.nextFloat() - 0.5f) * 30f * scale,
                    startY = source.y + (random.nextFloat() - 0.5f) * 30f * scale,
                    delay = (x / width).coerceIn(0f, 1f) * 0.4f + random.nextFloat() * 0.18f,
                    color = colorAt(palette, x / width),
                    radius = (1.1f + random.nextFloat() * 1.1f) * scale,
                    bulge = (random.nextFloat() - 0.5f) * 90f * scale,
                )
            )
        }
    }

    return Greeting(
        dots = dots,
        letters = letters,
        lettersTopLeft = Offset(0f, height * anchor - letters.size.height / 2f),
    )
}

/** Draws the greeting at [progress], 0 = still on the lights, 1 = solid lettering. */
internal fun DrawScope.drawGreeting(greeting: Greeting, progress: Float) {
    if (progress <= 0f) return

    val fuse = ((progress - FUSE_START) / (1f - FUSE_START)).coerceIn(0f, 1f)

    // Past the crossfade the dots are fully transparent — thousands of invisible circles.
    if (fuse >= 1f) {
        drawText(greeting.letters, topLeft = greeting.lettersTopLeft)
        return
    }

    greeting.dots.forEach { dot ->
        val dotProgress = ((progress - dot.delay) / (1f - dot.delay)).coerceIn(0f, 1f)
        if (dotProgress <= 0f) return@forEach

        val flight = EaseOutCubic.transform(dotProgress)
        val center = Offset(
            dot.startX + (dot.x - dot.startX) * flight + sin(PI.toFloat() * flight) * dot.bulge,
            dot.startY + (dot.y - dot.startY) * flight,
        )

        // The halo belongs to the flight only: at rest its variation reads as speckle.
        val halo = 0.22f * flight * (1f - flight)
        if (halo > 0.01f) {
            drawCircle(
                color = dot.color.copy(alpha = halo),
                radius = dot.radius * 3.4f,
                center = center,
                blendMode = BlendMode.Plus,
            )
        }

        drawCircle(
            color = dot.color.copy(alpha = (0.55f + 0.45f * flight) * (1f - fuse)),
            radius = dot.radius + (REST_RADIUS - dot.radius) * flight,
            center = center,
        )
    }

    if (fuse > 0f) {
        drawText(
            textLayoutResult = greeting.letters,
            topLeft = greeting.lettersTopLeft,
            alpha = fuse,
        )
    }
}

private fun rasterize(
    width: Int,
    height: Int,
    density: Density,
    block: DrawScope.() -> Unit,
): PixelMap {
    val bitmap = ImageBitmap(width, height)
    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = GraphicsCanvas(bitmap),
        size = Size(width.toFloat(), height.toFloat()),
        block = block,
    )
    return bitmap.toPixelMap()
}

private inline fun forEachOpaquePixel(
    pixels: PixelMap,
    width: Int,
    fromY: Int,
    toY: Int,
    onPixel: (x: Float, y: Float) -> Unit,
) {
    var y = fromY
    while (y < toY) {
        var x = 0
        while (x < width) {
            if (pixels[x, y].alpha > 0.55f) onPixel(x.toFloat(), y.toFloat())
            x += SAMPLE_STEP
        }
        y += SAMPLE_STEP
    }
}

/** Samples [palette] as a continuous left-to-right ramp. */
private fun colorAt(palette: List<Color>, position: Float): Color {
    val ramp = position.coerceIn(0f, 1f) * (palette.size - 1)
    val index = ramp.toInt().coerceAtMost(palette.size - 2)
    val fraction = ramp - index
    val from = palette[index]
    val to = palette[index + 1]
    return Color(
        from.red + (to.red - from.red) * fraction,
        from.green + (to.green - from.green) * fraction,
        from.blue + (to.blue - from.blue) * fraction,
    )
}
