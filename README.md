# LiquidGlassTabBar-Android

English · [繁體中文](README.zh-TW.md) · [简体中文](README.zh-CN.md)

A bottom tab bar for Jetpack Compose in which the selected pill becomes a glass lens while you press it. Hold the pill and it lifts, blurs and bends whatever is behind the bar, gets a thin color fringe along its rim, and changes shape a little with the speed of your finger. Let go and it settles on the nearest tab. A plain tap makes the pill glide across to the new tab.

![Dragging the pill across the bar, then tapping a tab](docs/images/drag.gif)

![The bar with the pill held, in four versions](docs/images/styles.png)

Top row light, bottom row dark; the default style on the left, `clearStyle` on the right. Both pictures were captured from the [sample app](#sample-app) on an API 33 emulator.

The lens is drawn by an AGSL shader, so it needs Android 13 (API 33). The numbers behind the look and the motion are the 47 fields of one `LiquidGlassStyle` object. All of them, and how the size of the lens is worked out, are under [All parameters](#all-parameters).

## Requirements

This is what the library was built and run with. No older tool version has been tried.

| | Version |
|---|---|
| Android | `minSdk` 24, lens effect on API 33+; run on API 36 and 37 (phones) and API 32 to 35 (emulator) |
| Kotlin | 2.4.10 |
| Compose | BOM 2026.09.00 (Compose 1.12) |
| Android Gradle Plugin | 9.2.1 |
| Gradle | 9.5.0 |
| JDK | 17 bytecode, built on 21 |
| `compileSdk` | 37 |

The blur and refraction come from [Kyant0's backdrop library](https://github.com/Kyant0/AndroidLiquidGlass) 2.0.1, which is pulled in for you. That release is itself built against Compose 1.12 and Kotlin 2.4.10, so a project on older versions may fail to resolve.

## Install

From JitPack:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// app/build.gradle.kts
dependencies {
    implementation("com.github.kizaki-R:LiquidGlassTabBar-Android:v0.4.0")
}
```

JitPack shows the exact line for any tag at <https://jitpack.io/#kizaki-R/LiquidGlassTabBar-Android>.

Or from source: copy the `liquidglass` folder into your project (a git submodule works too) and include it. If Gradle cannot find the `com.android.library` plugin, declare it in the root build file next to your application plugin, with your own AGP version and `apply false`.

```kotlin
// settings.gradle.kts
include(":liquidglass")

// app/build.gradle.kts
dependencies {
    implementation(project(":liquidglass"))
}
```

## Quick start

```kotlin
@Composable
fun App() {
    var selected by remember { mutableIntStateOf(0) }
    val tint = if (isSystemInDarkTheme()) Color.White else Color.Black

    LiquidGlassScaffold(
        bar = {
            LiquidGlassTabBar(
                selectedIndex = selected,
                onTabSelected = { selected = it },
                tabsCount = 4,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            ) {
                listOf(
                    Icons.Outlined.Home to "Home",
                    Icons.Outlined.Search to "Search",
                    Icons.Outlined.Favorite to "Favorites",
                    Icons.Outlined.Person to "Profile",
                ).forEach { (icon, label) ->
                    LiquidGlassTab {
                        Icon(icon, contentDescription = label, tint = tint)
                    }
                }
            }
        },
    ) {
        MyScreen(selected) // draw edge to edge: it has to extend under the bar
    }
}
```

The imports are `io.github.kizaki_r.liquidglass.LiquidGlassScaffold`, `LiquidGlassTabBar` and `LiquidGlassTab`. The example uses Material 3's `Icon` and the icons from `androidx.compose.material:material-icons-core`; Material 3 does not expose that artifact, so add it if you copy the example. Any composable can sit inside a tab. Each tab tells accessibility services whether it is the selected one; its name comes from the `contentDescription` or text you put in it. A click from such a service goes through `onTabSelected` too, so a tab needs no click handler.

The scaffold records your screen so the bar has something to refract; that one wrapper is the whole setup. Two rules go with it. Put your real screen in the scaffold's content and let it run under the bar, because a screen that stops above the bar leaves the glass nothing to bend. And keep the bar in the `bar` slot, outside the content, or it would refract itself.

`tabsCount` is the number of slots in the bar. Each slot must take `Modifier.weight(1f)`, which `LiquidGlassTab` already does.

### A center button that is not a tab

Mark the slot with `isSelectable`. The pill skips it and the slot keeps its own click.

```kotlin
LiquidGlassTabBar(
    selectedIndex = selected,
    onTabSelected = { selected = it },
    tabsCount = 5,
    isSelectable = { it != 2 },
) {
    LiquidGlassTab { Icon(Icons.Outlined.Home, "Home", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Search, "Search", tint = tint) }
    Box(
        Modifier.weight(1f).fillMaxHeight().clickable { /* open the composer */ },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.Add, contentDescription = "New", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Favorite, "Favorites", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Person, "Profile", tint = tint) }
}
```

### Tapping the current tab again

`onTabSelected` is only called when the selection changes. For a tap on the tab that is already selected, pass `onTabReselected`; scrolling the list back to the top is the usual use. A drag that ends where it began does not count.

```kotlin
LiquidGlassTabBar(
    selectedIndex = selected,
    onTabSelected = { selected = it },
    onTabReselected = { scope.launch { listState.animateScrollToItem(0) } },
    tabsCount = 4,
) { /* ... */ }
```

### When a tab may not be opened

The pill follows `selectedIndex`, also when your app changes it by itself. If a selection should not go through, say because the user has to sign in first, leave `selectedIndex` as it is in `onTabSelected`. The pill then goes back after about half a second.

## Sample app

The `sample` folder is a small app with the bar over a scrolling list, a center button, and switches for the clear style and the dark theme.

```bash
./gradlew :sample:installDebug
```

## Changing the look

Start from the default style for your theme and override what you need.

```kotlin
val base = LiquidGlassDefaults.style(darkTheme)
val style = base.copy(
    metrics = base.metrics.copy(barHeight = 60.dp, pillHeight = 54.dp), // taller bar and pill
    lens = base.lens.copy(liftScaleX = 1.6f, liftScaleY = 1.5f, dispersion = 3.dp), // larger lens, thinner color fringe
    colors = base.colors.copy(panelColor = base.colors.panelColor.copy(alpha = 0.6f)), // more see-through bar
    motion = base.motion.copy(tapSlide = SpringConfig(0.85f, 300f)), // slower glide after a tap
)

LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = style) { /* ... */ }
```

Pass your app's own theme as `darkTheme`; it defaults to the system's, which is wrong if your app has an in-app switch. A style holds seven groups: `metrics`, `panel`, `lens`, `colors`, `motion`, `edge` and `legibility`. Copy the group from the style you start with, as above. A group built from scratch, such as `LiquidGlassLens(dispersion = 3.dp)`, puts every field you leave out back to the library default.

There is a second ready-made style. `LiquidGlassDefaults.clearStyle(darkTheme)` lets more of the content through the bar, and draws a dark line around the glass with a light band inside its top and bottom edges. Text behind the bar shows through as dark smudges, so check your icons over your own screens before you pick it.

```kotlin
LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = LiquidGlassDefaults.clearStyle(darkTheme)) { /* ... */ }
```

## All parameters

The same tables are in [docs/PARAMETERS.md](docs/PARAMETERS.md) if you want them on a page of their own.

<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->

Slider, switch, segmented control, buttons and glass surface: [docs/CONTROLS.md](docs/CONTROLS.md). Following the system's accessibility settings: [docs/PARAMETERS.md](docs/PARAMETERS.md#system-settings).

### How big the lens is

The lens has no width or height of its own. It is the resting pill, scaled up. The last column is a bar 344 dp wide with 5 slots and the default style.

| On screen | How it is worked out | Example |
|---|---|---|
| One slot | (bar width − 2 × `metrics.contentPadding`) ÷ `tabsCount` | 65.6 dp |
| Pill at rest | (slot + `metrics.pillExtraWidth`) × `metrics.pillHeight` | 75.6 × 48 dp |
| Lens while pressed | (pill width × `lens.liftScaleX`) × (pill height × `lens.liftScaleY`) | 107.4 × 67.2 dp |
| Icons inside the lens | `lens.tabLiftScale` × `lens.contentScale`, relative to the icons outside | 1.15× |
| Bar while pressed | width + `metrics.panelPressGrow`; the height grows by the same ratio | 356 × 55.9 dp |

To get a lens of a certain size, divide it by the pill's size. In this example a 120 × 72 dp lens needs `liftScaleX = 1.59f` and `liftScaleY = 1.5f`. Moving the pill quickly changes its size a little on top of that; see `motion.jellyLimit`.

### Parameters of the composables

#### `LiquidGlassTabBar`

| Parameter | Default | What it does |
|---|---|---|
| `selectedIndex` | required | Index of the selected slot, counted from 0. |
| `onTabSelected` | required | Called with the new index when the user picks another tab, by touch or through an accessibility service. Not called when your app changes `selectedIndex` itself. |
| `tabsCount` | required | Number of slots in the bar, including ones that are not tabs. |
| `modifier` | `Modifier` | Position and width of the bar. The bar fills the width it is given, so horizontal padding here makes it narrower. |
| `backdrop` | from `LiquidGlassScaffold` | The content the glass bends. Pass it only if you do not use the scaffold. |
| `darkTheme` | `isSystemInDarkTheme()` | Picks the default `style` and `accentColor`. Pass your app's own theme. |
| `style` | `LiquidGlassDefaults.style(darkTheme)` | Every value in the seven groups below. |
| `accentColor` | black in light, white in dark | Color of the icons and labels seen inside the lens. |
| `isSelectable` | every slot | Return `false` for a slot the pill should skip. |
| `onTabReselected` | does nothing | Called when the tab that is already selected is tapped. |
| `content` | required | The slots, from first to last. |

#### `LiquidGlassTab`

| Parameter | Default | What it does |
|---|---|---|
| `modifier` | `Modifier` | Applied to the slot. |
| `content` | required | Icon, label or anything else, stacked in a column. Their size and resting color are yours to set here. |

#### `LiquidGlassScaffold`

| Parameter | Default | What it does |
|---|---|---|
| `modifier` | `Modifier` | Applied to the whole screen. |
| `bar` | required | Where the tab bar goes. It is a `BoxScope`, so `Modifier.align` works. |
| `backgroundColor` | `Color.Unspecified` | The color behind `content`, where `content` does not draw one itself. It is only used for what the glass shows, not drawn on the screen. `Color.Unspecified` = the theme's window background, if that is a plain color and is not a light one while the system is in dark mode. |
| `content` | required | Your screen. It has to extend under the bar. |

### `LiquidGlassStyle`

The seven groups below make up `LiquidGlassStyle`, 47 fields in all. Lengths are dp on screen at full press.

#### Metrics (`metrics`)

Size and layout of the bar and the selection pill.

| Parameter | Default | What it does |
|---|---|---|
| `barHeight` | `54.dp` | Height of the glass bar. |
| `pillHeight` | `48.dp` | Height of the selection pill at rest. The lifted lens is this times `lens.liftScaleY`. |
| `contentPadding` | `8.dp` | Horizontal padding between the bar's edge and the first / last slot. |
| `pillInset` | `3.dp` | Minimum gap between the pill and the bar's edge when the pill is at the first / last slot. |
| `pillExtraWidth` | `10.dp` | How much wider the pill is than one slot. The lifted lens is that width times `lens.liftScaleX`. |
| `maxLensOverhang` | `14.dp` | How far the lifted lens may reach past the bar's edge when dragged to either end. |
| `maxRubberBand` | `3.dp` | How far the whole bar is pulled sideways (rubber band) when the finger goes past either end. |
| `panelPressGrow` | `12.dp` | How much wider the glass bar (and its invisible copy) grows while the lens is pressed. It scales uniformly, so it also gets a little taller. |

#### Panel (`panel`)

The frosted glass of the bar itself, not the lens.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `16.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `12.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `20.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

