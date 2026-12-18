package com.tsynytsyna.animations.christmas

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.atan2

internal val WallTop = Color(0xFF120E1E)
internal val WallBottom = Color(0xFF2A1830)
private val Wire = Color(0xFF1E3A2B)
private val CordColor = Color(0xFFE9DCC4)
private val BeadColor = Color(0xFFC79A4B)
internal val HookColor = Color(0xFFD9B25F)
internal val Gold = Color(0xFFFFD27A)
internal val Trunk = Color(0xFF5A3A24)
internal val BaubleColors =
    listOf(Color(0xFFD7263D), Color(0xFFF2C14E), Color(0xFF9EC9F5), Color(0xFFB1365F))

internal val BulbColors = listOf(
    Color(0xFFFF4D5E), Color(0xFFFFC23D), Color(0xFF4DE38A), Color(0xFF4DB8FF), Color(0xFFFF7AD9),
)

/** Once lit, the room picks up a warm wash of light. */
internal fun DrawScope.drawRoomGlow(room: Room) {
    val since = room.sinceOn
    if (since < 0f) return
    val glow = ((since - 0.6f) / (room.lastLightAt + 0.5f)).coerceIn(0f, 1f)
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFFFFB347).copy(alpha = 0.16f * glow), Color.Transparent),
            center = Offset(size.width / 2f, size.height * 0.4f),
            radius = size.width,
        ),
    )
}

internal fun DrawScope.drawChristmasGreeting(room: Room, greeting: Greeting) {
    val since = room.sinceOn
    if (since < 0f) return
    val progress = ((since - 0.8f - room.lastLightAt) / GREETING_SECONDS).coerceIn(0f, 1f)
    drawGreeting(greeting, EaseOutCubic.transform(progress))
}

/** A wire as a smooth curve through its points. */
internal fun DrawScope.drawWire(chain: Chain, scale: Float) {
    val path = Path().apply {
        moveTo(chain.x[0], chain.y[0])
        for (i in 1 until chain.count - 1) {
            val mid = (chain.point(i) + chain.point(i + 1)) / 2f
            quadraticTo(chain.x[i], chain.y[i], mid.x, mid.y)
        }
        lineTo(chain.x[chain.count - 1], chain.y[chain.count - 1])
    }
    drawPath(path, Wire, style = Stroke(7f * scale, cap = StrokeCap.Round))
}

/** A bulb hanging from the wire: socket, glass, and — when lit — a glow around it. */
internal fun DrawScope.drawBulb(room: Room, bulb: Bulb) {
    val s = room.scale
    val chain = bulb.chain
    val at = chain.point(bulb.index)
    val tangent = chain.point(bulb.index + 1) - chain.point(bulb.index - 1)
    // Hang perpendicular to the wire, on its lower side.
    var normal = Offset(-tangent.y, tangent.x)
    if (normal.y < 0f) normal = -normal
    val degrees = atan2(normal.x, normal.y) * -180f / PI.toFloat()
    val light = room.brightness(bulb)

    if (light > 0.02f) {
        val centre = at + normal / normal.getDistance().coerceAtLeast(0.001f) * 34f * s
        drawCircle(
            Brush.radialGradient(
                listOf(bulb.color.copy(alpha = 0.55f * light), Color.Transparent),
                center = centre,
                radius = 90f * s,
            ),
            radius = 90f * s,
            center = centre,
            blendMode = BlendMode.Plus,
        )
    }

    withTransform({
        translate(at.x, at.y)
        rotate(degrees, pivot = Offset.Zero)
    }) {
        drawRect(Wire, topLeft = Offset(-9f * s, 0f), size = Size(18f * s, 18f * s))
        val glass = lerp(bulb.color.copy(alpha = 1f), Color.Black, 0.55f * (1f - light))
        drawOval(glass, topLeft = Offset(-15f * s, 14f * s), size = Size(30f * s, 46f * s))
        if (light > 0.02f) {
            drawOval(
                Color.White.copy(alpha = 0.7f * light),
                topLeft = Offset(-6f * s, 22f * s),
                size = Size(9f * s, 20f * s),
            )
        }
    }
}

/** The pull-cord with its wooden bead. */
internal fun DrawScope.drawCord(room: Room) {
    val cord = room.cord
    val s = room.scale
    val path = Path().apply {
        moveTo(cord.x[0], cord.y[0])
        for (i in 1 until cord.count) lineTo(cord.x[i], cord.y[i])
    }
    drawPath(path, CordColor, style = Stroke(5f * s, cap = StrokeCap.Round))
    // The little brass fitting the cord hangs from.
    drawCircle(HookColor, radius = 14f * s, center = Offset(cord.x[0], cord.y[0]))
    val bead = cord.point(cord.count - 1)
    drawCircle(
        Color.Black.copy(alpha = 0.3f),
        radius = 26f * s,
        center = bead + Offset(4f * s, 6f * s)
    )
    drawCircle(
        Brush.radialGradient(
            listOf(Gold, BeadColor),
            center = bead - Offset(8f * s, 8f * s),
            radius = 30f * s
        ),
        radius = 26f * s,
        center = bead,
    )
}
