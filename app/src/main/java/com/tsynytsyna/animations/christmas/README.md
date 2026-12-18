# Christmas 🎄

A dark room with a big fir peeking in from the left edge, an old pull-cord and hooks along the
top of the wall. Pull the cord and the garlands tumble down from the hooks, swing into their swags
and light up bulb by bulb, in a wave from the cord outwards. The lights run on up the tree, the
star on top flares, and **Merry Christmas** gathers out of the lights.

## Preview

![Christmas Preview](Christmas.gif)

---

## Overview

- **The garlands** are wires of coloured bulbs. They start bundled at the hooks; the first pull
  drops them, and they swing and settle into swags on their own weight.
- **The lights** come on in a wave from the cord outwards, run on up the tree, and end with the
  star flaring. Each further pull switches the pattern: twinkle, chase, alternate, breathe.
- **Stirring.** Drag a finger through the wires and they swing, bulbs and all.
- **The greeting** is the same technique as Thanksgiving and St. Nicholas: the text is rasterised
  offscreen, its pixels are sampled, and each sample becomes a dot that rises from a garland bulb
  or a tree light to its place in a letter before the dots fuse into lettering as bright as the
  lights.
- **The fir** is thirteen whorls of drooping branches with needles brushed along both sides, in
  three layers from dark to light, with baubles, lights and a star.

---

## Files

| File                    | Contains                                                                    |
|-------------------------|-----------------------------------------------------------------------------|
| `ChristmasDemo.kt`      | The screen: scene assembly, frame loop, the gesture, draw order             |
| `Room.kt`               | `Room` state: Verlet chains, the pull-cord, bulbs, tree lights, light modes |
| `GarlandDrawing.kt`     | Colours, the room's glow, wires, bulbs and the cord                         |
| `TreeDrawing.kt`        | The fir painted once into a bitmap, then baubles, lights and the star       |
| `ChristmasGreeting.kt`  | `GreetingDot`, `Greeting`, the raster-and-sample build, and the reveal      |

---

## Usage

```kotlin
ChristmasDemo(Modifier)
```

The composable fills its parent and paints its own wall, so it is meant to sit at the root of a
screen with transparent system bars. Everything is sized from the canvas.

| Gesture                  | What happens                                               |
|--------------------------|------------------------------------------------------------|
| Pull the cord down       | First pull: the garlands drop and light up. Then: next pattern |
| Drag through the wires   | Set them swinging                                          |

---

## Parameters

**Wires** — `Room.kt`

| Parameter        | Default  | Effect                                                              |
|------------------|----------|---------------------------------------------------------------------|
| `CLICK_PULL`     | `130f`   | How far past its resting length the cord must be pulled to switch   |
| `GRAVITY`        | `2600f`  | Gravity, in design px per second squared                            |
| `DAMPING`        | `0.992f` | Velocity kept per frame — a little air drag so swings die away      |
| `ITERATIONS`     | `24`     | Passes of the length constraints per step: more is stiffer wire     |
| `TOUCH_REACH`    | `90f`    | How close a finger must pass to drag a wire                         |
| `LIGHT_STAGGER`  | `0.035f` | Seconds between neighbouring bulbs lighting up                      |

**Greeting** — `ChristmasGreeting.kt`

| Parameter          | Default | Effect                                                            |
|--------------------|---------|-------------------------------------------------------------------|
| `GREETING_SECONDS` | `2.6f`  | How long the dots take to fly up and settle into lettering        |
| `SAMPLE_STEP`      | `3`     | Sampling stride in raster px. **Quadratic** in dot count          |
| `REST_RADIUS`      | `2.9f`  | Radius a landed dot settles at                                    |
| `FUSE_START`       | `0.85f` | Where in the reveal the dots start dissolving into lettering      |
| `GreetingLights`   | six stops | The bulbs' colours, swept across the words                      |

---

## How it works

1. **Verlet chains.** Every wire, and the cord, is a chain of points that remember where they were
   last frame, so velocity is implied. Each step moves every point by its velocity plus gravity,
   then pulls neighbours back to a fixed spacing `ITERATIONS` times. A garland is dropped by
   laying it straight between its hooks with more length than the gap, and letting gravity do the
   rest.
2. **The cord** is a chain with a free end. Grab the bead and it follows the finger; let go past
   `CLICK_PULL` and it counts as a pull.
3. **Bulbs** hang perpendicular to the wire on its lower side, each with an additive glow when
   lit. Lighting is a wave: every bulb has its own moment, set by its distance from the cord.
4. **The fir** is painted once into a bitmap: a ragged solid body, then branches as curves with
   needles brushed along both sides. A frame only draws that bitmap and the live lights on top.
5. **The greeting.** The text is laid out at half size for the raster and full size for the final
   glyphs, every dimension a fraction of the width, so both land on the same pixels. Each opaque
   sample becomes a dot born at a random bulb or tree light.

---

## Notes

- The greeting's dot count is the cost of the screen while it plays: raise `SAMPLE_STEP` before
  anything else.
- The tree bitmap and the greeting raster are built during composition, once per size.
