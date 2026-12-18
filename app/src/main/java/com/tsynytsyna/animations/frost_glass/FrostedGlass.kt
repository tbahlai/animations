package com.tsynytsyna.animations.frost_glass

import android.graphics.BitmapShader
import android.graphics.ComposeShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.Channel
import kotlin.math.max

private val CellSize = 6.dp
private const val INTRO_GROWTH = 14f
private const val INTRO_SECONDS = 3.5f

/** Frost grows slowly, so the grid is stepped at this rate rather than every display frame. */
private const val STEP_SECONDS = 1f / 30f

val FrostTint = Color(0xE6E8F1FF)

@Stable
class FrostState internal constructor() {
    internal var grid: FrostGrid? = null
        private set
    private var size = IntSize.Zero
    private var time = 0f
    internal var frame by mutableLongStateOf(0L)
        private set
    private var pending = 0f
    private val wake = Channel<Unit>(Channel.CONFLATED)

    /** Share of the glass that is clear, 0..1. */
    var clearness by mutableFloatStateOf(1f)
        private set

    /** Lets the frost grow back over everything, quickly, as it did at the start. */
    fun reset() {
        grid?.clearAll()
        time = 0f
        wake.trySend(Unit)
    }

    /** How clear the glass is over [area], in this component's px. */
    fun clearness(area: Rect): Float {
        val grid = grid ?: return 1f
        val cellW = size.width.toFloat() / grid.columns
        val cellH = size.height.toFloat() / grid.rows
        val x0 = (area.left / cellW).toInt().coerceIn(0, grid.columns - 1)
        val x1 = (area.right / cellW).toInt().coerceIn(0, grid.columns - 1)
        val y0 = (area.top / cellH).toInt().coerceIn(0, grid.rows - 1)
        val y1 = (area.bottom / cellH).toInt().coerceIn(0, grid.rows - 1)
        var clear = 0f
        var count = 0
        for (y in y0..y1) for (x in x0..x1) {
            clear += 1f - grid.density[y * grid.columns + x]
            count++
        }
        return if (count == 0) 1f else clear / count
    }

    internal fun setUp(size: IntSize, cellPx: Float) {
        if (size == this.size && grid != null) return
        this.size = size
        grid = FrostGrid(
            columns = (size.width / cellPx).toInt().coerceAtLeast(4),
            rows = (size.height / cellPx).toInt().coerceAtLeast(4),
        )
        time = 0f
    }

    internal val frozen: Boolean get() = grid?.frozen ?: false

    internal suspend fun awaitWipe() {
        wake.receive()
    }

    internal fun step(dt: Float, regrowth: Float) {
        val grid = grid ?: return
        pending += dt
        if (pending < STEP_SECONDS) return
        val elapsed = pending
        pending = 0f
        time += elapsed
        val introDone = ((time - INTRO_SECONDS) / 1.5f).coerceIn(0f, 1f)
        grid.step(elapsed, INTRO_GROWTH + (regrowth - INTRO_GROWTH) * introDone)
        if (grid.frozen) time = max(time, INTRO_SECONDS + 1.5f)
        grid.upload()
        clearness = grid.clearness
        frame++
    }

    internal fun wipe(from: Offset, to: Offset, radiusPx: Float) {
        val grid = grid ?: return
        if (size.width == 0) return
        val cell = size.width.toFloat() / grid.columns
        val steps = ((to - from).getDistance() / (radiusPx * 0.3f)).toInt().coerceAtLeast(1)
        for (k in 0..steps) {
            val p = from + (to - from) * (k.toFloat() / steps)
            grid.wipe(p.x / cell, p.y / cell, radiusPx / cell)
        }
        grid.upload()
        frame++
        wake.trySend(Unit)
    }
}

@Composable
fun rememberFrostState(): FrostState = remember { FrostState() }

/**
 * Covers [content] with frost that creeps in from the edges. Wipe it with a finger to see what is
 * underneath; the frost slowly grows back at [regrowth] cells per second.
 */
@Composable
fun FrostedGlass(
    modifier: Modifier = Modifier,
    state: FrostState = rememberFrostState(),
    brushRadius: Dp = 30.dp,
    regrowth: Float = 0.08f,
    tint: Color = FrostTint,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    val texture = remember(size, tint) {
        if (size == IntSize.Zero) null else paintFrost(size, density.density, tint)
    }
    val currentRegrowth by rememberUpdatedState(regrowth)
    val frostPaint = remember(texture) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) FrostPaint() else null
    }

    LaunchedEffect(state, size) {
        if (size == IntSize.Zero) return@LaunchedEffect
        state.setUp(size, with(density) { CellSize.toPx() })
        while (true) {
            if (state.frozen) state.awaitWipe()
            var last = withFrameNanos { it }
            while (!state.frozen) {
                withFrameNanos { now ->
                    state.step(((now - last) / 1e9f).coerceAtMost(0.1f), currentRegrowth)
                    last = now
                }
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { size = it }
            .graphicsLayer()
            .drawWithContent {
                drawContent()
                state.frame
                val grid = state.grid ?: return@drawWithContent
                if (texture == null) return@drawWithContent
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val paint = frostPaint!!.of(texture, grid, this.size)
                    drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, this.size.width, this.size.height, paint) }
                } else {
                    drawFrostLayer(texture, grid)
                }
            }
            .pointerInput(state, brushRadius) {
                val radius = brushRadius.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var last = down.position
                    state.wipe(last, last, radius)
                    while (true) {
                        val change =
                            awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        state.wipe(last, change.position, radius)
                        last = change.position
                        change.consume()
                    }
                }
            },
        content = content,
    )
}

/**
 * The frost texture masked by the density grid in a single shader, so it draws in one pass
 * straight over the content, without an offscreen layer. Linear filtering smooths the tiny grid
 * into soft edges as it is stretched; shaders only take a filter mode from API 33.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class FrostPaint {
    private var grid: FrostGrid? = null
    private var size = Size.Zero
    private val paint = Paint().apply { isFilterBitmap = true }

    fun of(texture: ImageBitmap, grid: FrostGrid, size: Size): Paint {
        if (grid === this.grid && size == this.size) return paint
        val frost = BitmapShader(texture.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val mask = BitmapShader(grid.image.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        mask.filterMode = BitmapShader.FILTER_MODE_LINEAR
        mask.setLocalMatrix(Matrix().apply { setScale(size.width / grid.columns, size.height / grid.rows) })
        paint.shader = ComposeShader(frost, mask, PorterDuff.Mode.DST_IN)
        this.grid = grid
        this.size = size
        return paint
    }
}

/** Older devices: the same masking through an offscreen layer. */
private fun DrawScope.drawFrostLayer(texture: ImageBitmap, grid: FrostGrid) {
    drawIntoCanvas { it.saveLayer(Rect(Offset.Zero, size), androidx.compose.ui.graphics.Paint()) }
    drawImage(texture)
    drawImage(
        image = grid.image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(grid.columns, grid.rows),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
        blendMode = BlendMode.DstIn,
        filterQuality = FilterQuality.Low,
    )
    drawIntoCanvas { it.restore() }
}
