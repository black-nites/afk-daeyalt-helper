# AFK Daeyalt Helper

Blacks out the screen while mining daeyalt essence in the Darkmeyer basement mine, and
pauses the instant you click something other than the active rock, or the rock you're on
actually moves to a different one of the three spots.

The active rock spawns fresh wherever it's currently active, and stays for a guaranteed
92 ticks (55.2s) before it can move at any tick up to tick 110 (66s) -- a real timed
window, tracked from the rock's own spawn/despawn rather than guessed.

Once paused, the screen only comes back on when a real Mining XP gain confirms you're
mining again -- clicking back onto a rock alone doesn't resume it.

## Settings

- **Display Mode**: show estimated time remaining, ticks remaining, both, or neither.
- **Appearance**: blackout color/opacity, and an optional tick-cycle pie that fills up
  toward the rock's move deadline.
- **Font**: family, size, color, style.
- **Flash Alert**: flashes the text in the last few seconds before the rock is guaranteed
  to have moved.
- **Timing**: delay before the overlay shows up, and how long to wait while paused before
  fully forgetting the tracked rock.

## Building / testing locally

```
./gradlew runClient
```

Requires a local RuneLite/plugin-hub Gradle setup (`net.runelite:client`) on the
classpath, same as any other external RuneLite plugin.

## Author

Sketti
