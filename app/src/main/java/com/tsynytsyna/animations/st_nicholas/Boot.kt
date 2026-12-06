package com.tsynytsyna.animations.st_nicholas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Boot
internal const val TREATS_IN_BOOT = 40
internal const val TREATS_PER_HOP = 6
internal const val HOP_SECONDS = 0.64f
internal const val THROW_AT = 0.2f
internal const val THROW_INTERVAL = 0.05f
internal const val FLASH_SECONDS = 0.6f

// The second hop is the jackpot: a bigger leap, a brighter flash and a rush of treats.
internal const val JACKPOT_HOP = 2
internal const val JACKPOT_TREATS = 16
internal const val JACKPOT_INTERVAL = 0.03f
internal const val GREETING_DELAY = 0.9f

// Treats, in px on a 1080 px wide screen, and seconds
internal const val TREAT_SIZE = 0.85f
internal const val EMERGE_SECONDS = 0.28f
internal const val GRAVITY = 3200f
internal const val BOUNCE = 0.35f
internal const val TREAT_BOUNCE = 0.2f
internal const val ROLLING_FRICTION = 2.5f
private const val SUBSTEPS = 4

internal enum class TreatKind(val radius: Float) {
    Candy(64f),
    Lollipop(56f),
    Mandarin(68f),
    Coin(50f),
    Gingerbread(76f),
    GiftBox(62f),
    CandyCane(62f),
    StarCookie(58f),
    Bell(56f),
    Stocking(62f),
}

internal class Treat(
    val kind: TreatKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    var spin: Float,
    val radius: Float,
    val variant: Int,
) {
    var age = 0f
    var trail = 0f
    var landed = false

    // Pops out of the boot small and springs to full size with a little overshoot.
    val emerge: Float
        get() {
            val t = (age / EMERGE_SECONDS).coerceIn(0f, 1f) - 1f
            val c = 2.2f
            return 0.3f + 0.7f * (1f + (c + 1f) * t * t * t + c * t * t)
        }
}

internal class Glint(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val life: Float,
    val size: Float,
    val color: Color,
) {
    var age = 0f
}

internal class Boot(val geometry: SillGeometry) {
    private val random = Random(612)

    val treats = ArrayList<Treat>()
    val glints = ArrayList<Glint>()
    val snow =
        List(70) { Offset(random.nextFloat(), random.nextFloat()) to (0.5f + random.nextFloat()) }

    var inBoot by mutableIntStateOf(TREATS_IN_BOOT)
        private set
    var greetingProgress by mutableFloatStateOf(0f)
        private set
    var time = 0f
        private set
    var hopTime = -1f
        private set
    var flashTime = -1f
        private set
    var flashPower = 1f
        private set

    val bigHop get() = jackpot && hopTime >= 0f

    private val order: List<TreatKind> = buildList {
        val shuffle = Random(1206)
        while (size < TREATS_IN_BOOT) addAll(TreatKind.entries.shuffled(shuffle))
    }.take(TREATS_IN_BOOT)

    private var thrown = 0
    private var hops = 0
    private var jackpot = false
    private var threwThisHop = false
    private var throwsLeft = 0
    private var nextThrow = 0f
    private var interval = THROW_INTERVAL
    private var greetingAt = -1f

    fun tap(point: Offset) {
        if (geometry.hitsBoot(point)) {
            if (inBoot == 0) refill() else hop()
            return
        }
        treats.firstOrNull { hypot(it.x - point.x, it.y - point.y) < it.radius * 1.3f }?.let {
            it.vy = -1100f * geometry.scale
            it.spin += (random.nextFloat() - 0.5f) * 600f
        }
    }

    // Pushes the treats near a finger moving from [from] to [to].
    fun brush(from: Offset, to: Offset, seconds: Float) {
        val velocity = (to - from) / seconds.coerceAtLeast(0.004f)
        val reach = 110f * geometry.scale
        treats.forEach {
            if (hypot(it.x - to.x, it.y - to.y) < reach + it.radius) {
                it.vx = it.vx * 0.3f + velocity.x * 0.7f
                it.vy = min(it.vy, velocity.y * 0.7f)
            }
        }
    }

