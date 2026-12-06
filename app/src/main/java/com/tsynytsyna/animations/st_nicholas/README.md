# St. Nicholas 🎁

Night outside a window, and on the sill a red boot with a fur cuff, so full that a candy cane and
a lollipop poke out of the top. Tap the boot and it crouches, hops and throws out a fountain of
what St. Nicholas left: sweets, mandarins, chocolate coins, star cookies, bells, little stockings,
gift boxes and a gingerbread St. Nicholas. They tumble onto the sill, bounce, roll and pile up.
The second hop is the jackpot, and **Happy St. Nicholas Day** gathers in the window.

## Preview

![St. Nicholas Preview](StNicholas.gif)

---

## Overview

- **The boot** hops with a deep crouch, a stretching leap and a squash on landing. At the top of
  the leap light pours out of it — a glow and a fan of soft rays — and the treats leave one after
  another, each popping up to size with a little overshoot.
- **The jackpot.** The second hop is bigger: a higher leap, a brighter flash, sixteen treats in a
  rush and a shower of gold over the whole window.
- **Treats** are circles with gravity, bounces off the sill and the boot, and collisions with each
  other. On the sill a treat's spin follows its speed, so it rolls instead of sliding. They trail
  gold glints in the air and sparkle where they land.
- **The greeting** is the same technique as Happy Birthday and Thanksgiving: the text is
  rasterised offscreen, its pixels are sampled, and each sample becomes a dot that rises out of
  the boot or off the sill to its place in a letter before the dots fuse into snow-white lettering
  with a frosty glow.
- **The window** has its own quiet life: twinkling stars, a moon, snowy rooftops with lit windows
  and falling snow.

---

## Files

| File                     | Contains                                                                  |
|--------------------------|---------------------------------------------------------------------------|
| `StNicholasDemo.kt`      | The screen: scene assembly, frame loop, the gesture, draw order           |
| `Boot.kt`                | `Boot` state: hops, the jackpot, throwing, treat physics, glints          |
| `SillGeometry.kt`        | `SillGeometry` proportions and collision boxes, colours                   |
| `SceneDrawing.kt`        | The window, the sill, the boot, its flash and the glints                  |
| `TreatDrawing.kt`        | Every treat, from the sweet to the gingerbread St. Nicholas               |
| `StNicholasGreeting.kt`  | `GreetingDot`, `Greeting`, the raster-and-sample build, and the reveal    |

---

## Usage

```kotlin
StNicholasDemo(Modifier)
```

The composable fills its parent and paints its own background, so it is meant to sit at the root
of a screen. It draws edge to edge, under the system bars — pair it with transparent bars:

```kotlin
enableEdgeToEdge(
    statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
)
```

Everything is sized from the canvas, so there is nothing to configure per device.

| Gesture          | What happens                                          |
|------------------|-------------------------------------------------------|
| Tap the boot     | It hops and throws out treats; once empty, it refills |
| Tap a treat      | It jumps                                              |
| Drag on the sill | Brush the treats aside                                |

---

## Parameters

**Boot** — `Boot.kt`

| Parameter          | Default | Effect                                                    |
|--------------------|---------|-----------------------------------------------------------|
| `TREATS_IN_BOOT`   | `40`    | Treats in a full boot                                     |
| `TREATS_PER_HOP`   | `6`     | Treats an ordinary hop throws out                         |
| `THROW_INTERVAL`   | `0.05f` | Seconds between treats in one hop                         |
| `HOP_SECONDS`      | `0.64f` | Length of a hop, crouch to landing                        |
| `JACKPOT_HOP`      | `2`     | Which hop is the jackpot                                  |
| `JACKPOT_TREATS`   | `16`    | Treats the jackpot throws out                             |
| `GREETING_DELAY`   | `0.9f`  | Seconds after the jackpot before the greeting starts      |

**Treats** — `Boot.kt`

| Parameter          | Default | Effect                                                    |
|--------------------|---------|-----------------------------------------------------------|
| `TREAT_SIZE`       | `0.85f` | Scale of every treat, so forty fit on the sill            |
| `GRAVITY`          | `3200f` | In px/s² on a 1080 px wide screen                         |
| `BOUNCE`           | `0.35f` | Restitution off the sill, the walls and the boot          |
| `TREAT_BOUNCE`     | `0.2f`  | Restitution between treats                                |
| `ROLLING_FRICTION` | `2.5f`  | How quickly a treat on the sill slows down                |

**Greeting** — `StNicholasGreeting.kt`

| Parameter          | Default   | Effect                                                    |
|--------------------|-----------|-----------------------------------------------------------|
| `GREETING`         | two lines | The words                                                 |
| `GREETING_SECONDS` | `2.6f`    | From the first dot leaving to solid lettering             |
| `SAMPLE_STEP`      | `3`       | Sampling stride in raster px. **Quadratic** in dot count  |
| `VERTICAL_ANCHOR`  | `0.26f`   | Fraction of the height the greeting is centred on         |
| `Palette`          | five stops | Snow white and ice blue, so the boot stays the one red   |

---

## How it works

1. **One gesture.** A single `awaitEachGesture` loop: a touch that barely moves is a tap — on the
   boot it hops, on a treat it flicks it up — and anything longer brushes the treats under the
   finger with its velocity.
2. **The hop.** `hopPose` turns the time since the tap into a lift and a squash: a crouch that
   eases in, a sine-shaped leap that stretches the boot, and a small squash as it lands. The
   treats start leaving at `THROW_AT`, one every `THROW_INTERVAL`, from just inside the cuff.
3. **Physics.** Every frame is split into four substeps. Each treat falls, bounces off the sill,
   the screen edges and the boot's two collision boxes, then every pair of treats is pushed apart
   and exchanges an impulse along the line between their centres. Forty treats make 780 pairs —
   cheap enough to do by brute force.
4. **The greeting.** The text is laid out twice with every dimension a fraction of the width — at
   half size for the raster, at full size for the final glyphs — so both land on the same pixels.
   Each sampled pixel becomes a dot born at the boot's opening or on the sill, flying on an
   `EaseOutCubic` with a sideways bulge. Over the last 15% the dots fade out and the real
   lettering fades in.

---

## Notes

- The window, the boot and the treats are redrawn from paths every frame. That is fine for forty
  treats; for many more, paint each kind once into an `ImageBitmap`, as the Thanksgiving feathers
  are.
- A refill clears the sill at once, so it is a reset rather than an animation.
- The greeting raster is built on the calling thread during composition, once per size.
