package com.tsynytsyna.animations.christmas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Paints the fir: thirteen whorls of branches from the top down, each branch a drooping curve
 * with needles brushed along both sides, in three layers — dark ones at the back, lighter ones in
 * front — so the tree has depth. Done once; the lights and baubles are drawn over it live.
 */
internal fun paintTree(room: Room): TreeArt {
    val s = room.scale
    val left = 0f
    val top = room.treeTop - 0.04f * room.height
    val right = room.trunkX + room.treeHalfWidth + 40f * s
    val bottom = room.height
    val image = ImageBitmap(
        (right - left).toInt().coerceAtLeast(1),
        (bottom - top).toInt().coerceAtLeast(1)
    )
    val random = Random(1712)
    val origin = Offset(left, top)

    CanvasDrawScope().draw(
        density = Density(1f),
        layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
        canvas = androidx.compose.ui.graphics.Canvas(image),
        size = Size(right - left, bottom - top),
    ) {
        translate(-origin.x, -origin.y) {
            val height = room.treeBottom - room.treeTop
            val levels = 13

            // A solid body behind the branches, tiered and ragged at each whorl, so the tree reads
            // as dense rather than as separate sticks.
            val body = Path().apply {
                moveTo(room.trunkX, room.treeTop)
                for (i in 0 until levels) {
                    val t = (i + 1f) / levels
                    val y = room.treeTop + height * (0.02f + 0.95f * t)
                    val reach = room.treeReach(y)
                    lineTo(room.trunkX + reach * 0.95f, y + height * 0.035f)
                    lineTo(room.trunkX + reach * 0.62f, y + height * 0.02f)
                }
                lineTo(room.trunkX + room.treeReach(room.height) * 0.6f, room.height)
                lineTo(-10f * s, room.height)
                lineTo(-10f * s, room.treeTop + height * 0.1f)
                close()
            }
            drawPath(body, TreeBody)
            drawLine(
                Trunk,
                Offset(room.trunkX, room.treeTop + height * 0.08f),
                Offset(room.trunkX, room.height),
                34f * s,
                StrokeCap.Round
            )

            for (i in levels - 1 downTo 0) {
                val t = (i + 1f) / levels
                for (layer in 0..2) {
                    val y = room.treeTop + height * (0.02f + 0.95f * t) - (2 - layer) * 14f * s
                    val reach = room.treeReach(y) * (1.08f - layer * 0.1f)
                    listOf(-1f, 1f).forEach { side ->
                        repeat(if (i > 3) 2 else 1) { n ->
                            val length =
                                reach * (0.82f + random.nextFloat() * 0.2f) * (1f - n * 0.25f)
                            val droop = 0.22f + 0.3f * t + random.nextFloat() * 0.12f + n * 0.12f
                            val start = Offset(room.trunkX, y + n * 18f * s)
                            val end =
                                start + Offset(side * length * cos(droop), length * sin(droop))
                            // Branches arch up a little before they droop.
                            val control = (start + end) / 2f - Offset(0f, length * 0.14f)
                            drawBranch(start, control, end, layer, s, random)
                        }
                    }
                }
            }
        }
    }
    return TreeArt(image, origin)
}

private val TreeBody = Color(0xFF12402A)
private val BranchColors = listOf(Color(0xFF184B31), Color(0xFF23633F), Color(0xFF2F7A4D))
private val NeedleColors = listOf(Color(0xFF1F5A3A), Color(0xFF2C744A), Color(0xFF3C9160))
private val NeedleTips = Color(0xFF63B983)

