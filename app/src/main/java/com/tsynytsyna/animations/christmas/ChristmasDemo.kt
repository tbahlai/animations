package com.tsynytsyna.animations.christmas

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
 * Christmas: a dark room with a tree in the corner, an old pull-cord, and hooks along the top
 * of the wall. Pull the cord and the garlands tumble down from the hooks, swing into their swags,
 * and light up bulb by bulb from the cord outwards; the lights run on up the tree and, last of
 * all, the star on top flares. Pull again for another pattern; drag a finger through the wires to
 * set them swinging.
 *
 * Every wire, and the cord, is a Verlet chain: points that remember where they were last frame,
 * so velocity is implied, and that are pulled back to a fixed spacing many times a frame.
 */
@Composable
fun ChristmasDemo(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(WallTop, WallBottom))),
    ) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }

        val room = remember(width, height) { Room(width, height) }
        val greeting = remember(room, density) { buildChristmasGreeting(room, density, measurer) }
        var frame by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(room) {
            animationFrames { dt ->
                room.step(dt)
                frame += dt
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(room) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val holding = room.grab(down.position)
                        var last = down.position
                        while (true) {
                            val change =
                                awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                    ?: break
                            if (!change.pressed) break
                            if (holding) room.dragCord(change.position) else room.stir(
                                last,
                                change.position
                            )
                            last = change.position
                            change.consume()
                        }
                        if (holding) room.releaseCord()
                    }
                },
        ) {
            frame // read every frame so the canvas keeps redrawing

            drawRoomGlow(room)
            drawChristmasGreeting(room, greeting)
            room.hooks.forEach { drawCircle(HookColor, radius = 10f * room.scale, center = it) }
            if (room.on) {
                room.garlands.forEach { drawWire(it, room.scale) }
                room.bulbs.forEach { drawBulb(room, it) }
            }
            drawTree(room)
            drawCord(room)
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
            onFrame(deltaSeconds.coerceAtMost(0.05f))
        }
    }
}
