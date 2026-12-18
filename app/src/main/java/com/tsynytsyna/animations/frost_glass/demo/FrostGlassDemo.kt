package com.tsynytsyna.animations.frost_glass.demo

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.tsynytsyna.animations.frost_glass.FrostedGlass
import com.tsynytsyna.animations.frost_glass.rememberFrostState
import kotlin.math.abs

/** How fast frost grows back over wiped glass, in cells per second. */
private const val FROST_REGROWTH = 1.2f

/**
 * Winter: a window at night, and frost creeping over the glass from the frame inwards. Wipe it
 * with a finger to see the snowy evening outside, then watch the frost slowly grow back.
 *
 * The world outside notices being looked at. Clear the sky by the moon and a sleigh flies across
 * it; clear the sky to the left and a star falls; clear the cottage and its window lights up and
 * smoke rises from the chimney; clear the snowman and he hops and waves.
 */
@Composable
fun FrostGlassDemo(modifier: Modifier = Modifier) {
    LimitFrameRate(60f)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SkyTop)
    ) {
        val density = LocalDensity.current
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }

        val scene = remember(width, height) { WindowScene(width, height) }

        val frost = rememberFrostState()

        LaunchedEffect(scene) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
                    last = now
                    scene.step(dt, frost)
                }
            }
        }

        FrostedGlass(
            modifier = Modifier.fillMaxSize(),
            state = frost,
            regrowth = FROST_REGROWTH,
            brushRadius = with(density) { (80f * scene.scale).toDp() },
        ) {
            Layer { drawImage(scene.landscape) }
            Layer {
                scene.cottageTick
                drawCottageLight(scene)
            }
            Layer {
                scene.skyTick
                drawFallingStar(scene)
                drawSleigh(scene)
            }
            Layer {
                scene.snowmanTick
                drawSnowman(scene)
            }
            Layer {
                scene.snowTick
                drawSnow(scene)
            }
        }
        Canvas(Modifier.fillMaxSize()) { drawWindowFrame(scene) }
    }
}

/** A canvas in its own render layer, so redrawing it never re-records its neighbours. */
@Composable
private fun Layer(onDraw: DrawScope.() -> Unit) {
    Canvas(Modifier.fillMaxSize().graphicsLayer(), onDraw = onDraw)
}

/** Asks the display for [hz] while this is on screen; snow at 60 fps looks the same as at 120. */
@Composable
private fun LimitFrameRate(hz: Float) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, hz) {
        val display = window.decorView.display
        val current = display?.mode
        val mode = display?.supportedModes?.firstOrNull {
            abs(it.refreshRate - hz) < 1f &&
                it.physicalWidth == current?.physicalWidth &&
                it.physicalHeight == current.physicalHeight
        }
        val previous = window.attributes.preferredDisplayModeId
        if (mode != null) {
            window.attributes = window.attributes.apply { preferredDisplayModeId = mode.modeId }
        }
        onDispose {
            window.attributes = window.attributes.apply { preferredDisplayModeId = previous }
        }
    }
}