    fun step(dt: Float) {
        time += dt
        if (greetingAt >= 0f) {
            greetingProgress = ((time - greetingAt) / GREETING_SECONDS).coerceIn(0f, 1f)
        }
        if (hopTime >= 0f) {
            hopTime += dt
            if (!threwThisHop && hopTime >= THROW_AT) startThrowing()
            if (hopTime > HOP_SECONDS) hopTime = -1f
        }
        if (flashTime >= 0f) {
            flashTime += dt
            if (flashTime > FLASH_SECONDS) flashTime = -1f
        }
        if (throwsLeft > 0) {
            nextThrow -= dt
            if (nextThrow <= 0f) {
                throwOne()
                throwsLeft -= 1
                nextThrow = interval
            }
        }
        val h = dt / SUBSTEPS
        repeat(SUBSTEPS) { physics(h) }
        stepGlints(dt)
    }

    private fun hop() {
        if (hopTime >= 0f && hopTime < HOP_SECONDS * 0.8f) return
        hopTime = 0f
        threwThisHop = false
        hops += 1
        jackpot = hops == JACKPOT_HOP
    }

    private fun refill() {
        treats.clear()
        glints.clear()
        inBoot = TREATS_IN_BOOT
        thrown = 0
        hops = 0
        jackpot = false
        greetingAt = -1f
        greetingProgress = 0f
        burst(geometry.opening, count = 24, speed = 900f, up = true)
    }

    private fun startThrowing() {
        threwThisHop = true
        throwsLeft = min(if (jackpot) JACKPOT_TREATS else TREATS_PER_HOP, inBoot)
        interval = if (jackpot) JACKPOT_INTERVAL else THROW_INTERVAL
        nextThrow = 0f
        flashPower = if (jackpot) 1.8f else 1f
        if (throwsLeft > 0) flashTime = 0f
        if (jackpot) {
            goldShower()
            if (greetingAt < 0f) greetingAt = time + GREETING_DELAY
        }
    }

    private fun throwOne() {
        if (inBoot == 0) return
        val s = geometry.scale
        val kind = order[TREATS_IN_BOOT - inBoot]
        inBoot -= 1
        thrown += 1
        val side = if (thrown % 2 == 0) 1f else -1f
        treats += Treat(
            kind = kind,
            x = geometry.opening.x + (random.nextFloat() - 0.5f) * 50f * s,
            y = geometry.opening.y,
            vx = side * (100f + random.nextFloat() * (if (jackpot) 760f else 460f)) * s,
            vy = -((if (jackpot) 2700f else 2400f) + random.nextFloat() * 900f) * s,
            angle = random.nextFloat() * 360f,
            spin = (random.nextFloat() - 0.5f) * 1100f,
            radius = kind.radius * TREAT_SIZE * s,
            variant = thrown,
        )
        burst(geometry.opening, count = if (jackpot) 8 else 12, speed = 1100f, up = true)
    }

    private fun goldShower() {
        val s = geometry.scale
        val window = geometry.windowRect
        repeat(80) {
            glints += Glint(
                x = window.left + random.nextFloat() * window.width,
                y = window.top + random.nextFloat() * window.height * 0.4f,
                vx = (random.nextFloat() - 0.5f) * 120f * s,
                vy = (100f + random.nextFloat() * 300f) * s,
                life = 1.2f + random.nextFloat() * 1.2f,
                size = (10f + random.nextFloat() * 16f) * s,
                color = GlintColors.random(random),
            )
        }
    }

    private fun burst(at: Offset, count: Int, speed: Float, up: Boolean) {
        val s = geometry.scale
        repeat(count) {
            val a = if (up) {
                -PI.toFloat() / 2f + (random.nextFloat() - 0.5f) * 2.2f
            } else {
                random.nextFloat() * 2f * PI.toFloat()
            }
            val v = (0.35f + random.nextFloat() * 0.65f) * speed * s
            glints += Glint(
                x = at.x,
                y = at.y,
                vx = cos(a) * v,
                vy = sin(a) * v,
                life = 0.5f + random.nextFloat() * 0.5f,
                size = (12f + random.nextFloat() * 16f) * s,
                color = GlintColors.random(random),
            )
        }
    }