#### Lens (`lens`)

The lifted lens: the selection pill while it is pressed.

| Parameter | Default | What it does |
|---|---|---|
| `liftScaleX` | `1.42f` | Width of the lifted lens relative to the resting pill (higher = wider lens, 1 = no growth). |
| `liftScaleY` | `1.40f` | Height of the lifted lens relative to the resting pill (higher = taller lens, 1 = no growth). |
| `contentScale` | `0.92f` | Size of the bar's panel as seen inside the lens, relative to the bar outside it (shrunk about the lens center). |
| `tabLiftScale` | `1.25f` | Size of the tab icons / labels as seen inside the lens, relative to outside. What you actually see is this times `contentScale` (about 1.15x with the defaults). |
| `rimWidth` | `10.dp` | Width of the refracting band along the lens edge (measured inward from the edge). |
| `rimRefraction` | `6.dp` | How far inward the outermost rim pixel samples. On the tab bar, keep it well below ~8 dp: deeper than that it samples the bar's own panel instead of the content behind it, and the light along the rim looks "fixed". |
| `dispersionWidth` | `10.dp` | Width of the color-fringe band along the lens edge (fades out over its inner 40%). |
| `dispersion` | `4.5.dp` | Largest red-to-blue split of the color fringe, strongest toward the ends. 0 = no color fringe. |
| `innerShadowRadius` | `9.dp` | Blur radius of the inner shadow along the lens edge. |
| `innerShadowOffsetY` | `6.dp` | Vertical offset of that inner shadow (a top-lit bevel). |
| `innerShadowAlpha` | `0.6f` | Opacity of that inner shadow (0 = off). |

