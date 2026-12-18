package com.tsynytsyna.animations.frost_glass.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import com.tsynytsyna.animations.frost_glass.FrostState
import kotlin.math.sin
import kotlin.random.Random

/** How long the sleigh takes to cross the sky, the falling star to fall, the snowman to wave. */
internal const val SLEIGH_SECONDS = 5f
internal const val STAR_SECONDS = 0.9f
internal const val WAVE_SECONDS = 2.4f

internal class SmokePuff(var x: Float, var y: Float, val drift: Float, var age: Float = 0f)

internal class Snowflake(var x: Float, var y: Float, val speed: Float, val phase: Float)

/** Snowflakes come in three sizes, so each size is a single batch of points. */
internal val SnowflakeRadii = floatArrayOf(2.5f, 4f, 5.5f)

/** How often the reactions look at the frost: often enough to feel immediate. */
private const val LOOK_SECONDS = 0.1f

/** Below this clearness a thing is hidden behind frost, and nobody sees it move. */
private const val VISIBLE = 0.05f

internal class WindowScene(val width: Float, val height: Float) {
    val scale = width / 1080f
    val frame = 46f * scale
    val sashY = height * 0.6f

    /** The night outside, drawn once. */
    val landscape: ImageBitmap by lazy { paint(width, height) { drawLandscape(this@WindowScene) } }

    private val random = Random(7)
    val snow = List(SnowflakeRadii.size) {
        List(30) {
            Snowflake(
                x = random.nextFloat() * width,
                y = random.nextFloat() * height,
                speed = (40f + random.nextFloat() * 70f) * scale,
                phase = random.nextFloat() * 6.28f,
            )
        }
    }
    val snowPoints = List(SnowflakeRadii.size) { FloatArray(snow[it].size * 2) }

    var time = 0f
        private set

    // Each layer redraws only when its tick moves, so still layers cost nothing.
    var snowTick by mutableIntStateOf(0)
        private set
    var skyTick by mutableIntStateOf(0)
        private set
    var cottageTick by mutableIntStateOf(0)
        private set
    var snowmanTick by mutableIntStateOf(0)
        private set

    private var lookTimer = 0f
    private var skyByMoonClear = 0f
    private var skyLeftClear = 0f
    private var cottageClear = 0f
    private var snowmanClear = 0f

    // Where the things outside are, and the patches of glass that have to be clear to see them.
    val moon = Offset(width * 0.78f, height * 0.15f)
    val cottage = Offset(width * 0.3f, height * 0.72f)
    val cottageWindow = Rect(
        cottage.x - 30f * scale,
        cottage.y - 105f * scale,
        cottage.x + 30f * scale,
        cottage.y - 45f * scale
    )
    val chimneyTop = Offset(cottage.x + 55f * scale, cottage.y - 230f * scale)
    val snowman = Offset(width * 0.47f, height * 0.86f)
    val snowmanSize = 0.15f * width
    private val skyByMoon = Rect(width * 0.45f, height * 0.06f, width * 0.95f, height * 0.26f)
    private val skyLeft = Rect(width * 0.05f, height * 0.06f, width * 0.45f, height * 0.24f)
    private val cottageArea = Rect(
        cottage.x - 130f * scale,
        cottage.y - 260f * scale,
        cottage.x + 130f * scale,
        cottage.y
    )
    private val snowmanArea = Rect(
        snowman.x - snowmanSize,
        snowman.y - snowmanSize * 2.6f,
        snowman.x + snowmanSize,
        snowman.y
    )

    /** Seconds into the sleigh's flight across the sky, or -1. */
    var sleighTime = -1f
        private set
    private var sleighCooldown = 0f

    /** The falling star: where it starts, and seconds into its fall, or -1. */
    var starFrom = Offset.Zero
        private set
    var starTime = -1f
        private set
    private var starCooldown = 0f

    /** 0 dark, 1 lit; the cottage stays lit once seen. */
    var cottageLight = 0f
        private set
    private var cottageSeen = false
    val smoke = ArrayList<SmokePuff>()
    private var smokeTimer = 0f

    /** Seconds into the snowman's wave, or -1. */
    var waveTime = -1f
        private set
    private var waveCooldown = 0f

    private fun look(dt: Float, frost: FrostState) {
        lookTimer -= dt
        if (lookTimer > 0f) return
        lookTimer = LOOK_SECONDS
        skyByMoonClear = frost.clearness(skyByMoon)
        skyLeftClear = frost.clearness(skyLeft)
        cottageClear = frost.clearness(cottageArea)
        snowmanClear = frost.clearness(snowmanArea)
    }

    private fun react(dt: Float, frost: FrostState) {
        look(dt, frost)
        val skyWasMoving = sleighTime >= 0f || starTime >= 0f
        val wasWaving = waveTime >= 0f
        sleighCooldown -= dt
        starCooldown -= dt
        waveCooldown -= dt

        if (sleighTime < 0f && sleighCooldown <= 0f && skyByMoonClear > 0.22f) {
            sleighTime = 0f
            sleighCooldown = SLEIGH_SECONDS + 4f
        }
        if (sleighTime >= 0f) {
            sleighTime += dt
            if (sleighTime > SLEIGH_SECONDS) sleighTime = -1f
        }

        if (starTime < 0f && starCooldown <= 0f && skyLeftClear > 0.2f) {
            starTime = 0f
            starCooldown = 3.5f
            starFrom = Offset(
                width * (0.1f + random.nextFloat() * 0.25f),
                height * (0.06f + random.nextFloat() * 0.06f)
            )
        }
        if (starTime >= 0f) {
            starTime += dt
            if (starTime > STAR_SECONDS) starTime = -1f
        }

        if (!cottageSeen && cottageClear > 0.3f) cottageSeen = true
        val warmingUp = cottageSeen && cottageLight < 1f
        if (cottageSeen) cottageLight = (cottageLight + dt / 0.8f).coerceAtMost(1f)
        if (cottageLight >= 1f) {
            smokeTimer -= dt
            if (smokeTimer <= 0f) {
                smokeTimer = 0.35f
                smoke += SmokePuff(
                    chimneyTop.x,
                    chimneyTop.y - 10f * scale,
                    (random.nextFloat() - 0.5f) * 20f * scale
                )
            }
        }
        smoke.forEach {
            it.age += dt
            it.y -= 55f * scale * dt
            it.x += (it.drift + 25f * scale) * dt
        }
        smoke.removeAll { it.age > 4f }

        if (waveTime < 0f && waveCooldown <= 0f && snowmanClear > 0.3f) {
            waveTime = 0f
            waveCooldown = WAVE_SECONDS + 2.5f
        }
        if (waveTime >= 0f) {
            waveTime += dt
            if (waveTime > WAVE_SECONDS) waveTime = -1f
        }

        if (skyWasMoving || sleighTime >= 0f || starTime >= 0f) skyTick++
        if (warmingUp || (cottageLight > 0f && cottageClear > VISIBLE)) cottageTick++
        if (wasWaving || snowmanClear > VISIBLE) snowmanTick++
    }

    fun step(dt: Float, frost: FrostState) {
        time += dt
        react(dt, frost)
        snow.forEachIndexed { size, flakes ->
            val points = snowPoints[size]
            flakes.forEachIndexed { i, it ->
                it.y += it.speed * dt
                it.x += sin(time * 0.8f + it.phase) * 12f * scale * dt
                if (it.y > height) {
                    it.y = -10f
                    it.x = random.nextFloat() * width
                }
                points[i * 2] = it.x
                points[i * 2 + 1] = it.y
            }
        }
        snowTick++
    }
}