    private fun stepGlints(dt: Float) {
        val s = geometry.scale
        val floor = geometry.sillY
        treats.forEach { t ->
            t.age += dt
            val airborne = t.y + t.radius < floor - 4f * s
            if (airborne && t.age < 1.5f) {
                t.trail += dt
                while (t.trail > 0.025f) {
                    t.trail -= 0.025f
                    glints += Glint(
                        x = t.x + (random.nextFloat() - 0.5f) * t.radius,
                        y = t.y + (random.nextFloat() - 0.5f) * t.radius,
                        vx = (random.nextFloat() - 0.5f) * 80f * s,
                        vy = (random.nextFloat() - 0.5f) * 80f * s,
                        life = 0.45f,
                        size = (8f + random.nextFloat() * 10f) * s,
                        color = GlintColors.random(random),
                    )
                }
            }
            if (!airborne && !t.landed) {
                t.landed = true
                burst(Offset(t.x, floor - 4f * s), count = 7, speed = 420f, up = true)
            }
        }
        val drag = exp(-3f * dt)
        glints.forEach {
            it.age += dt
            it.vx *= drag
            it.vy = it.vy * drag + 500f * s * dt
            it.x += it.vx * dt
            it.y += it.vy * dt
        }
        glints.removeAll { it.age > it.life }
    }

    private fun physics(h: Float) {
        val s = geometry.scale
        val floor = geometry.sillY
        val friction = 1f - min(1f, ROLLING_FRICTION * h)
        treats.forEach { t ->
            t.vy += GRAVITY * s * h
            t.x += t.vx * h
            t.y += t.vy * h
            t.angle += t.spin * h

            if (t.y + t.radius > floor) {
                t.y = floor - t.radius
                if (t.vy > 0f) t.vy = if (t.vy < 120f * s) 0f else -t.vy * BOUNCE
                t.vx *= friction
                // On the sill the spin follows the speed, so treats roll instead of sliding.
                t.spin = t.vx / t.radius * 180f / PI.toFloat()
            }
            if (t.x < t.radius) {
                t.x = t.radius
                t.vx = abs(t.vx) * BOUNCE
            }
            if (t.x > geometry.width - t.radius) {
                t.x = geometry.width - t.radius
                t.vx = -abs(t.vx) * BOUNCE
            }
            collideWithBox(t, geometry.shaft)
            collideWithBox(t, geometry.foot)
        }
        for (i in treats.indices) for (j in i + 1 until treats.size) {
            collide(treats[i], treats[j])
        }
    }

    private fun collide(a: Treat, b: Treat) {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val distance = hypot(dx, dy)
        val overlap = a.radius + b.radius - distance
        if (overlap <= 0f || distance < 0.001f) return
        val nx = dx / distance
        val ny = dy / distance
        a.x -= nx * overlap / 2f
        a.y -= ny * overlap / 2f
        b.x += nx * overlap / 2f
        b.y += ny * overlap / 2f
        val approach = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny
        if (approach < 0f) {
            val impulse = -(1f + TREAT_BOUNCE) * approach / 2f
            a.vx -= impulse * nx
            a.vy -= impulse * ny
            b.vx += impulse * nx
            b.vy += impulse * ny
        }
    }

    private fun collideWithBox(t: Treat, box: Rect) {
        val cx = t.x.coerceIn(box.left, box.right)
        val cy = t.y.coerceIn(box.top, box.bottom)
        val dx = t.x - cx
        val dy = t.y - cy
        val distance = hypot(dx, dy)
        if (distance >= t.radius) return
        val nx: Float
        val ny: Float
        if (distance < 0.001f) {
            // The centre is inside the box: push it out through the top.
            nx = 0f
            ny = -1f
            t.y = box.top - t.radius
        } else {
            nx = dx / distance
            ny = dy / distance
            t.x = cx + nx * t.radius
            t.y = cy + ny * t.radius
        }
        val into = t.vx * nx + t.vy * ny
        if (into < 0f) {
            t.vx -= (1f + BOUNCE) * into * nx
            t.vy -= (1f + BOUNCE) * into * ny
        }
    }
}