#### Colors (`colors`)

Colors and the theme-dependent opacity of the glass. The defaults differ for light and dark.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8 | `#0C0C0E` @ 0.9 | Color (with alpha) of the bar's glass surface. |
| `restingPillColor` | `black` @ 0.08 | `white` @ 0.1 | Color of the gray selection pill at rest. |
| `lensSeenBlur` | `6.dp` | `16.dp` | Blur of the bar as seen inside the lens; lower than the panel blur shows more of the content behind. |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | Multiplier on the panel's opacity as seen inside the lens; lower = the lens is more see-through. |
| `pressGlow` | `1f` | `0f` | Strength of the soft white glow that follows the finger while pressed (0 = off, 1 = full). |

In the default colors (here and in `clearStyle`), `panelColor` gets 0.95 opacity below API 31, where nothing can be blurred. A color you set yourself does not get this.

#### Motion (`motion`)

Timing and feel. Every spring is `SpringConfig(dampingRatio, stiffness)`: higher stiffness is faster, a damping ratio below 1 overshoots.

| Parameter | Default | What it does |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 450f)` | The pill sliding to the tapped tab. Lower stiffness = slower, more visible glide. |
| `follow` | `SpringConfig(1f, 1000f)` | The pill following the finger while dragging. |
| `pressGlow` | `SpringConfig(1f, 1000f)` | The glass effects (refraction, highlight, shadow) fading in when pressed. |
| `liftX` | `SpringConfig(0.6f, 250f)` | The lens growing wider when pressed. |
| `liftY` | `SpringConfig(0.7f, 250f)` | The lens growing taller when pressed. |
| `releaseGlow` | `SpringConfig(1f, 700f)` | The glass effects fading out on release. |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | The lens shrinking back to the resting pill on release. |
| `velocity` | `SpringConfig(0.5f, 300f)` | Smoothing of the finger velocity that drives the jelly stretch. |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | The bar settling back after being pulled past an end. |
| `jellyStretchX` | `0.75f` | Change in width per unit of velocity (larger = more jelly, 0 = off): wider toward later tabs, narrower toward earlier ones. |
| `jellyStretchY` | `0.25f` | Matching change in height per unit of velocity, in the opposite direction. |
| `jellyLimit` | `0.2f` | Cap on that deformation. 0.2 lets the lens get up to 25% wider or 17% narrower. Keep it below 1. |

#### Edge lines (`edge`)

Lines along the edge of the bar and of the lifted lens. Both are off by default; `LiquidGlassDefaults.clearStyle` turns them on.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

#### Legibility (`legibility`)

A minimum contrast between the tab labels and the glass behind them. Off by default. From Android 13 it is applied pixel by pixel after the blur; below that the panel is made more opaque.

| Parameter | Default | What it does |
|---|---|---|
| `minContrast` | `1f` | Lowest contrast (WCAG ratio, 1 to 21) between the labels and the glass behind them. 1 = off; 4.5 is level AA. The selected tab gets it as well: the glass under its pill is held to what the bar's `accentColor` needs, so the pill can be lighter or darker than the rest of the bar. |
| `labelColor` | `Color.Unspecified` | The color your unselected tab labels are drawn in. Unspecified = black in a light theme, white in a dark one. A color that cannot reach `minContrast` on any glass gets plain white or black behind it. |

### What `clearStyle` changes

`LiquidGlassDefaults.clearStyle(darkTheme)` differs from the default style in these fields only.

| Field | Light | Dark |
|---|---|---|
| `panel.blur` | `10.dp` | `10.dp` |
| `panel.saturation` | `1.5f` | `1.5f` |
| `colors.panelColor` | `#FAFAFA` @ 0.5 | `#121214` @ 0.76 |
| `colors.restingPillColor` | `black` @ 0.08 | `white` @ 0.07 |
| `colors.lensSeenBlur` | `4.dp` | `6.dp` |
| `edge.outlineAlpha` | `0.4f` | `0.6f` |
| `edge.lightAlpha` | `0.7f` | `0.3f` |

