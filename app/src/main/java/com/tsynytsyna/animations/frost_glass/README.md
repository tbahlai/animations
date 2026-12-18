# Frost Glass ❄️

A window at night, frosted over. Frost creeps in from the frame; wipe it with a finger to see the
snowy evening outside, then watch it slowly grow back over the cleared patches.

The frost itself is a reusable component, `FrostedGlass`: wrap any content in it — a card, an
image, a whole screen — and it becomes something to wipe clean.

## Preview

![Frost Glass Preview](FrostGlass.gif)

---

## Overview

- **The frost** grows in fronts. It seeds itself along the edges and spreads only from frost, so
  it advances inwards from the frame and back in from the rim of every wiped patch, unevenly, like
  real ice.
- **The texture** is fern-like ice crystals: branching strokes grown from random seeds over a
  pale tint, with a fine sparkle of tiny crystals on top.
- **The world outside** notices being looked at:
  - clear the sky by the moon and two reindeer pull a red sleigh across it, trailing gold glitter;
  - clear the sky to the left and a star falls;
  - clear the cottage and its lamp flickers on, and smoke starts curling from the chimney;
  - clear the snowman and he hops and waves his twig arm.

---

## Files

The component — everything needed to put frost on your own content:

| File                | Contains                                                                  |
|---------------------|---------------------------------------------------------------------------|
| `FrostedGlass.kt`   | `FrostedGlass`, `FrostState` and `rememberFrostState`                     |
| `FrostGrid.kt`      | The grid of frost densities: growth, wiping, the mask bitmap              |
| `FrostTexture.kt`   | The ice-fern texture, painted once per size                               |

The demo, in `demo/`:

| File                     | Contains                                                                    |
|--------------------------|-----------------------------------------------------------------------------|
| `demo/FrostGlassDemo.kt` | The winter window screen: frame loop and layers                             |
| `demo/WinterScene.kt`    | `WindowScene`: snowfall, and the sleigh, star, cottage and snowman reacting |
| `demo/WinterDrawing.kt`  | The landscape, window frame, sleigh, falling star, cottage light, snowman   |

---

## Usage

The demo:

```kotlin
FrostGlassDemo(Modifier)
```

It fills its parent and draws edge to edge, so it is meant to sit at the root of a screen with
transparent system bars.

The component, on anything:

```kotlin
val frost = rememberFrostState()

FrostedGlass(
    modifier = Modifier
        .size(320.dp, 200.dp)
        .clip(RoundedCornerShape(24.dp)),
    state = frost,
) {
    MyCard()
}

if (frost.clearness > 0.6f) { /* most of it has been wiped */ }
```

| Gesture          | What happens                                  |
|------------------|-----------------------------------------------|
| Drag             | Wipe the frost away under the finger          |

---

## Parameters

**`FrostedGlass`**

| Parameter     | Default     | Effect                                                         |
|---------------|-------------|----------------------------------------------------------------|
| `state`       | remembered  | Read how clear the glass is, or `reset()` it                   |
| `brushRadius` | `30.dp`     | Size of the wiping finger                                      |
| `regrowth`    | `0.08f`     | How fast frost grows back, in cells per second; the demo uses `0.18f` (`FROST_REGROWTH`) |
| `tint`        | `FrostTint` | Colour of the frost; its alpha is how much shows through       |

**`FrostState`**

| Member              | Effect                                                         |
|---------------------|----------------------------------------------------------------|
| `clearness`         | Share of the whole glass that is clear, `0..1`                 |
| `clearness(rect)`   | The same over one area, in the component's px                  |
| `reset()`           | Frost grows back over everything, quickly, as at the start     |

**Internals** — `FrostedGlass.kt`, `FrostGrid.kt`

| Parameter          | Default | Effect                                                          |
|--------------------|---------|-----------------------------------------------------------------|
| `CellSize`         | `6.dp`  | One frost cell. Smaller is finer and costlier                   |
| `INTRO_GROWTH`     | `14f`   | Growth speed while the glass first frosts over                  |
| `INTRO_SECONDS`    | `3.5f`  | How long the first frosting lasts before slowing to `regrowth`  |
| `STEP_SECONDS`     | `1/30`  | How often the grid is stepped, whatever the display rate        |
| `EDGE_SEED_CELLS`  | `3f`    | How far in from the edges frost grows from nothing              |

---

## How it works

1. **A grid of densities.** The glass is split into cells, each holding how frosted it is. Every
   frame a cell grows towards full frost at a rate set by its most frosted neighbour, plus a seed
   that is strong only near the edges — so frost spreads from frost, in fronts. A per-cell
   roughness keeps the fronts ragged.
2. **Wiping** stamps soft-edged circles along the finger's path, spaced closely enough that a fast
   swipe leaves no gaps.
3. **Drawing.** The grid is written into a tiny bitmap, one pixel per cell, and stretched over the
   content with bilinear filtering, which smooths the cells into soft edges. It masks the full-size
   ice-fern texture with `BlendMode.DstIn` inside its own layer, so only the frost is cut, never
   the content beneath.
4. **Reactions.** The winter scene asks `clearness(rect)` for a patch of glass over the moon, the
   sky, the cottage and the snowman, and starts each one when enough of its patch is clear.

---

## Notes

- Once the glass is fully frosted and nobody touches it, `FrostedGlass` stops stepping and stops
  redrawing until the next wipe or `reset()` — over static content it costs nothing at rest.
- On API 33+ the frost is one shader pass straight over the content. Older devices fall back to an
  offscreen layer, which looks the same and costs more.
- The demo scene is split into layers — landscape, cottage light, sky, snowman, snow — each in its
  own render layer with its own tick, so only what moves is redrawn. Things hidden behind frost
  stop animating, and the snow is drawn as three batches of points, one per flake size.
- The demo asks the display for 60 Hz while it is on screen (`LimitFrameRate`): snow looks the same
  and the phone does half the work.

- The texture is painted once per size on the calling thread; a very large `FrostedGlass` can
  stutter for a frame when it first appears.
- `FrostedGlass` consumes drags, so content under it should not rely on its own drag gestures.
