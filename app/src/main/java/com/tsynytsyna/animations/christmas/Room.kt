package com.tsynytsyna.animations.christmas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Pull, in design px past the cord's resting length, that switches it. */
private const val CLICK_PULL = 130f

/** Gravity, in design px per second squared. */
private const val GRAVITY = 2600f

/** Velocity kept per frame — a little air drag so swings die away. */
private const val DAMPING = 0.992f

/** Passes of the length constraints per step: more is stiffer wire. */
private const val ITERATIONS = 24

/** A finger moving through a wire drags points within this reach, in design px. */
private const val TOUCH_REACH = 90f

/** Seconds between neighbouring bulbs lighting up as the wave runs along a wire. */
private const val LIGHT_STAGGER = 0.035f

/** What the lights do; each pull of the cord moves to the next. */
internal enum class LightMode { Twinkle, Chase, Alternate, Breathe }

internal class Chain(
    val start: Offset,
    val end: Offset,
    points: Int,
    slack: Float,
    /** Whether its far end hangs free, like the cord's bead, rather than being hooked. */
    val freeEnd: Boolean = false,
) {
    val count = points
    val x = FloatArray(points)
    val y = FloatArray(points)
    private val oldX = FloatArray(points)
    private val oldY = FloatArray(points)
    val segment = (end - start).getDistance() * slack / (points - 1)

    /** A point held by a finger, if any. */
    var pinned = -1
    var pin = Offset.Zero

    init {
        reset()
    }

    /** Lays the chain taut along a straight line between its ends — slack, about to fall. */
    fun reset() {
        for (i in 0 until count) {
            val t = i / (count - 1f)
            x[i] = start.x + (end.x - start.x) * t
            y[i] = start.y + (end.y - start.y) * t
            oldX[i] = x[i]
            oldY[i] = y[i]
        }
    }

    fun step(dt: Float, gravity: Float) {
        val g = gravity * dt * dt
        for (i in 0 until count) {
            val vx = (x[i] - oldX[i]) * DAMPING
            val vy = (y[i] - oldY[i]) * DAMPING
            oldX[i] = x[i]
            oldY[i] = y[i]
            x[i] += vx
            y[i] += vy + g
        }
        repeat(ITERATIONS) {
            pinEnds()
            for (i in 0 until count - 1) {
                val dx = x[i + 1] - x[i]
                val dy = y[i + 1] - y[i]
                val distance = hypot(dx, dy).coerceAtLeast(0.0001f)
                val push = (distance - segment) / distance * 0.5f
                x[i] += dx * push
                y[i] += dy * push
                x[i + 1] -= dx * push
                y[i + 1] -= dy * push
            }
        }
        pinEnds()
    }

    private fun pinEnds() {
        x[0] = start.x
        y[0] = start.y
        if (!freeEnd) {
            x[count - 1] = end.x
            y[count - 1] = end.y
        }
        if (pinned >= 0) {
            x[pinned] = pin.x
            y[pinned] = pin.y
        }
    }

    /** Drags the points near [from] along by the finger's movement to [to]. */
    fun stir(from: Offset, to: Offset, reach: Float) {
        val delta = to - from
        for (i in 1 until count - 1) {
            val distance = hypot(x[i] - from.x, y[i] - from.y)
            if (distance > reach) continue
            val weight = 1f - distance / reach
            x[i] += delta.x * weight * 0.8f
            y[i] += delta.y * weight * 0.8f
        }
    }

    fun point(i: Int) = Offset(x[i], y[i])
}

internal class Bulb(
    val chain: Chain,
    val index: Int,
    val color: Color,
    val phase: Float,
    val lightAt: Float,
    val order: Int
)

/** A light on the tree: like a [Bulb], but fixed in place. */
internal class TreeLight(
    val position: Offset,
    val color: Color,
    val phase: Float,
    val lightAt: Float,
    val order: Int
)

/** A bauble hanging from a branch tip. */
internal class Bauble(val centre: Offset, val radius: Float, val color: Color)

