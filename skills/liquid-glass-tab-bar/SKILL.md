---
name: liquid-glass-tab-bar
description: Add the LiquidGlassTabBar-Android bottom tab bar (a draggable glass lens that refracts the content behind it, with a thin color fringe and jelly motion) to a Jetpack Compose app, and tune its size, refraction, color fringe, speed and colors. Use when the user asks for a liquid glass, glassmorphism or frosted bottom navigation bar, a draggable selection pill, or wants to change how an existing one looks or moves; also for the library's glass slider, switch, segmented control, buttons and panel.
---

# LiquidGlassTabBar-Android

A Compose bottom bar. The selected pill becomes a glass lens while pressed: it lifts, blurs and bends what is behind the bar, shows a thin color fringe on its rim and changes shape with finger speed. A tap glides the pill to the new tab. The library also has a slider, a switch, a segmented control, buttons and a panel with the same glass; see [The other components](#the-other-components). Android only.

Read `README.md` for the full picture, `docs/PARAMETERS.md` for every parameter of the bar, how the size of the lens is worked out and what cannot be changed, and `docs/CONTROLS.md` for every parameter of the other components. This file is the short version for adding it and the mistakes that cost time.

## Before you start

Check the project, because the library was built and run only with these versions: Kotlin 2.4.10, Compose BOM 2026.09.00 (Compose 1.12), AGP 9.2.1, Gradle 9.5.0, `compileSdk` 37, `minSdk` 24. v0.4.0 was run on a phone with Android 16 (API 36) and on an API 33 emulator; earlier versions of the bar also on a phone with Android 17 (API 37) and on emulators for API 32, 34 and 35. The lens shader needs API 33; on API 32 the code skips it and draws a plain translucent pill, below API 31 there is no blur either and the default glass is 95% opaque. Nothing below API 32 has been run. Performance on low-end devices has not been measured and no measurement is planned; if the user targets such devices, tell them to test there. Its dependency, Kyant0's backdrop 2.0.1, is built against Compose 1.12 and Kotlin 2.4.10, so an older Compose or Kotlin may not resolve. Tell the user if the project is older instead of working around it silently.

Ask where the library should come from if the user has not said: JitPack (`com.github.kizaki-R:LiquidGlassTabBar-Android:<version>`, repository `https://jitpack.io`), or the `liquidglass` module copied into the project and included with `include(":liquidglass")`.

This file describes v0.4.0 and later. Look at the [tags](https://github.com/kizaki-R/LiquidGlassTabBar-Android/tags) for the newest version and write the tag as it is, with the `v`. v0.3.0 and earlier have the bar only, and their `LiquidGlassTab` requires `onClick`.

## Adding it

1. Add the dependency. If the example uses Material icons, `material-icons-core` is a separate artifact that Material 3 does not expose.
2. Wrap the existing screen in `LiquidGlassScaffold`. The screen goes in the content lambda and keeps its own background.
3. Put `LiquidGlassTabBar` in the `bar` slot, aligned to the bottom, with `navigationBarsPadding()` and horizontal padding (20 dp looks right).
4. Fill the bar with `LiquidGlassTab { /* icon, optional label */ }`, one per slot, in `RowScope` order. It takes no click handler: touch and accessibility clicks both arrive in `onTabSelected`. The `onClick` form from 0.3 and earlier is deprecated; drop the argument.
5. Pass `selectedIndex`, `onTabSelected` and `tabsCount`. Pass `darkTheme` from the app's own theme state, not the system's, when the app has an in-app switch.
6. For a center action button that is not a tab, keep it in the row as a plain composable with `Modifier.weight(1f)` and set `isSelectable = { it != <index> }`. `tabsCount` still counts it.
7. To react to a tap on the tab that is already selected (scroll to top), pass `onTabReselected`. `onTabSelected` is not called for it.

```kotlin
LiquidGlassScaffold(
    bar = {
        LiquidGlassTabBar(
            selectedIndex = selected,
            onTabSelected = { selected = it },
            tabsCount = 4,
            darkTheme = darkTheme,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            items.forEach { item ->
                LiquidGlassTab { Icon(item.icon, item.label, tint = tint) }
            }
        }
    },
) { MyScreen() }
```

## The other components

| Component | Where it goes | State |
|---|---|---|
| `LiquidGlassSlider` | in a page | `value`, `onValueChange`, optional `valueRange`, `steps`, `neutralValue` |
| `LiquidGlassSwitch` | in a page | `checked`, `onCheckedChange` |
| `LiquidGlassSegmentedControl` | in a page, or floating in the `bar` slot | `selectedIndex`, `onSelectedIndexChange`, `labels` (or `count` and your own content) |
| `LiquidGlassButton`, `LiquidGlassIconButton` | `bar` slot; flat in a page | `onClick`, optional `tint` for the one prominent action |
| `LiquidGlassSurface` | `bar` slot | none; a still panel |

- The ones in a page are solid at rest and lift into glass while touched. They need no scaffold. A flat thumb at rest is correct, not a bug.
- They show the app's state. If the callback does not change it, the slider's thumb stays and the others go back after about half a second.
- No glass on glass: a button on a `LiquidGlassSurface` turns flat by itself. Do not put buttons on the tab bar.
- Each has its own style function in `LiquidGlassDefaults`: `sliderStyle`, `switchStyle`, `segmentedControlStyle`, `buttonStyle`, `surfaceStyle`. Change them with `copy`, like the bar's. `sliderStyle` and `switchStyle` take the `accentColor`; the segmented control has it as a parameter of the call.
- The tab bar and the segmented control cannot be operated with a keyboard yet, and `adaptedTo` exists only for the bar's style.

## Mistakes that cost time

- **The screen must run under the bar.** If content stops above the bar, or a `Scaffold` adds bottom padding to it, the glass has nothing to refract and looks like a flat gray pill. Draw edge to edge.
- **The bar is never inside the scaffold's content.** There it finds no backdrop and throws an `IllegalStateException`. Do not get around that by passing the backdrop in: glass inside the content it records crashes in native code.
- **A dialog, popup or bottom sheet needs its own `LiquidGlassScaffold`.** It is a separate window, where the recording of the screen does not line up.
- **Do not scale the bar alone**, for example with `Modifier.scale`. The content seen in the glass shifts. Animate the whole scaffold, or move the bar with an offset.
- **Every slot needs `Modifier.weight(1f)`.** `LiquidGlassTab` has it; a custom slot has to add it, or the pill lands in the wrong place.
- **`lens.rimRefraction` must stay well under about 8 dp.** Deeper than that the rim samples the bar's own panel instead of the content behind, and the light along the rim stops reacting to scrolling. It is the usual cause of "the glass looks fixed".
- **`colors` has no defaults.** Build it with `LiquidGlassDefaults.colors(darkTheme).copy(...)`, not `LiquidGlassColors(...)`. For the slider it is `LiquidGlassDefaults.sliderColors(darkTheme)`.
- **Building a group such as `LiquidGlassLens(...)` resets its other fields to the library defaults**, not to whatever the base style had. Use `base.copy(lens = base.lens.copy(...))`; with `clearStyle` this matters for `panel` and `edge` too.
- **`selectedIndex` must be updated in `onTabSelected`.** If it stays the same, the bar takes that as a refusal and the pill goes back after about half a second. That is also the way to block a tab on purpose, such as one that needs a sign-in.
- **Icon-only tabs need a `contentDescription`.** The tab reports whether it is selected, but its name comes from its content.
- **No lens below API 33.** Do not promise the effect on older devices.

## Tuning

Start from `LiquidGlassDefaults.style(darkTheme).copy(...)`. Map the user's wish to a field. The lens has no size field of its own: its width is the pill width (slot + `metrics.pillExtraWidth`) times `lens.liftScaleX`, its height `metrics.pillHeight` times `lens.liftScaleY`.

| The user says | Change | Default |
|---|---|---|
| lens too small / too big | `lens.liftScaleX`, `lens.liftScaleY` | 1.42, 1.40 |
| less or more rainbow edge | `lens.dispersion` (0 = off), `lens.dispersionWidth` | 4.5 dp, 10 dp |
| edge does not bend the background | `lens.rimRefraction`, `lens.rimWidth` | 6 dp, 10 dp |
| tap glide too fast or too slow | `motion.tapSlide` stiffness (lower is slower) | 450 |
| glass vanishes too abruptly on release | `motion.releaseGlow` stiffness (lower is slower) | 700 |
| lens shrinks back too fast or too slow | `motion.releaseScale` stiffness | 550 |
| more or less jelly stretch | `motion.jellyStretchX`, `motion.jellyLimit` | 0.75, 0.2 |
| bar too transparent or too opaque | `colors.panelColor` alpha | light 0.8, dark 0.9 |
| lens interior too clear or too frosted | `colors.lensSeenSurfaceAlpha`, `colors.lensSeenBlur` | light 0.68 and 6 dp, dark 1.0 and 16 dp |
| a clearer, more see-through glass with defined edges | start from `LiquidGlassDefaults.clearStyle(darkTheme)` instead of `style(darkTheme)` | off |
| dark outline or light rim stronger or weaker | `edge.outlineAlpha`, `edge.lightAlpha` (0 = off) | 0, 0 |
| content behind the bar more vivid | `panel.saturation` | 1 |
| bar taller or shorter | `metrics.barHeight`, `metrics.pillHeight` | 54 dp, 48 dp |
| labels hard to read over busy content | `legibility.minContrast` (4.5 = WCAG AA) | 1, off |
| follow the system's contrast and "remove animations" settings | `style.adaptedTo(rememberLiquidGlassSystemSettings())` | off |
| tabs inside the lens look too big or small | `lens.tabLiftScale`, `lens.contentScale` | 1.25, 0.92 |

Change one field at a time and look at the result before changing the next. Springs are `SpringConfig(dampingRatio, stiffness)`; a damping ratio under 1 overshoots.

## Checking the result

Build and run on a device or an API 33+ emulator. Judge smoothness in a release build only: debug builds of the sample skipped frames on nearly every tap. Put high-contrast content behind the bar (photos, a dark chart), press and hold the pill, drag it across the bar and take a screenshot while it is lifted. A correct result shows the content behind the bar bent at the lens rim and softened inside it, with the tab icons still crisp. A flat gray lens means the content is not running under the bar or the rim samples too deep. Check light and dark themes, and check that the resting bar looks the same as before the change.