private fun DrawScope.drawBranch(
    start: Offset,
    control: Offset,
    end: Offset,
    layer: Int,
    s: Float,
    random: Random
) {
    fun at(u: Float): Offset {
        val v = 1f - u
        return start * (v * v) + control * (2f * v * u) + end * (u * u)
    }

    val length = (end - start).getDistance()
    // The bough itself, tapering towards the tip.
    val segments = 10
    for (k in 0 until segments) {
        val u0 = k / segments.toFloat()
        val u1 = (k + 1) / segments.toFloat()
        drawLine(BranchColors[layer], at(u0), at(u1), (10f - 7f * u0) * s, StrokeCap.Round)
    }
    // Needles brushed along both sides, angled towards the tip, shorter further out.
    var u = 0.08f
    while (u < 1f) {
        val p = at(u)
        val ahead = at((u + 0.02f).coerceAtMost(1f)) - p
        val along = ahead / ahead.getDistance().coerceAtLeast(0.001f)
        val needle = length * (0.11f - 0.05f * u) * (0.8f + random.nextFloat() * 0.4f)
        listOf(-1f, 1f).forEach { side ->
            val a = side * (0.85f + random.nextFloat() * 0.25f)
            val dir =
                Offset(along.x * cos(a) - along.y * sin(a), along.x * sin(a) + along.y * cos(a))
            val color =
                if (layer == 2 && random.nextFloat() < 0.25f) NeedleTips else NeedleColors[layer]
            drawLine(color, p, p + dir * needle, 2.6f * s, StrokeCap.Round)
        }
        u += 0.035f
    }
}

/** The tree: its painted branches, then baubles, lights and the star on top. */
internal fun DrawScope.drawTree(room: Room) {
    val s = room.scale
    drawImage(room.treeArt.image, topLeft = room.treeArt.topLeft)

    room.baubles.forEach { b ->
        drawLine(
            Gold.copy(alpha = 0.7f),
            b.centre - Offset(0f, b.radius * 2.2f),
            b.centre - Offset(0f, b.radius),
            2.5f * s
        )
        drawCircle(
            Color.Black.copy(alpha = 0.3f),
            radius = b.radius,
            center = b.centre + Offset(4f * s, 6f * s)
        )
        drawCircle(
            Brush.radialGradient(
                listOf(
                    lerp(b.color, Color.White, 0.55f),
                    b.color,
                    lerp(b.color, Color.Black, 0.45f)
                ),
                center = b.centre - Offset(b.radius * 0.35f, b.radius * 0.35f),
                radius = b.radius * 1.4f,
            ),
            radius = b.radius,
            center = b.centre,
        )
        drawRect(
            Gold,
            topLeft = b.centre - Offset(b.radius * 0.25f, b.radius * 1.12f),
            size = Size(b.radius * 0.5f, b.radius * 0.22f)
        )
    }

    room.treeLights.forEach { light ->
        val glow = room.brightness(light)
        if (glow > 0.02f) {
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        light.color.copy(alpha = 0.6f * glow),
                        Color.Transparent
                    ), center = light.position, radius = 64f * s
                ),
                radius = 64f * s,
                center = light.position,
                blendMode = BlendMode.Plus,
            )
        }
        drawCircle(
            lerp(light.color, Color.Black, 0.6f * (1f - glow)),
            radius = 10f * s,
            center = light.position
        )
        if (glow > 0.02f) drawCircle(
            Color.White.copy(alpha = 0.8f * glow),
            radius = 4f * s,
            center = light.position
        )
    }

    // The star: dull gold until it flares, last of all.
    val star = room.starBrightness()
    val centre = room.starCentre
    if (star > 0.02f) {
        drawCircle(
            Brush.radialGradient(
                listOf(Gold.copy(alpha = 0.45f * star), Color.Transparent),
                center = centre,
                radius = 140f * s
            ),
            radius = 140f * s,
            center = centre,
            blendMode = BlendMode.Plus,
        )
    }
    val points = Path().apply {
        for (k in 0 until 10) {
            val r = if (k % 2 == 0) 74f * s else 30f * s
            val a = k * PI.toFloat() / 5f
            val p = centre + Offset(sin(a), -cos(a)) * r
            if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(points, lerp(Color(0xFF8A6A2A), Gold, star))
    if (star > 0.02f) drawPath(
        points,
        Color.White.copy(alpha = 0.35f * star),
        style = Stroke(3f * s)
    )
}