/** The tree's branches, painted once, and where on screen the painting goes. */
internal class TreeArt(val image: ImageBitmap, val topLeft: Offset)

internal class Room(val width: Float, val height: Float) {
    val scale = width / 1080f
    val hooks = listOf(
        Offset(-0.03f * width, 0.13f * height),
        Offset(0.5f * width, 0.16f * height),
        Offset(1.03f * width, 0.13f * height),
        Offset(-0.03f * width, 0.64f * height),
        Offset(1.03f * width, 0.64f * height),
    )
    val garlands = listOf(
        Chain(hooks[0], hooks[1], 34, 1.16f),
        Chain(hooks[1], hooks[2], 34, 1.16f),
        Chain(hooks[3], hooks[4], 60, 1.12f),
    )
    val cordTop = Offset(0.86f * width, 0.1f * height)
    val cordLength = 0.15f * height
    val cord = Chain(cordTop, cordTop + Offset(0f, cordLength), 12, 1f, freeEnd = true)

    var on = false
        private set
    var mode = LightMode.Twinkle
        private set
    var time = 0f
        private set
    private var switchedAt = 0f

    /** Every bulb, numbered from the cord outwards so the lights come on in a wave. */
    val bulbs: List<Bulb> = buildList {
        val random = Random(1225)
        var order = 0
        // The top-right swag is nearest the cord, so the wave starts there.
        listOf(garlands[1], garlands[0], garlands[2]).forEach { chain ->
            // Each wire is numbered from its right-hand end, the side nearer the cord.
            (2 until chain.count - 1 step 2).reversed().forEach { i ->
                add(
                    Bulb(
                        chain = chain,
                        index = i,
                        color = BulbColors[order % BulbColors.size],
                        phase = random.nextFloat() * 6.28f,
                        lightAt = order * LIGHT_STAGGER,
                        order = order,
                    )
                )
                order++
            }
        }
    }

    /**
     * A big fir standing at the left edge of the room, half out of the picture: its trunk is just
     * inside the edge and its branches spread across the lower half of the screen.
     */
    val trunkX = 0.06f * width
    val treeTop = 0.44f * height
    val treeBottom = 1.04f * height
    val treeHalfWidth = 0.66f * width
    val starCentre = Offset(trunkX, treeTop - 0.012f * height)

    /** How far the branches reach at height [y]. */
    fun treeReach(y: Float): Float {
        val t = ((y - treeTop) / (treeBottom - treeTop)).coerceIn(0f, 1f)
        return treeHalfWidth * (0.08f + 0.92f * t)
    }

    val treeArt: TreeArt = paintTree(this)

    /** Strings of lights draped across the tree, lit after the garlands, from the bottom up. */
    val treeLights: List<TreeLight>
    val baubles: List<Bauble>
    val starLightAt: Float

    init {
        val random = Random(2512)
        val afterGarlands = bulbs.maxOf { it.lightAt } + 0.15f
        val height = treeBottom - treeTop
        var order = bulbs.size
        val lights = ArrayList<TreeLight>()
        for (k in 5 downTo 0) {
            val y0 = treeTop + height * (0.1f + 0.14f * k)
            val reach = treeReach(y0 + height * 0.08f) * 0.9f
            val x0 = 0f
            val x1 = trunkX + reach
            val count = ((x1 - x0) / (60f * scale)).toInt().coerceAtLeast(3)
            for (i in 0..count) {
                val u = i / count.toFloat()
                // Each string droops between the edge of the picture and the tips of the branches.
                val x = x0 + (x1 - x0) * u
                val y = y0 + height * 0.07f * u + height * 0.05f * sin(PI.toFloat() * u)
                lights += TreeLight(
                    position = Offset(x, y),
                    color = BulbColors[order % BulbColors.size],
                    phase = random.nextFloat() * 6.28f,
                    lightAt = afterGarlands + (order - bulbs.size) * 0.035f,
                    order = order,
                )
                order++
            }
        }
        treeLights = lights

        val balls = ArrayList<Bauble>()
        var tries = 0
        while (balls.size < 9 && tries < 200) {
            tries++
            val y = treeTop + height * (0.18f + random.nextFloat() * 0.62f)
            val x = trunkX + treeReach(y) * (0.2f + random.nextFloat() * 0.55f)
            val r = (0.026f + random.nextFloat() * 0.012f) * width
            val centre = Offset(x, y)
            if (balls.any { (it.centre - centre).getDistance() < (it.radius + r) * 2.2f }) continue
            if (lights.any { (it.position - centre).getDistance() < r * 1.4f }) continue
            balls += Bauble(centre, r, BaubleColors[balls.size % BaubleColors.size])
        }
        baubles = balls
        starLightAt = lights.maxOf { it.lightAt } + 0.35f
    }