### What cannot be changed

There is no field for these: the capsule shape of the bar and the lens, the soft drop shadow and the thin highlight around both, the faint color fringe on the bar's own rim, the 1 dp gap between items in a tab, and the equal width of the slots.

<!-- end of parameters -->

## Using it with an AI coding assistant

The `skills/liquid-glass-tab-bar` folder is a Claude Code skill. It tells the assistant how to add the bar, which fields change which part of the look, and the mistakes to avoid.

For Claude Code, install it as a plugin:

```bash
claude plugin marketplace add kizaki-R/LiquidGlassTabBar-Android
claude plugin install liquid-glass-tab-bar@liquid-glass-tab-bar --scope user
```

For other agents, the [Skills CLI](https://skills.sh) reads the same folder:

```bash
npx skills add kizaki-R/LiquidGlassTabBar-Android -g
```

Or copy the folder into your project's `.claude/skills/` (or `~/.claude/skills/`) by hand. The two Claude Code commands installed the plugin on Claude Code 2.1.319 on Windows; the `npx skills` command has not been run.

## How it works

The bar is three layers.

1. The glass panel. A blurred, slightly refracted copy of the content behind the bar, with your tabs drawn on top.
2. A hidden copy of the panel and the tabs, recorded as a backdrop of its own. Nothing shows it except the lens.
3. The pill. At rest it is a gray capsule. When pressed it scales up to 1.42 × 1.40 of its size and looks through to the page and to the hidden copy. The copy is shrunk to 0.92 about the lens center, so around 8 dp of the real screen shows between the lens edge and the panel's edge.

Those 8 dp decide how deep the rim may sample. The backdrop library's own lens samples roughly 9 to 17 dp inward on screen, which always lands on the panel copy, so the light along the rim never reacted to the content behind it. The lens here is our own shader, adapted from the library's, and the default `lens.rimRefraction` of 6 dp stays inside it. Past about 8 dp it falls back to that fixed look.

The color fringe has its own width and strength in the shader and no longer depends on the refraction, because the refraction is close to zero where the panel's bright edge sits.

## Limits

- Android only. The lens needs API 33. On API 32 the code skips the lens shader and the pill is drawn as a plain translucent capsule without refraction or color fringe; that was run on an emulator in the light and dark themes. Below API 32 has not been run.
- Run on two phones, Android 16 (API 36) and Android 17 (API 37), and on x86_64 emulators for API 32 to 35. The emulators use software rendering, so they say nothing about frame rate. Performance on low-end devices has not been measured and no measurement is planned; if frame rate matters on your target devices, test there.
- The fringe is thin, and is easiest to see where the rim crosses a sharp edge in the content. Over flat color it is faint.
- Right-to-left layouts were run on one phone (API 37) and an API 33 emulator, in the light theme only.
- The selected state was read from the accessibility tree on a phone and an emulator. Clicks from an accessibility service are covered by tests on the JVM only. Neither has been tried with TalkBack speaking.
- Equal-width slots in one row. Badges, labels and similar belong in the tab content you pass in.

## Credits and license

Built on [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) by Kyant0 (backdrop 2.0.1, shapes 1.2.1). The drag animation, the interactive highlight, the drag gesture inspector and the refraction math of the lens shader are adapted from that project, which is Apache-2.0; [NOTICE](NOTICE) lists them.

Licensed under the [Apache License 2.0](LICENSE).
