# LiquidGlassTabBar-Android

English · [繁體中文](README.zh-TW.md) · [简体中文](README.zh-CN.md)

Glass components for Jetpack Compose. The main one is a bottom tab bar in which the selected pill becomes a glass lens while you press it. Hold the pill and it lifts, blurs and bends whatever is behind the bar, gets a thin color fringe along its rim, and changes shape a little with the speed of your finger. Let go and it settles on the nearest tab. A plain tap makes the pill glide across to the new tab. A slider, a switch, a segmented control, buttons and a panel share the same glass.

[Install](#install) · [Quick start](#quick-start) · [The other components](#the-other-components) · [Touch, keyboard and accessibility](#touch-keyboard-and-accessibility) · [Changing the look](#changing-the-look) · [All parameters](#all-parameters) · [Older Android versions](#older-android-versions) · [Limits](#limits) · [Changelog](CHANGELOG.md)

![Dragging the pill across the bar, then tapping a tab](docs/images/drag.gif)

![The bar with the pill held, in four versions](docs/images/styles.png)

Top row light, bottom row dark; the default style on the left, `clearStyle` on the right. Both pictures were captured from the [sample app](#sample-app) on an API 33 emulator.

## What is in it

| Component | What it is | Where it goes |
|---|---|---|
| [`LiquidGlassTabBar`](#quick-start), `LiquidGlassTab` | The bottom bar with the draggable lens, and one tab in it | `bar` slot of the scaffold |
| [`LiquidGlassScaffold`](#quick-start) | Wraps your screen and records it, so that the glass over it has something to bend | around the screen |
| [`LiquidGlassSlider`](#in-a-page) | A slider, continuous or with stops | in a page |
| [`LiquidGlassSwitch`](#in-a-page) | An on / off switch | in a page |
| [`LiquidGlassSegmentedControl`](#in-a-page) | A row of 2 to about 5 choices | in a page, or floating in the `bar` slot |
| [`LiquidGlassButton`](#floating-over-the-page), `LiquidGlassIconButton` | A capsule button for a label, a round one for an icon | `bar` slot; in a page it is a flat fill |
| [`LiquidGlassSurface`](#floating-over-the-page) | A still panel for a small floating group, such as a player bar | `bar` slot |

![Switch, slider and segmented control while held, and two buttons, in light and dark](docs/images/controls.png)

The switch, the slider and the segmented control are held in this picture; at rest they are solid. The buttons are in a page, so they are flat. It comes from the same app and emulator.

Every component except the scaffold and the single tab has a style with its sizes, colors, refraction and springs. [What you can adjust](#what-you-can-adjust) lists how many settings there are and which part of the look they cover; the tables under it have every one, with its default.

The lens is drawn by an AGSL shader, so it needs Android 13 (API 33). [Older versions](#older-android-versions) get a simpler look.

## Requirements

This is what the library was built and run with. No older tool version has been tried.

| | Version |
|---|---|
| Android | `minSdk` 24, lens effect on API 33+; `v0.4.0` was run on API 36 (phone) and API 33 (emulator), earlier versions also on API 37 (phone) and API 32, 34 and 35 (emulator) |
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

Use the tag exactly as it is written, with the `v`. This page describes `v0.4.0`; `v0.3.0` and earlier have the tab bar only. JitPack shows the exact line for any tag or commit at <https://jitpack.io/#kizaki-R/LiquidGlassTabBar-Android>.

Or from source: copy the `liquidglass` folder into your project (a git submodule works too) and include it. If Gradle cannot find the `com.android.library` plugin, declare it in the root build file next to your application plugin, with your own AGP version and `apply false`.

```kotlin
// settings.gradle.kts
include(":liquidglass")

// app/build.gradle.kts
dependencies {
    implementation(project(":liquidglass"))
}
```

### Updating from 0.3.0

- Delete the `onClick` argument of `LiquidGlassTab`. The old form still compiles, with a deprecation warning, and works as before.
- `onTabSelected` is called only when the user picks a tab. It is no longer called when your app changes `selectedIndex` itself; if you relied on that, move the work to where you change the index.
- If `selectedIndex` does not change after `onTabSelected`, the pill goes back after about half a second. It used to stay on the refused tab.
- Below Android 12 the default bar is 95% opaque. It was 80% in the light style and 90% in the dark one.

The [changelog](CHANGELOG.md) has the rest.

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

Everything in the library is in the package `io.github.kizaki_r.liquidglass`; this example imports `LiquidGlassScaffold`, `LiquidGlassTabBar` and `LiquidGlassTab` from it. The example uses Material 3's `Icon` and the icons from `androidx.compose.material:material-icons-core`; Material 3 does not expose that artifact, so add it if you copy the example. Any composable can sit inside a tab. Each tab tells accessibility services whether it is the selected one; its name comes from the `contentDescription` or text you put in it. A click from such a service goes through `onTabSelected` too, so a tab needs no click handler.

The scaffold records your screen so the bar has something to refract; that one wrapper is the whole setup. Two rules go with it. Put your real screen in the scaffold's content and let it run under the bar, because a screen that stops above the bar leaves the glass nothing to bend. And keep the bar in the `bar` slot: inside the content it finds no recording to use, and stops with an error that says so.

`tabsCount` is the number of slots in the bar. Each slot must take `Modifier.weight(1f)`, which `LiquidGlassTab` already does.

### Dialogs, scaling and backgrounds

- A dialog, popup or bottom sheet is a window of its own, where the recording does not line up. For glass in there, put another `LiquidGlassScaffold` inside that window.
- Do not scale the bar alone, for example with `Modifier.scale`: what it shows would no longer line up with the page. Animate the whole scaffold, or move the bar with an offset.
- Where your screen draws no background, the glass shows the theme's window background. If something else shows through there, pass its color as `backgroundColor`.
- If you build the layout by hand and pass `backdrop` yourself, never use a backdrop inside the content it records. The app crashes in native code.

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

## The other components

### In a page

The slider, the switch and the segmented control are solid until they are touched. Then the thumb lifts into a lens that bends the component's own track, so they need no scaffold.

```kotlin
@Composable
fun Settings(darkTheme: Boolean) {
    var volume by remember { mutableFloatStateOf(3f) }
    var sound by remember { mutableStateOf(true) }
    var view by remember { mutableIntStateOf(0) }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LiquidGlassSlider(
            value = volume,
            onValueChange = { volume = it },
            valueRange = 0f..5f,
            steps = 4, // stops at 1, 2, 3 and 4; leave it out for a continuous slider
            darkTheme = darkTheme,
        )
        LiquidGlassSwitch(checked = sound, onCheckedChange = { sound = it }, darkTheme = darkTheme)
        LiquidGlassSegmentedControl(
            selectedIndex = view,
            onSelectedIndexChange = { view = it },
            labels = listOf("List", "Grid", "Map"),
            darkTheme = darkTheme,
        )
    }
}
```

A slider can also fill from a point inside its range, and tell you when the finger lifts. A segment can hold an icon or anything else:

```kotlin
var balance by remember { mutableFloatStateOf(0f) }
LiquidGlassSlider(
    value = balance,
    onValueChange = { balance = it },
    onValueChangeFinished = { /* save the value once, not on every move */ },
    valueRange = -1f..1f,
    neutralValue = 0f, // the fill starts in the middle
)

var layout by remember { mutableIntStateOf(0) }
LiquidGlassSegmentedControl(
    selectedIndex = layout,
    onSelectedIndexChange = { layout = it },
    count = 2,
) { index ->
    if (index == 0) Icon(Icons.Outlined.Home, contentDescription = "Home", tint = tint)
    else Icon(Icons.Outlined.Place, contentDescription = "Nearby", tint = tint)
}
```

Your state decides. If you do not change it in the callback, the slider's thumb stays where it was, and the other two go back after about half a second.

### Floating over the page

Buttons and panels are glass in the `bar` slot of the scaffold, where they have the page behind them.

```kotlin
LiquidGlassScaffold(
    bar = {
        LiquidGlassIconButton(
            onClick = { /* scroll to the top */ },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
        ) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "To the top", tint = tint) }

        LiquidGlassSurface(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth()) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Now playing", Modifier.weight(1f), color = tint)
                LiquidGlassButton(onClick = { /* pause */ }) { Text("Pause", color = tint) }
            }
        }
    },
) { MyScreen(0) }
```

There is no glass on glass: a button on a panel, like this one, is flat. A segmented control in this slot floats too, with a frosted track. For the one action that should stand out, give the button a `tint`:

```kotlin
LiquidGlassButton(onClick = { /* save */ }, tint = Color(0xFF1668E3)) { Text("Save", color = Color.White) }
```

## Touch, keyboard and accessibility

| Component | Touch | Keyboard | Accessibility role |
|---|---|---|---|
| Tab bar | tap a tab, or press the bar and drag; the pill settles on the nearest tab | not yet | tab, selected or not |
| Slider | drag the thumb, drag sideways on the track, or tap it | left / right: one step, or 1% without `steps`; Page Up / Down: 10%, or one step if that is more; Home / End | a value in a range, which the service can set |
| Switch | tap, drag or flick | Enter, Space | switch |
| Segmented control | tap, or hold and drag sideways | not yet | radio button, selected or not |
| Buttons | tap; letting go outside cancels | Enter, Space | button |
| Surface | does nothing, but keeps touches from the page behind | | |

A vertical swipe that starts on the slider, the switch or the segmented control scrolls the page around it. The slider, the switch and the buttons draw a ring while they have keyboard focus. Icons need a `contentDescription`, or a tab or button has no name.

## Sample app

The `sample` folder is a small app with the bar over a scrolling list, a center button, and a page with the other components, where you can also turn on the clear style, the dark theme and the contrast limit for the labels. It is in English and in Traditional and Simplified Chinese.

```bash
./gradlew :sample:installDebug
```

## Changing the look

Start from the default style for your theme and override what you need. These are the fields people reach for first, for the tab bar:

| To change | Field | How |
|---|---|---|
| Size of the lens | `lens.liftScaleX`, `lens.liftScaleY` | relative to the pill at rest; 1 = no growth |
| How far the rim bends what is behind it | `lens.rimRefraction`, `lens.rimWidth` | keep `rimRefraction` below about 8 dp on the bar |
| Color fringe | `lens.dispersion`, `lens.dispersionWidth` | 0 = none |
| Size of the icons and the bar inside the lens | `lens.contentScale`, `lens.tabLiftScale` | 1 = as outside |
| How clear the inside of the lens is | `colors.lensSeenSurfaceAlpha`, `colors.lensSeenBlur` | lower = clearer |
| How frosted the bar is | `panel.blur` | 0 = no blur |
| How see-through the bar is | `colors.panelColor` | its alpha |
| How vivid the colors behind the bar are | `panel.saturation` | 1 = unchanged |
| Height of the bar and the pill | `metrics.barHeight`, `metrics.pillHeight` | in dp |
| Speed of the glide after a tap | `motion.tapSlide` | lower stiffness = slower |
| How fast the glass fades and the lens shrinks on release | `motion.releaseGlow`, `motion.releaseScale` | lower stiffness = slower |
| Jelly stretch | `motion.jellyStretchX`, `motion.jellyStretchY`, `motion.jellyLimit` | 0 = none |
| Dark outline and light band along the edge | `edge.outlineAlpha`, `edge.lightAlpha` | 0 = none |
| Contrast between the labels and the glass | `legibility.minContrast` | 1 = off, 4.5 = WCAG AA |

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

Two more things are off until you ask for them. `legibility` keeps a minimum contrast between the labels and the glass, whatever scrolls behind it. `adaptedTo` follows the system's contrast and "remove animations" settings.

```kotlin
val style = LiquidGlassDefaults.clearStyle(darkTheme)
    .copy(legibility = LiquidGlassLegibility(minContrast = 4.5f)) // at least 4.5:1, where the label color can reach it
    .adaptedTo(rememberLiquidGlassSystemSettings()) // more contrast, or no stretch, when the system asks for it

LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = style) { /* ... */ }
```

### The other components

They work the same way, each with its own style function: `sliderStyle`, `switchStyle`, `segmentedControlStyle`, `buttonStyle` and `surfaceStyle`.

```kotlin
val base = LiquidGlassDefaults.sliderStyle(darkTheme, accentColor = Color(0xFF34A853))
val style = base.copy(
    metrics = base.metrics.copy(trackHeight = 8.dp, thumbWidth = 44.dp), // thicker track, wider thumb
    lens = base.lens.copy(liftScaleX = 1.3f, dispersion = 0.dp), // smaller lens, no color fringe
)

LiquidGlassSlider(value = volume, onValueChange = { volume = it }, darkTheme = darkTheme, style = style)
```

The accent color is a parameter of `sliderStyle` and `switchStyle`. The segmented control takes `accentColor` in the call, and a button takes `tint`. `lens`, `motion`, `panel` and `edge` have the same fields everywhere; where a component has no use for one, its table says so.

## All parameters

The same tables are on pages of their own: [docs/PARAMETERS.md](docs/PARAMETERS.md) for the tab bar and the system settings, [docs/CONTROLS.md](docs/CONTROLS.md) for the other components.

<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->

### What you can adjust

Call parameters are what you pass to the composable. Style fields are the look and the motion: take the default style and change it with `copy`. Fields that have no effect on a component are not counted. The tables for the tab bar come first, then the other components, then the system settings.

| Component | Settings | What the style sets |
|---|---|---|
| `LiquidGlassTabBar` | call: 11<br>style: 47 fields | `metrics` (8): sizes and spacing<br>`panel` (4): blur, rim refraction and saturation of the frosted glass<br>`lens` (11): size of the lens, refraction, color fringe, inner shadow<br>`colors` (5): colors and opacity<br>`motion` (12): speed and bounce, jelly stretch<br>`edge` (5): dark outline, light band<br>`legibility` (2): contrast between the labels and the glass |
| `LiquidGlassTab` | call: 2 | It has no style. |
| `LiquidGlassScaffold` | call: 4 | It has no style. |
| `LiquidGlassSlider` | call: 10<br>style: 46 fields | `metrics` (10): sizes and spacing<br>`lens` (10): size of the lens, refraction, color fringe, inner shadow<br>`colors` (9): colors and opacity<br>`motion` (12): speed and bounce, jelly stretch<br>`edge` (5): dark outline, light band |
| `LiquidGlassSwitch` | call: 6<br>style: 45 fields | size and color of the track and thumb, shadows, disabled look (19)<br>`lens` (10): size of the lens, refraction, color fringe, inner shadow<br>`motion` (11): speed and bounce, jelly stretch<br>`edge` (5): dark outline, light band |
| `LiquidGlassSegmentedControl` | call: 10, or 9 with `labels`<br>style: 48 fields | track, capsule and labels: size, color, shadow (12)<br>`glassColors` (5): colors and opacity while floating<br>`panel` (4): blur, rim refraction and saturation of the frosted glass<br>`lens` (11): size of the lens, refraction, color fringe, inner shadow<br>`motion` (11): speed and bounce, jelly stretch<br>`edge` (5): dark outline, light band |
| `LiquidGlassButton`<br>`LiquidGlassIconButton` | call: 8<br>style: 28 fields | size, glass and tint, glow under the finger, disabled look (15)<br>`panel` (4): blur, rim refraction and saturation of the frosted glass<br>`edge` (5): dark outline, light band<br>`motion` (4): speed and bounce |
| `LiquidGlassSurface` | call: 5<br>style: 12 fields | corner radius, color of the glass (3)<br>`panel` (4): blur, rim refraction and saturation of the frosted glass<br>`edge` (5): dark outline, light band |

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

Size and layout of the bar and the selection pill. Class: `LiquidGlassMetrics`.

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

The frosted glass of the bar itself, not the lens. Class: `LiquidGlassPanel`.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `16.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `12.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `20.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

#### Lens (`lens`)

The lifted lens: the selection pill while it is pressed. Class: `LiquidGlassLens`.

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

Colors and the theme-dependent opacity of the glass. The defaults differ for light and dark. Class: `LiquidGlassColors`.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8 | `#0C0C0E` @ 0.9 | Color (with alpha) of the bar's glass surface. |
| `restingPillColor` | `black` @ 0.08 | `white` @ 0.1 | Color of the gray selection pill at rest. |
| `lensSeenBlur` | `6.dp` | `16.dp` | Blur of the bar as seen inside the lens; lower than the panel blur shows more of the content behind. |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | Multiplier on the panel's opacity as seen inside the lens; lower = the lens is more see-through. |
| `pressGlow` | `1f` | `0f` | Strength of the soft white glow that follows the finger while pressed (0 = off, 1 = full). |

In the default colors (here and in `clearStyle`), `panelColor` gets 0.95 opacity below API 31, where nothing can be blurred. A color you set yourself does not get this.

`LiquidGlassDefaults.colors(darkTheme)` returns these colors. `LiquidGlassColors` itself has no defaults, so start from that function and use `copy`.

#### Motion (`motion`)

Timing and feel. Every spring is `SpringConfig(dampingRatio, stiffness)`: higher stiffness is faster, a damping ratio below 1 overshoots. Class: `LiquidGlassMotion`.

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

Lines along the edge of the bar and of the lifted lens. Both are off by default; `LiquidGlassDefaults.clearStyle` turns them on. Class: `LiquidGlassEdge`.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

#### Legibility (`legibility`)

A minimum contrast between the tab labels and the glass behind them. Off by default. From Android 13 it is applied pixel by pixel after the blur; below that the panel is made more opaque. Class: `LiquidGlassLegibility`.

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

### Tables for the other components

Click a name to open its tables.

The tables show the values `LiquidGlassDefaults` gives each component. `lens`, `motion`, `panel`, `edge` and `glassColors` are the classes the tab bar uses too, so most of their descriptions are worded for it: read "bar" as the component's glass or track, "pill" as its thumb or capsule and "tab" as the choice it moves to. Change a group with `copy`, as in `style.lens.copy(...)`: a `lens`, `motion`, `panel` or `edge` built from scratch has the library's defaults, not the component's. Every spring is `SpringConfig(dampingRatio, stiffness)`: higher stiffness is faster, a damping ratio below 1 overshoots.

<details>
<summary><code>LiquidGlassSlider</code>: 10 call parameters, 46 style fields</summary>

A horizontal slider for use inside a page. At rest a capsule track with a solid thumb; while touched the thumb lifts into a clear lens that shows the track bent at its rim. It needs no backdrop: the lens refracts a copy of the slider's own track.

#### Parameters

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `value` | `Float` | required | Current value; the thumb always shows it, clamped to `valueRange`. |
| `onValueChange` | `(Float) -> Unit` | required | Called with the value the user asks for; update `value` in response. If you keep or change it, the thumb shows what you keep. |
| `modifier` | `Modifier` | `Modifier` | Position and width of the slider. |
| `enabled` | `Boolean` | `true` | false stops touch, keys and the accessibility action, and dims the slider. |
| `valueRange` | `ClosedFloatingPointRange<Float>` | `0f..1f` | Values at the two ends of the track. |
| `steps` | `Int` | `0` | Number of stops between the two ends; 0 = continuous. |
| `onValueChangeFinished` | `(() -> Unit)?` | `null` | Called once when a touch, key press or accessibility action ends, e.g. to save the value. A cancelled gesture calls it only if it had already changed the value. |
| `neutralValue` | `Float` | `valueRange.start` | Where the filled part starts; set it inside `valueRange` for a value that goes both ways. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassSliderStyle` | `LiquidGlassDefaults.sliderStyle(darkTheme)` | Every tunable value, see `LiquidGlassSliderStyle`. |

#### `LiquidGlassDefaults.sliderStyle`

| Parameter | Type | Light | Dark | What it does |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | required | required | Picks the light or the dark values. |
| `accentColor` | `Color` | `#007AFF` | `#0A84FF` | The filled part of the track, and the focus ring. |

#### `LiquidGlassSliderStyle`

##### `LiquidGlassSliderStyle.metrics` (`LiquidGlassSliderMetrics`)

Sizes of the track, thumb, ticks and shadows.

| Parameter | Default | What it does |
|---|---|---|
| `trackHeight` | `6.dp` | Height of the capsule track. |
| `thumbWidth` | `38.dp` | Width of the thumb at rest. The lifted lens is this times `lens.liftScaleX`. |
| `thumbHeight` | `24.dp` | Height of the thumb at rest. The lifted lens is this times `lens.liftScaleY`. |
| `tickSize` | `3.dp` | Diameter of the tick marks drawn when `steps` is above 0 (0 = no ticks). They are left out where stops are closer together than twice this. |
| `maxRubberBand` | `4.dp` | How far an end of the track gives when the finger drags past it. The track is inset by this much. |
| `focusRingWidth` | `2.dp` | Width of the ring inside the thumb while the slider has keyboard focus (0 = no ring). |
| `restingShadowRadius` | `6.dp` | Blur radius of the shadow under the resting thumb. |
| `restingShadowOffsetY` | `2.dp` | How far down the resting shadow sits. |
| `liftedShadowRadius` | `10.dp` | Blur radius of the shadow under the lifted lens. |
| `liftedShadowOffsetY` | `4.dp` | How far down the lifted shadow sits. |

##### `LiquidGlassSliderStyle.lens` (`LiquidGlassLens`)

The lifted thumb. `contentScale` is the size of the track as seen inside the lens (above 1 magnifies it), applied from Android 13; `tabLiftScale` is not used.

| Parameter | Default | What it does |
|---|---|---|
| `liftScaleX` | `1.5f` | Width of the lifted lens relative to the resting pill (higher = wider lens, 1 = no growth). |
| `liftScaleY` | `1.55f` | Height of the lifted lens relative to the resting pill (higher = taller lens, 1 = no growth). |
| `contentScale` | `1.25f` | Size of the track as seen inside the lens, relative to outside, scaled about the lens center (above 1 = magnified). |
| `rimWidth` | `11.dp` | Width of the refracting band along the lens edge (measured inward from the edge). |
| `rimRefraction` | `11.dp` | How far inward the outermost rim pixel samples. |
| `dispersionWidth` | `8.dp` | Width of the color-fringe band along the lens edge (fades out over its inner 40%). |
| `dispersion` | `3.dp` | Largest red-to-blue split of the color fringe, strongest toward the ends. 0 = no color fringe. |
| `innerShadowRadius` | `4.dp` | Blur radius of the inner shadow along the lens edge. |
| `innerShadowOffsetY` | `2.dp` | Vertical offset of that inner shadow (a top-lit bevel). |
| `innerShadowAlpha` | `0.3f` | Opacity of that inner shadow (0 = off). |

No effect on this component: `tabLiftScale`.

##### `LiquidGlassSliderStyle.colors` (`LiquidGlassSliderColors`)

Colors for the theme.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `accentColor` | `#007AFF` | `#0A84FF` | The filled part of the track, and the focus ring. |
| `trackColor` | `black` @ 0.12 | `white` @ 0.2 | The empty part of the track. |
| `thumbColor` | `white` | `white` | The thumb at rest. |
| `tickColor` | `black` @ 0.3 | `white` @ 0.45 | Tick marks on the empty part. |
| `accentTickColor` | `white` @ 0.75 | `white` @ 0.75 | Tick marks on the filled part. |
| `restingShadowColor` | `black` @ 0.2 | `black` @ 0.35 | Shadow under the resting thumb; its alpha is the strength. |
| `liftedShadowColor` | `black` @ 0.18 | `black` @ 0.4 | Shadow under the lifted lens; its alpha is the strength. |
| `disabledThumbColor` | `#F1F1F3` | `#7C7C82` | The thumb when the slider is disabled. Keep it opaque: the track runs on under the thumb. |
| `disabledAlpha` | `0.4f` | `0.4f` | Opacity of the track and the shadow when the slider is disabled. |

`LiquidGlassDefaults.sliderColors(darkTheme)` returns these colors. `LiquidGlassSliderColors` itself has no defaults, so start from that function and use `copy`.

##### `LiquidGlassSliderStyle.motion` (`LiquidGlassMotion`)

Timing: `tapSlide` is the glide to a tapped spot, `rubberBand` the track settling back; the lift, release, velocity and jelly values work as in the tab bar.

| Parameter | Default | What it does |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 450f)` | The pill sliding to the tapped tab. Lower stiffness = slower, more visible glide. |
| `follow` | `SpringConfig(1f, 1000f)` | The thumb is drawn at `value`, not moved by this spring. The spring measures its speed for the jelly stretch and times the release. |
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

##### `LiquidGlassSliderStyle.edge` (`LiquidGlassEdge`)

Lines along the edge of the lifted lens; they help it read on a plain background.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0.12f` | `0.5f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0.6f` | `0.35f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

</details>

<details>
<summary><code>LiquidGlassSwitch</code>: 6 call parameters, 45 style fields</summary>

An on / off switch. At rest it is a flat track with a solid thumb; while touched the thumb lifts into a clear lens that bends the track at its rim. It does not use the page backdrop, so it works anywhere, with or without `LiquidGlassScaffold`.

#### Parameters

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `checked` | `Boolean` | required | Whether the switch is on. The thumb follows it whenever it changes. |
| `onCheckedChange` | `((Boolean) -> Unit)?` | required | Called when the user turns the switch; update `checked` in response. If it has not changed about half a second later, the thumb goes back. Null makes the switch a display of its state only, without touch or semantics of its own, for a row that is `toggleable` itself. |
| `modifier` | `Modifier` | `Modifier` | Applied to the switch. |
| `enabled` | `Boolean` | `true` | false dims the switch and ignores touch. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassSwitchStyle` | `LiquidGlassDefaults.switchStyle(darkTheme)` | Every tunable value, see `LiquidGlassSwitchStyle`. |

#### `LiquidGlassDefaults.switchStyle`

| Parameter | Type | Light | Dark | What it does |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | required | required | Picks the light or the dark values. |
| `accentColor` | `Color` | `#1668E3` | `#2F81F7` | The track when on, and the focus ring. The defaults, like the track when off, have a contrast of at least 3:1 against the white thumb. |

#### `LiquidGlassSwitchStyle`

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `uncheckedTrackColor` | `#8E8E93` | `#636369` | Color of the track when off. The thumb's position mixes it with `checkedTrackColor`. |
| `checkedTrackColor` | `#1668E3` | `#2F81F7` | Color of the track when on: your accent color. |
| `focusRingColor` | `#1668E3` | `#2F81F7` | Color of the ring around the track while the switch has keyboard focus. |
| `thumbColor` | `white` | `white` | Color of the solid thumb. |
| `trackWidth` | `60.dp` | `60.dp` | Width of the track. |
| `trackHeight` | `28.dp` | `28.dp` | Height of the track. The touch target is never lower than 48 dp. |
| `thumbWidth` | `36.dp` | `36.dp` | Width of the resting thumb. It travels the track's width less this and the gap on both sides. |
| `thumbHeight` | `24.dp` | `24.dp` | Height of the resting thumb. Half of what the track is taller is the gap around it. |
| `shadowRadius` | `6.dp` | `6.dp` | Blur radius of the shadow under the resting thumb. |
| `shadowOffsetY` | `2.dp` | `2.dp` | How far down that shadow falls. |
| `shadowAlpha` | `0.28f` | `0.28f` | Opacity of that shadow (0 = off). |
| `liftedShadowRadius` | `14.dp` | `14.dp` | Blur radius of the shadow under the lifted lens. |
| `liftedShadowOffsetY` | `4.dp` | `4.dp` | How far down the lifted lens's shadow falls. |
| `liftedShadowAlpha` | `0.18f` | `0.18f` | Opacity of the lifted lens's shadow (0 = off). |
| `liftedThumbAlpha` | `0f` | `0f` | How much of `thumbColor` stays on the lifted lens (0 = clear glass). |
| `unrefractedThumbAlpha` | `0.45f` | `0.45f` | The same where there is no lens shader (below Android 13): the lifted thumb is see-through but does not bend. |
| `disabledAlpha` | `0.4f` | `0.4f` | Opacity of the track and the shadow when disabled. |
| `disabledThumbAlpha` | `0.85f` | `0.45f` | Opacity of the thumb when disabled. It needs more than the track to stay visible on a light one. |
| `focusRingWidth` | `2.dp` | `2.dp` | Width of the keyboard focus ring. |

##### `LiquidGlassSwitchStyle.lens` (`LiquidGlassLens`)

The lifted thumb. The lens is taller than the track, so its rim has to bend far enough to bring the track's color up to the edge: with less `rimRefraction` or a smaller `contentScale` the page shows above and below the track. `tabLiftScale` is not used here. `contentScale` sizes the track as seen through the lens, and only where the lens shader can hide the step to the track outside.

| Parameter | Default | What it does |
|---|---|---|
| `liftScaleX` | `1.5f` | Width of the lifted lens relative to the resting pill (higher = wider lens, 1 = no growth). |
| `liftScaleY` | `1.6f` | Height of the lifted lens relative to the resting pill (higher = taller lens, 1 = no growth). |
| `contentScale` | `1f` | Size of the track as seen inside the lens, relative to outside, scaled about the lens center (above 1 = magnified). |
| `rimWidth` | `10.dp` | Width of the refracting band along the lens edge (measured inward from the edge). |
| `rimRefraction` | `10.dp` | How far inward the outermost rim pixel samples. |
| `dispersionWidth` | `8.dp` | Width of the color-fringe band along the lens edge (fades out over its inner 40%). |
| `dispersion` | `1.5.dp` | Largest red-to-blue split of the color fringe, strongest toward the ends. 0 = no color fringe. |
| `innerShadowRadius` | `4.dp` | Blur radius of the inner shadow along the lens edge. |
| `innerShadowOffsetY` | `3.dp` | Vertical offset of that inner shadow (a top-lit bevel). |
| `innerShadowAlpha` | `0.3f` | Opacity of that inner shadow (0 = off). |

No effect on this component: `tabLiftScale`.

##### `LiquidGlassSwitchStyle.motion` (`LiquidGlassMotion`)

Timing and stretch. `tapSlide` moves the thumb on a tap or a change by the app; `rubberBand` is not used.

| Parameter | Default | What it does |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 500f)` | The pill sliding to the tapped tab. Lower stiffness = slower, more visible glide. |
| `follow` | `SpringConfig(1f, 1000f)` | The pill following the finger while dragging. |
| `pressGlow` | `SpringConfig(1f, 1000f)` | The glass effects (refraction, highlight, shadow) fading in when pressed. |
| `liftX` | `SpringConfig(0.7f, 350f)` | The lens growing wider when pressed. |
| `liftY` | `SpringConfig(0.75f, 350f)` | The lens growing taller when pressed. |
| `releaseGlow` | `SpringConfig(1f, 700f)` | The glass effects fading out on release. |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | The lens shrinking back to the resting pill on release. |
| `velocity` | `SpringConfig(0.5f, 300f)` | Smoothing of the finger velocity that drives the jelly stretch. |
| `jellyStretchX` | `0.75f` | Change in width per unit of velocity (larger = more jelly, 0 = off): wider toward later tabs, narrower toward earlier ones. |
| `jellyStretchY` | `0.25f` | Matching change in height per unit of velocity, in the opposite direction. |
| `jellyLimit` | `0.2f` | Cap on that deformation. 0.2 lets the lens get up to 25% wider or 17% narrower. Keep it below 1. |

No effect on this component: `rubberBand`.

##### `LiquidGlassSwitchStyle.edge` (`LiquidGlassEdge`)

Lines along the edge of the lifted lens, which keep it visible over a plain background.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0.2f` | `0.5f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `1f` | `1f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0.7f` | `0.35f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

</details>

<details>
<summary><code>LiquidGlassSegmentedControl</code>: 10, or 9 with <code>labels</code> call parameters, 48 style fields</summary>

A segmented control: a row of equal segments for closely related choices, such as a filter or a view mode.

In a page it needs nothing else. In `LiquidGlassScaffold`'s `bar` slot (or with any `backdrop` of what lies behind it) it floats: the track is frosted glass and the lens sees the page too.

#### Parameters: your own content

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `selectedIndex` | `Int` | required | Index of the chosen segment, from 0 until `count`. The capsule follows it whenever it changes. |
| `onSelectedIndexChange` | `(index: Int) -> Unit` | required | Called when the user picks another segment; update `selectedIndex` in response. If it has not changed to that segment about half a second later, the capsule goes back. Not called when the app changes `selectedIndex` itself, nor when the user picks the segment that is already chosen. |
| `count` | `Int` | required | Number of segments, meant for 2 to about 5. |
| `modifier` | `Modifier` | `Modifier` | Position and width of the control. If the width is left open, it is the number of segments times the widest one. |
| `enabled` | `Boolean` | `true` | A disabled control is dimmed and ignores touches and accessibility clicks. |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | The content behind a floating control; null for a control in the page. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassSegmentedControlStyle` | `LiquidGlassDefaults.segmentedControlStyle(darkTheme)` | Every tunable value. |
| `accentColor` | `Color` | `if (darkTheme) Color.White else Color.Black` | Color of the labels as seen inside the lens (use your normal label color for no change). |
| `content` | `@Composable (index: Int) -> Unit` | required | Draws the label or icon of one segment. It gets no clicks of its own. |

#### Parameters: text labels

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `selectedIndex` | `Int` | required | Index of the chosen segment, from 0 until `count`. The capsule follows it whenever it changes. |
| `onSelectedIndexChange` | `(index: Int) -> Unit` | required | Called when the user picks another segment; update `selectedIndex` in response. If it has not changed to that segment about half a second later, the capsule goes back. Not called when the app changes `selectedIndex` itself, nor when the user picks the segment that is already chosen. |
| `labels` | `List<String>` | required | One label per segment. |
| `modifier` | `Modifier` | `Modifier` | Position and width of the control. If the width is left open, it is the number of segments times the widest one. |
| `enabled` | `Boolean` | `true` | A disabled control is dimmed and ignores touches and accessibility clicks. |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | The content behind a floating control; null for a control in the page. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassSegmentedControlStyle` | `LiquidGlassDefaults.segmentedControlStyle(darkTheme)` | Every tunable value. |
| `accentColor` | `Color` | `if (darkTheme) Color.White else Color.Black` | Color of the labels as seen inside the lens (use your normal label color for no change). |

`LiquidGlassDefaults.segmentedControlStyle(darkTheme)` returns the default style.

#### `LiquidGlassSegmentedControlStyle`

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `trackColor` | `#767680` @ 0.14 | `#767680` @ 0.28 | Fill of the track when the control is in the page. |
| `thumbColor` | `white` | `#636368` | The solid capsule on the chosen segment when the control is in the page. |
| `thumbShadowColor` | `black` @ 0.14 | `black` @ 0.24 | Shadow under that capsule; transparent for none. |
| `labelColor` | `black` @ 0.88 | `white` @ 0.94 | Text color of the `labels` form of the control. Your own `content` picks its own colors. |
| `trackHeight` | `40.dp` | `40.dp` | Height of the drawn track. To the finger the control is never less than 48 dp high. |
| `thumbInset` | `3.dp` | `3.dp` | Gap between the resting capsule and the edge of the track. |
| `labelPadding` | `16.dp` | `16.dp` | Space at each side of a label. It sets the width of a control that is not given one. |
| `labelSize` | `14.sp` | `14.sp` | Text size of the `labels` form. |
| `thumbShadowRadius` | `4.dp` | `4.dp` | Blur of the resting capsule's shadow. Much more than the room around the capsule is cut off. |
| `thumbShadowOffsetY` | `1.dp` | `1.dp` | How far that shadow falls below the capsule. |
| `maxLensOverhang` | `8.dp` | `8.dp` | How far the lifted lens may reach past an end of the track. |
| `disabledAlpha` | `0.4f` | `0.4f` | Opacity of the capsule and labels (and of an in-page track) while disabled. |

##### `LiquidGlassSegmentedControlStyle.glassColors` (`LiquidGlassColors`)

A floating control (one with a backdrop): glass surface, resting capsule, press glow and view in the lens.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8 (0.95 below API 31) | `#242428` @ 0.78 (0.95 below API 31) | Color (with alpha) of the bar's glass surface. |
| `restingPillColor` | `black` @ 0.12 | `white` @ 0.2 | Color of the gray selection pill at rest. |
| `lensSeenBlur` | `6.dp` | `16.dp` | Blur of the bar as seen inside the lens; lower than the panel blur shows more of the content behind. |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | Multiplier on the panel's opacity as seen inside the lens; lower = the lens is more see-through. |
| `pressGlow` | `0f` | `0f` | Strength of the soft white glow that follows the finger while pressed (0 = off, 1 = full). |

##### `LiquidGlassSegmentedControlStyle.panel` (`LiquidGlassPanel`)

The frosted track of a floating control.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `16.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `10.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `14.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

##### `LiquidGlassSegmentedControlStyle.lens` (`LiquidGlassLens`)

The lifted capsule.

| Parameter | Default | What it does |
|---|---|---|
| `liftScaleX` | `1.2f` | Width of the lifted lens relative to the resting pill (higher = wider lens, 1 = no growth). |
| `liftScaleY` | `1.4f` | Height of the lifted lens relative to the resting pill (higher = taller lens, 1 = no growth). |
| `contentScale` | `0.94f` | Size of the bar's panel as seen inside the lens, relative to the bar outside it (shrunk about the lens center). |
| `tabLiftScale` | `1.18f` | Size of the segment labels as seen inside the lens, relative to outside. What you actually see is this times `contentScale`. |
| `rimWidth` | `9.dp` | Width of the refracting band along the lens edge (measured inward from the edge). |
| `rimRefraction` | `6.dp` | How far inward the outermost rim pixel samples. |
| `dispersionWidth` | `8.dp` | Width of the color-fringe band along the lens edge (fades out over its inner 40%). |
| `dispersion` | `3.dp` | Largest red-to-blue split of the color fringe, strongest toward the ends. 0 = no color fringe. |
| `innerShadowRadius` | `6.dp` | Blur radius of the inner shadow along the lens edge. |
| `innerShadowOffsetY` | `4.dp` | Vertical offset of that inner shadow (a top-lit bevel). |
| `innerShadowAlpha` | `0.4f` | Opacity of that inner shadow (0 = off). |

##### `LiquidGlassSegmentedControlStyle.motion` (`LiquidGlassMotion`)

Springs and jelly of the capsule. `rubberBand` is not used here.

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
| `jellyStretchX` | `0.5f` | Change in width per unit of velocity (larger = more jelly, 0 = off): wider toward later tabs, narrower toward earlier ones. |
| `jellyStretchY` | `0.2f` | Matching change in height per unit of velocity, in the opposite direction. |
| `jellyLimit` | `0.12f` | Cap on that deformation. 0.2 lets the lens get up to 25% wider or 17% narrower. Keep it below 1. |

No effect on this component: `rubberBand`.

##### `LiquidGlassSegmentedControlStyle.edge` (`LiquidGlassEdge`)

Lines along the edge of the lens and of a floating track.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

</details>

<details>
<summary><code>LiquidGlassButton</code>, <code>LiquidGlassIconButton</code>: 8 call parameters, 28 style fields</summary>

A floating glass button: a capsule for a label or an icon with a label. For a single icon use `LiquidGlassIconButton`.

It is meant to float over the page, so put it in `LiquidGlassScaffold`'s `bar` slot: it then refracts the page. Without a backdrop (used inside the page) it is a flat translucent fill. Do not place it on the tab bar or on a `LiquidGlassSurface`'s glass yourself; inside a `LiquidGlassSurface` it is flat on its own.

The round form of `LiquidGlassButton` for a single icon: `LiquidGlassButtonStyle.height` across. Give the icon a content description. A size in `modifier` makes it larger or smaller.

#### Parameters of `LiquidGlassButton`

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `onClick` | `() -> Unit` | required | Called on a tap, a keyboard activation or an activation by an accessibility service. |
| `modifier` | `Modifier` | `Modifier` | Applied to the button. |
| `enabled` | `Boolean` | `true` | false ignores clicks and dims the content; a tinted button shows `style.disabledTint`. |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | The content to refract; defaults to the one provided by `LiquidGlassScaffold`, null = flat. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassButtonStyle` | `LiquidGlassDefaults.buttonStyle(darkTheme)` | Every tunable value, see `LiquidGlassButtonStyle`. |
| `tint` | `Color` | `Color.Unspecified` | Colors the glass for the one prominent action; leave unspecified for clear glass. |
| `content` | `@Composable RowScope.() -> Unit` | required | A label, or an icon and a label, laid out in a row. It brings its own colors. |

#### Parameters of `LiquidGlassIconButton`

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `onClick` | `() -> Unit` | required | Called on a tap, a keyboard activation or an activation by an accessibility service. |
| `modifier` | `Modifier` | `Modifier` | Applied to the button. |
| `enabled` | `Boolean` | `true` | false ignores clicks and dims the content; a tinted button shows `style.disabledTint`. |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | The content to refract; defaults to the one provided by `LiquidGlassScaffold`, null = flat. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassButtonStyle` | `LiquidGlassDefaults.buttonStyle(darkTheme)` | Every tunable value, see `LiquidGlassButtonStyle`. |
| `tint` | `Color` | `Color.Unspecified` | Colors the glass for the one prominent action; leave unspecified for clear glass. |
| `content` | `@Composable () -> Unit` | required | The icon. Give it a content description. |

`LiquidGlassDefaults.buttonStyle(darkTheme)` returns the default style.

#### `LiquidGlassButtonStyle`

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `height` | `48.dp` | `48.dp` | Height of the button, and the diameter of the round one. Below 48 dp the touch target stays 48 dp. |
| `horizontalPadding` | `18.dp` | `18.dp` | Space between the ends of a capsule button and its content. |
| `contentSpacing` | `6.dp` | `6.dp` | Space between the items of the content, e.g. an icon and its label. |
| `glassColor` | `#FAFAFA` @ 0.62 (0.95 below API 31) | `#28282C` @ 0.72 (0.95 below API 31) | Color (with alpha) of the glass surface; lower alpha shows more of the page and is harder to read on. |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | Fill used instead of glass where there is no backdrop, i.e. for a button inside the page. |
| `tintAlpha` | `0.8f` | `0.8f` | Opacity of a tint over the glass; lower shows more of what is behind. |
| `glowColor` | `white` @ 0.85 | `white` @ 0.28 | Color (with alpha) of the light that spreads from the finger. |
| `tintGlowColor` | `white` @ 0.3 | `white` @ 0.3 | The same on a tinted button: fainter, so that a white label stays readable while the light is under it. |
| `pressShade` | `black` @ 0.09 | `white` @ 0.03 | Color (with alpha) laid over the whole button while pressed, so that the light also reads on light glass. |
| `glowRadius` | `72.dp` | `72.dp` | How far the light reaches once it has spread. |
| `pressGrow` | `6.dp` | `6.dp` | How much longer the longer side of the button gets while pressed; it scales as a whole. |
| `maxLean` | `5.dp` | `5.dp` | Farthest the button leans toward a dragged finger (0 = it stays put). |
| `disabledAlpha` | `0.38f` | `0.38f` | Opacity of the content of a disabled button. On a tinted one it fades less (1.6 times this) to stay legible. |
| `disabledTint` | `#8E8E93` @ 0.7 | `#636366` @ 0.8 | Color (with alpha) of a disabled tinted button, shown instead of its tint. |
| `focusColor` | `black` @ 0.75 | `white` @ 0.85 | Color of the ring shown while the button has keyboard focus. |

##### `LiquidGlassButtonStyle.panel` (`LiquidGlassPanel`)

The frosted glass over the page.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `10.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `10.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `16.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1.5f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

##### `LiquidGlassButtonStyle.edge` (`LiquidGlassEdge`)

Lines along the edge. Off by default.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

##### `LiquidGlassButtonStyle.motion` (`LiquidGlassMotion`)

Springs used by the button: `liftX` growing, `releaseScale` shrinking back, `follow` leaning and `rubberBand` springing back upright.

| Parameter | Default | What it does |
|---|---|---|
| `follow` | `SpringConfig(1f, 1000f)` | The button leaning toward the dragged finger. |
| `liftX` | `SpringConfig(0.6f, 250f)` | The button growing when pressed. |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | The button shrinking back on release. |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | The button springing back upright after leaning. |

No effect on this component: `tapSlide`, `pressGlow`, `liftY`, `releaseGlow`, `velocity`, `jellyStretchX`, `jellyStretchY`, `jellyLimit`.

</details>

<details>
<summary><code>LiquidGlassSurface</code>: 5 call parameters, 12 style fields</summary>

A still panel of frosted glass for a small floating group, such as a player bar. It does nothing when touched, but touches on it do not reach the page behind.

Put it in `LiquidGlassScaffold`'s `bar` slot so that it refracts the page; without a backdrop it is a flat translucent fill. There is no glass on glass: inside it `LocalLiquidGlassBackdrop` is null, so a `LiquidGlassButton` on it is flat.

#### Parameters

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `modifier` | `Modifier` | `Modifier` | Applied to the panel. |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | The content to refract; defaults to the one provided by `LiquidGlassScaffold`, null = flat. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassSurfaceStyle` | `LiquidGlassDefaults.surfaceStyle(darkTheme)` | Every tunable value, see `LiquidGlassSurfaceStyle`. |
| `content` | `@Composable BoxScope.() -> Unit` | required | What is on the panel. It brings its own padding and colors. |

`LiquidGlassDefaults.surfaceStyle(darkTheme)` returns the default style.

#### `LiquidGlassSurfaceStyle`

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `cornerRadius` | `Dp.Unspecified` | `Dp.Unspecified` | Corner radius of a rounded rectangle; `Dp.Unspecified` = a capsule. |
| `glassColor` | `#FAFAFA` @ 0.68 (0.95 below API 31) | `#242428` @ 0.78 (0.95 below API 31) | Color (with alpha) of the glass surface; lower alpha shows more of the page and is harder to read on. |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | Fill used instead of glass where there is no backdrop. |

##### `LiquidGlassSurfaceStyle.panel` (`LiquidGlassPanel`)

The frosted glass over the page.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `14.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `12.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `20.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1.5f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

##### `LiquidGlassSurfaceStyle.edge` (`LiquidGlassEdge`)

Lines along the edge. Off by default.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

</details>

### System settings

What the system's accessibility settings ask of glass. Android has no public "reduce transparency" setting; if your app has its own, set `contrast` to 1.

Nothing changes until you pass the settings to `adaptedTo`.

```kotlin
style = LiquidGlassDefaults.style(darkTheme).adaptedTo(rememberLiquidGlassSystemSettings())
```

#### `LiquidGlassSystemSettings`

| Parameter | Default | What it does |
|---|---|---|
| `contrast` | `0f` | How much more contrast was asked for, 0 to 1: color contrast (Android 14+), high contrast text (Android 16+). |
| `removeAnimations` | `false` | Animations are turned off. |

#### `rememberLiquidGlassSystemSettings()`

The `LiquidGlassSystemSettings` of this device, updated when they change.

#### `LiquidGlassStyle.adaptedTo`

This style adjusted to `settings`, and unchanged when they ask for nothing: more contrast makes the glass more opaque, the resting pill stronger and the edge stronger; without animations there is no jelly stretch and no rubber band. This is for the tab bar; the styles of the other controls have no such function yet.

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `settings` | `LiquidGlassSystemSettings` | required | What to adjust to, usually `rememberLiquidGlassSystemSettings()`. |

<!-- end of parameters -->

## Using it with an AI coding assistant

The `skills/liquid-glass-tab-bar` folder is a Claude Code skill. It tells the assistant how to add the bar and the other components, which fields change which part of the look, and the mistakes to avoid.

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

The slider, the switch and the segmented control use the same lens over a hidden copy of their own track. They build it at the first touch, which makes a page full of them cheaper to open.

## Older Android versions

The library installs from Android 7 (API 24), with the same components and parameters. Only the glass looks different:

| | Android 13 and later | Android 12 (API 31, 32) | Before Android 12 |
|---|---|---|---|
| Blur and saturation behind the glass | yes | yes | no; the default colors are 95% opaque instead |
| Bent rim and color fringe, on the lens and on panels | yes | no; the pill or thumb still lifts, as a plain translucent one | no |
| `legibility` | applied pixel by pixel | makes the whole panel more opaque | makes the whole panel more opaque |

The table comes from reading the code. Android 12 was run on an API 32 emulator only, with the tab bar of earlier versions, in light and dark; nothing older has been run.

## Limits

- Android only, and the lens needs API 33.
- `v0.4.0` was run on one phone with Android 16 (API 36) and on an API 33 emulator. The tab bar of earlier versions was also run on a phone with Android 17 (API 37) and on emulators for API 32, 34 and 35. The emulators use software rendering, so they say nothing about frame rate. Performance on low-end devices has not been measured and no measurement is planned; if frame rate matters on your target devices, test there.
- Judge the motion in a release build; debug builds of the sample skipped frames on nearly every tap. In the release build, on the Android 16 phone at 120 Hz, 7 of 30 taps on tabs did, with gaps of up to 25 ms. Most of them come when a new page is put together in a single frame, so a heavy page of your own can hold the pill up for longer.
- The tab bar and the segmented control cannot be operated with a keyboard yet, and `adaptedTo` is only there for the tab bar.
- The fringe is thin, and is easiest to see where the rim crosses a sharp edge in the content. Over flat color it is faint.
- The tab bar in a right-to-left layout was run on one phone (API 37) and an API 33 emulator, with `v0.3.0` and in the light theme only. The other components have not been run that way.
- The selected state was read from the accessibility tree on a phone and an emulator. Clicks from an accessibility service are covered by tests on the JVM only. Neither has been tried with TalkBack speaking.
- Equal-width slots in one row. Badges, labels and similar belong in the tab content you pass in.

## Building and testing

```bash
./gradlew :liquidglass:testDebugUnitTest :liquidglass:assembleRelease
```

The tests run on the JVM with Robolectric, so they need no device. Some compare pictures with the ones in `liquidglass/src/test/goldens`; after an intended change of the look, add `-Pgoldens=record` to write them anew.

The parameter tables here and in `docs/` come from the source code. After changing a parameter, a default or its comment, run `python tools/gen_params.py`. GitHub Actions runs the tests and checks the tables on every push to `main` and on pull requests.

## Credits and license

Built on [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) by Kyant0 (backdrop 2.0.1, shapes 1.2.1). The drag animation, the interactive highlight, the drag gesture inspector and the refraction math of the lens shader are adapted from that project, which is Apache-2.0; [NOTICE](NOTICE) lists them.

Licensed under the [Apache License 2.0](LICENSE).