    val lastLightAt = starLightAt

    private var holdingCord = false

    fun step(dt: Float) {
        time += dt
        val h = dt / 2f
        repeat(2) {
            cord.step(h, GRAVITY * scale)
            if (on) garlands.forEach { it.step(h, GRAVITY * scale) }
        }
    }

    /** Seconds since the lights were switched on, or -1 while they are off. */
    val sinceOn get() = if (on) time - switchedAt else -1f

    fun grab(point: Offset): Boolean {
        val bead = cord.point(cord.count - 1)
        if ((point - bead).getDistance() > 110f * scale) return false
        holdingCord = true
        cord.pinned = cord.count - 1
        cord.pin = bead
        return true
    }

    fun dragCord(point: Offset) {
        if (!holdingCord) return
        // The cord stretches a little, but no further.
        val away = point - cordTop
        val reach = cordLength + CLICK_PULL * 1.6f * scale
        cord.pin =
            if (away.getDistance() > reach) cordTop + away * (reach / away.getDistance()) else point
    }

    /** Lets go of the cord; returns whether it was pulled far enough to click. */
    fun releaseCord(): Boolean {
        if (!holdingCord) return false
        holdingCord = false
        cord.pinned = -1
        val pulled = (cord.pin - cordTop).getDistance() - cordLength
        if (pulled < CLICK_PULL * scale) return false
        if (!on) {
            on = true
            switchedAt = time
            garlands.forEach { it.reset() }
        } else {
            mode = LightMode.entries[(mode.ordinal + 1) % LightMode.entries.size]
        }
        return true
    }

    fun stir(from: Offset, to: Offset) {
        cord.stir(from, to, TOUCH_REACH * scale)
        if (on) garlands.forEach { it.stir(from, to, TOUCH_REACH * scale) }
    }

    /** How brightly [bulb] shines right now, 0..1. */
    fun brightness(bulb: Bulb) = brightness(bulb.lightAt, bulb.phase, bulb.order)

    fun brightness(light: TreeLight) = brightness(light.lightAt, light.phase, light.order)

    /** The star does not join in the patterns: it comes on last and stays, gently pulsing. */
    fun starBrightness(): Float {
        val since = sinceOn
        if (since < 0f) return 0f
        val flare = ((since - 0.6f - starLightAt) / 0.3f).coerceIn(0f, 1f)
        return flare * (0.85f + 0.15f * sin(time * 2f))
    }

    private fun brightness(lightAt: Float, phase: Float, order: Int): Float {
        val since = sinceOn
        if (since < 0f) return 0f
        val wave = ((since - 0.6f - lightAt) / 0.15f).coerceIn(0f, 1f)
        if (wave <= 0f) return 0f
        val pattern = when (mode) {
            LightMode.Twinkle -> 0.75f + 0.25f * sin(time * 3f + phase)
            LightMode.Chase -> 0.25f + 0.75f * ((sin(time * 7f - order * 0.7f) + 1f) / 2f)
            LightMode.Alternate -> if (((time / 0.6f).toInt() + order) % 2 == 0) 1f else 0.2f
            LightMode.Breathe -> 0.3f + 0.7f * ((sin(time * 1.6f) + 1f) / 2f)
        }
        return wave * pattern
    }
}
