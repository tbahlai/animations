package com.tsynytsyna.animations.st_nicholas

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer

/**
 * A red boot on a windowsill on St. Nicholas night. Tap it and it hops and throws out a fountain
 * of treats that tumble, bounce and pile up on the sill; the second hop is the jackpot, and
 * "Happy St. Nicholas Day" gathers in the window.
 */

private const val MAX_FRAME_SECONDS = 0.05f

@Composable
fun StNicholasDemo(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WallTop, WallBottom))),
    ) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }

        val geometry = remember(width, height) { SillGeometry(width, height) }
        val boot = remember(geometry) { Boot(geometry) }
        val greeting = remember(geometry, density) { buildGreeting(geometry, density, measurer) }
        var frame by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(boot) {
            animationFrames { dt ->
                boot.step(dt)
                frame += dt
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(boot) {
                    // A tap hops the boot or flicks a treat; a drag brushes the treats aside.
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var last = down.position
                        var lastTime = down.uptimeMillis
                        var travelled = 0f
                        while (true) {
                            val change =
                                awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                    ?: break
                            if (!change.pressed) break
                            val seconds = (change.uptimeMillis - lastTime) / 1000f
                            travelled += (change.position - last).getDistance()
                            if (travelled > viewConfiguration.touchSlop) boot.brush(
                                last,
                                change.position,
                                seconds
                            )
                            last = change.position
                            lastTime = change.uptimeMillis
                            change.consume()
                        }
                        if (travelled < viewConfiguration.touchSlop) boot.tap(down.position)
                    }
                },
        ) {
            frame // read every frame so the canvas keeps redrawing

            drawWindow(geometry, boot)
            drawGreeting(greeting, EaseOutCubic.transform(boot.greetingProgress))
            drawSill(geometry)
            drawBoot(geometry, boot)
            boot.treats.forEach { drawTreat(geometry, it) }
            drawGlints(boot)
        }
    }
}

private suspend inline fun animationFrames(crossinline onFrame: (deltaSeconds: Float) -> Unit) {
    var previousFrame = withFrameNanos { it }
    while (true) {
        withFrameNanos { now ->
            val deltaSeconds = (now - previousFrame) / 1_000_000_000f
            previousFrame = now
            // A skipped frame must not arrive as one huge step.
            onFrame(deltaSeconds.coerceAtMost(MAX_FRAME_SECONDS))
        }
    }
}
