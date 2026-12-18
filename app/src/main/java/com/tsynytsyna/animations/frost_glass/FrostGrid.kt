package com.tsynytsyna.animations.frost_glass

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

private const val EDGE_SEED_CELLS = 3f

internal class FrostGrid(val columns: Int, val rows: Int) {
    var density = FloatArray(columns * rows)
        private set
    private var scratch = FloatArray(columns * rows)
    private val seed = FloatArray(columns * rows)
    private val roughness = FloatArray(columns * rows)
    private val pixels = IntArray(columns * rows)
    private val bitmap: Bitmap = Bitmap.createBitmap(columns, rows, Bitmap.Config.ARGB_8888)
    val image: ImageBitmap = bitmap.asImageBitmap()

    var clearness = 1f
        private set

    /** Every cell is fully frosted, so stepping changes nothing until the glass is wiped. */
    var frozen = false
        private set

    init {
        val random = Random(1222)
        for (y in 0 until rows) for (x in 0 until columns) {
            val i = y * columns + x
            val fromEdge = min(min(x, columns - 1 - x), min(y, rows - 1 - y)).toFloat()
            seed[i] = exp(-fromEdge / EDGE_SEED_CELLS)
            roughness[i] = 0.5f + random.nextFloat()
        }
    }

    fun step(dt: Float, speed: Float) {
        if (frozen) return
        var clear = 0f
        var full = true
        for (y in 0 until rows) for (x in 0 until columns) {
            val i = y * columns + x
            var neighbour = 0f
            if (x > 0) neighbour = max(neighbour, density[i - 1])
            if (x < columns - 1) neighbour = max(neighbour, density[i + 1])
            if (y > 0) neighbour = max(neighbour, density[i - columns])
            if (y < rows - 1) neighbour = max(neighbour, density[i + columns])
            val spread = (neighbour - 0.2f).coerceAtLeast(0f) + seed[i]
            val next = (density[i] + dt * speed * roughness[i] * spread).coerceAtMost(1f)
            scratch[i] = next
            if (next < 0.5f) clear += 1f
            if (next < 1f) full = false
        }
        val swap = density
        density = scratch
        scratch = swap
        clearness = clear / density.size
        frozen = full
    }

    fun wipe(cx: Float, cy: Float, radius: Float) {
        val x0 = (cx - radius).toInt().coerceAtLeast(0)
        val x1 = (cx + radius).toInt().coerceAtMost(columns - 1)
        val y0 = (cy - radius).toInt().coerceAtLeast(0)
        val y1 = (cy + radius).toInt().coerceAtMost(rows - 1)
        for (y in y0..y1) for (x in x0..x1) {
            val distance = hypot(x - cx, y - cy) / radius
            if (distance >= 1f) continue
            val edge = (distance - 0.55f).coerceAtLeast(0f) / 0.45f
            val i = y * columns + x
            density[i] = min(density[i], edge * edge)
        }
        frozen = false
    }

    fun clearAll() {
        density.fill(0f)
        clearness = 1f
        frozen = false
    }

    fun upload() {
        for (i in density.indices) {
            val a = (density[i].coerceIn(0f, 1f) * 255f).toInt()
            pixels[i] = (a shl 24) or 0xFFFFFF
        }
        bitmap.setPixels(pixels, 0, columns, 0, 0, columns, rows)
    }
}
