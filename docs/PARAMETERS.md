# Parameter reference

Language: English · [繁體中文](PARAMETERS.zh-TW.md) · [简体中文](PARAMETERS.zh-CN.md)

Everything you can adjust in `LiquidGlassTabBar`, generated from the source code.

The other components are in [CONTROLS.md](CONTROLS.md). [System settings](#system-settings) are at the end of this page.

## How big the lens is

The lens has no width or height of its own. It is the resting pill, scaled up. The last column is a bar 344 dp wide with 5 slots and the default style.

| On screen | How it is worked out | Example |
|---|---|---|
| One slot | (bar width − 2 × `metrics.contentPadding`) ÷ `tabsCount` | 65.6 dp |
| Pill at rest | (slot + `metrics.pillExtraWidth`) × `metrics.pillHeight` | 75.6 × 48 dp |
| Lens while pressed | (pill width × `lens.liftScaleX`) × (pill height × `lens.liftScaleY`) | 107.4 × 67.2 dp |
| Icons inside the lens | `lens.tabLiftScale` × `lens.contentScale`, relative to the icons outside | 1.15× |
| Bar while pressed | width + `metrics.panelPressGrow`; the height grows by the same ratio | 356 × 55.9 dp |

To get a lens of a certain size, divide it by the pill's size. In this example a 120 × 72 dp lens needs `liftScaleX = 1.59f` and `liftScaleY = 1.5f`. Moving the pill quickly changes its size a little on top of that; see `motion.jellyLimit`.

## Parameters of the composables

### `LiquidGlassTabBar`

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

### `LiquidGlassTab`

| Parameter | Default | What it does |
|---|---|---|
| `modifier` | `Modifier` | Applied to the slot. |
| `content` | required | Icon, label or anything else, stacked in a column. Their size and resting color are yours to set here. |

### `LiquidGlassScaffold`

| Parameter | Default | What it does |
|---|---|---|
| `modifier` | `Modifier` | Applied to the whole screen. |
| `bar` | required | Where the tab bar goes. It is a `BoxScope`, so `Modifier.align` works. |
| `backgroundColor` | `Color.Unspecified` | The color behind `content`, where `content` does not draw one itself. It is only used for what the glass shows, not drawn on the screen. `Color.Unspecified` = the theme's window background, if that is a plain color and is not a light one while the system is in dark mode. |
| `content` | required | Your screen. It has to extend under the bar. |

## `LiquidGlassStyle`

The seven groups below make up `LiquidGlassStyle`, 47 fields in all. Lengths are dp on screen at full press.

### Metrics (`metrics`)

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

### Panel (`panel`)

The frosted glass of the bar itself, not the lens. Class: `LiquidGlassPanel`.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `16.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `12.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `20.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

### Lens (`lens`)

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

### Colors (`colors`)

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

### Motion (`motion`)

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

### Edge lines (`edge`)

Lines along the edge of the bar and of the lifted lens. Both are off by default; `LiquidGlassDefaults.clearStyle` turns them on. Class: `LiquidGlassEdge`.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

### Legibility (`legibility`)

A minimum contrast between the tab labels and the glass behind them. Off by default. From Android 13 it is applied pixel by pixel after the blur; below that the panel is made more opaque. Class: `LiquidGlassLegibility`.

| Parameter | Default | What it does |
|---|---|---|
| `minContrast` | `1f` | Lowest contrast (WCAG ratio, 1 to 21) between the labels and the glass behind them. 1 = off; 4.5 is level AA. The selected tab gets it as well: the glass under its pill is held to what the bar's `accentColor` needs, so the pill can be lighter or darker than the rest of the bar. |
| `labelColor` | `Color.Unspecified` | The color your unselected tab labels are drawn in. Unspecified = black in a light theme, white in a dark one. A color that cannot reach `minContrast` on any glass gets plain white or black behind it. |

## What `clearStyle` changes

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

## What cannot be changed

There is no field for these: the capsule shape of the bar and the lens, the soft drop shadow and the thin highlight around both, the faint color fringe on the bar's own rim, the 1 dp gap between items in a tab, and the equal width of the slots.

## System settings

What the system's accessibility settings ask of glass. Android has no public "reduce transparency" setting; if your app has its own, set `contrast` to 1.

Nothing changes until you pass the settings to `adaptedTo`.

```kotlin
style = LiquidGlassDefaults.style(darkTheme).adaptedTo(rememberLiquidGlassSystemSettings())
```

### `LiquidGlassSystemSettings`

| Parameter | Default | What it does |
|---|---|---|
| `contrast` | `0f` | How much more contrast was asked for, 0 to 1: color contrast (Android 14+), high contrast text (Android 16+). |
| `removeAnimations` | `false` | Animations are turned off. |

### `rememberLiquidGlassSystemSettings()`

The `LiquidGlassSystemSettings` of this device, updated when they change.

### `LiquidGlassStyle.adaptedTo`

This style adjusted to `settings`, and unchanged when they ask for nothing: more contrast makes the glass more opaque, the resting pill stronger and the edge stronger; without animations there is no jelly stretch and no rubber band. This is for the tab bar; the styles of the other controls have no such function yet.

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `settings` | `LiquidGlassSystemSettings` | required | What to adjust to, usually `rememberLiquidGlassSystemSettings()`. |
