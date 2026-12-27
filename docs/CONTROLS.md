# Parameter reference: other components

Language: English · [繁體中文](CONTROLS.zh-TW.md) · [简体中文](CONTROLS.zh-CN.md)

Everything you can adjust in the slider, switch, segmented control, buttons and glass surface, generated from the source code. The tab bar is in [PARAMETERS.md](PARAMETERS.md).

The tables show the values `LiquidGlassDefaults` gives each component. `lens`, `motion`, `panel`, `edge` and `glassColors` are the classes the tab bar uses too, so most of their descriptions are worded for it: read "bar" as the component's glass or track, "pill" as its thumb or capsule and "tab" as the choice it moves to. Change a group with `copy`, as in `style.lens.copy(...)`: a `lens`, `motion`, `panel` or `edge` built from scratch has the library's defaults, not the component's. Every spring is `SpringConfig(dampingRatio, stiffness)`: higher stiffness is faster, a damping ratio below 1 overshoots.

- [`LiquidGlassSlider`](#liquidglassslider)
- [`LiquidGlassSwitch`](#liquidglassswitch)
- [`LiquidGlassSegmentedControl`](#liquidglasssegmentedcontrol)
- [`LiquidGlassButton`, `LiquidGlassIconButton`](#liquidglassbutton-liquidglassiconbutton)
- [`LiquidGlassSurface`](#liquidglasssurface)

## `LiquidGlassSlider`

A horizontal slider for use inside a page. At rest a capsule track with a solid thumb; while touched the thumb lifts into a clear lens that shows the track bent at its rim. It needs no backdrop: the lens refracts a copy of the slider's own track.

### Parameters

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

### `LiquidGlassDefaults.sliderStyle`

| Parameter | Type | Light | Dark | What it does |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | required | required | Picks the light or the dark values. |
| `accentColor` | `Color` | `#007AFF` | `#0A84FF` | The filled part of the track, and the focus ring. |

### `LiquidGlassSliderStyle`

#### `LiquidGlassSliderStyle.metrics` (`LiquidGlassSliderMetrics`)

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

#### `LiquidGlassSliderStyle.lens` (`LiquidGlassLens`)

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

#### `LiquidGlassSliderStyle.colors` (`LiquidGlassSliderColors`)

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

#### `LiquidGlassSliderStyle.motion` (`LiquidGlassMotion`)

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

#### `LiquidGlassSliderStyle.edge` (`LiquidGlassEdge`)

Lines along the edge of the lifted lens; they help it read on a plain background.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0.12f` | `0.5f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0.6f` | `0.35f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

## `LiquidGlassSwitch`

An on / off switch. At rest it is a flat track with a solid thumb; while touched the thumb lifts into a clear lens that bends the track at its rim. It does not use the page backdrop, so it works anywhere, with or without `LiquidGlassScaffold`.

### Parameters

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `checked` | `Boolean` | required | Whether the switch is on. The thumb follows it whenever it changes. |
| `onCheckedChange` | `((Boolean) -> Unit)?` | required | Called when the user turns the switch; update `checked` in response. If it has not changed about half a second later, the thumb goes back. Null makes the switch a display of its state only, without touch or semantics of its own, for a row that is `toggleable` itself. |
| `modifier` | `Modifier` | `Modifier` | Applied to the switch. |
| `enabled` | `Boolean` | `true` | false dims the switch and ignores touch. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassSwitchStyle` | `LiquidGlassDefaults.switchStyle(darkTheme)` | Every tunable value, see `LiquidGlassSwitchStyle`. |

### `LiquidGlassDefaults.switchStyle`

| Parameter | Type | Light | Dark | What it does |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | required | required | Picks the light or the dark values. |
| `accentColor` | `Color` | `#1668E3` | `#2F81F7` | The track when on, and the focus ring. The defaults, like the track when off, have a contrast of at least 3:1 against the white thumb. |

### `LiquidGlassSwitchStyle`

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

#### `LiquidGlassSwitchStyle.lens` (`LiquidGlassLens`)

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

#### `LiquidGlassSwitchStyle.motion` (`LiquidGlassMotion`)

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

#### `LiquidGlassSwitchStyle.edge` (`LiquidGlassEdge`)

Lines along the edge of the lifted lens, which keep it visible over a plain background.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0.2f` | `0.5f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `1f` | `1f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0.7f` | `0.35f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

## `LiquidGlassSegmentedControl`

A segmented control: a row of equal segments for closely related choices, such as a filter or a view mode.

In a page it needs nothing else. In `LiquidGlassScaffold`'s `bar` slot (or with any `backdrop` of what lies behind it) it floats: the track is frosted glass and the lens sees the page too.

### Parameters: your own content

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

### Parameters: text labels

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

### `LiquidGlassSegmentedControlStyle`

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

#### `LiquidGlassSegmentedControlStyle.glassColors` (`LiquidGlassColors`)

A floating control (one with a backdrop): glass surface, resting capsule, press glow and view in the lens.

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8 (0.95 below API 31) | `#242428` @ 0.78 (0.95 below API 31) | Color (with alpha) of the bar's glass surface. |
| `restingPillColor` | `black` @ 0.12 | `white` @ 0.2 | Color of the gray selection pill at rest. |
| `lensSeenBlur` | `6.dp` | `16.dp` | Blur of the bar as seen inside the lens; lower than the panel blur shows more of the content behind. |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | Multiplier on the panel's opacity as seen inside the lens; lower = the lens is more see-through. |
| `pressGlow` | `0f` | `0f` | Strength of the soft white glow that follows the finger while pressed (0 = off, 1 = full). |

#### `LiquidGlassSegmentedControlStyle.panel` (`LiquidGlassPanel`)

The frosted track of a floating control.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `16.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `10.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `14.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

#### `LiquidGlassSegmentedControlStyle.lens` (`LiquidGlassLens`)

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

#### `LiquidGlassSegmentedControlStyle.motion` (`LiquidGlassMotion`)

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

#### `LiquidGlassSegmentedControlStyle.edge` (`LiquidGlassEdge`)

Lines along the edge of the lens and of a floating track.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

## `LiquidGlassButton`, `LiquidGlassIconButton`

A floating glass button: a capsule for a label or an icon with a label. For a single icon use `LiquidGlassIconButton`.

It is meant to float over the page, so put it in `LiquidGlassScaffold`'s `bar` slot: it then refracts the page. Without a backdrop (used inside the page) it is a flat translucent fill. Do not place it on the tab bar or on a `LiquidGlassSurface`'s glass yourself; inside a `LiquidGlassSurface` it is flat on its own.

The round form of `LiquidGlassButton` for a single icon: `LiquidGlassButtonStyle.height` across. Give the icon a content description. A size in `modifier` makes it larger or smaller.

### Parameters of `LiquidGlassButton`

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

### Parameters of `LiquidGlassIconButton`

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

### `LiquidGlassButtonStyle`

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

#### `LiquidGlassButtonStyle.panel` (`LiquidGlassPanel`)

The frosted glass over the page.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `10.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `10.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `16.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1.5f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

#### `LiquidGlassButtonStyle.edge` (`LiquidGlassEdge`)

Lines along the edge. Off by default.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |

#### `LiquidGlassButtonStyle.motion` (`LiquidGlassMotion`)

Springs used by the button: `liftX` growing, `releaseScale` shrinking back, `follow` leaning and `rubberBand` springing back upright.

| Parameter | Default | What it does |
|---|---|---|
| `follow` | `SpringConfig(1f, 1000f)` | The button leaning toward the dragged finger. |
| `liftX` | `SpringConfig(0.6f, 250f)` | The button growing when pressed. |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | The button shrinking back on release. |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | The button springing back upright after leaning. |

No effect on this component: `tapSlide`, `pressGlow`, `liftY`, `releaseGlow`, `velocity`, `jellyStretchX`, `jellyStretchY`, `jellyLimit`.

## `LiquidGlassSurface`

A still panel of frosted glass for a small floating group, such as a player bar. It does nothing when touched, but touches on it do not reach the page behind.

Put it in `LiquidGlassScaffold`'s `bar` slot so that it refracts the page; without a backdrop it is a flat translucent fill. There is no glass on glass: inside it `LocalLiquidGlassBackdrop` is null, so a `LiquidGlassButton` on it is flat.

### Parameters

| Parameter | Type | Default | What it does |
|---|---|---|---|
| `modifier` | `Modifier` | `Modifier` | Applied to the panel. |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | The content to refract; defaults to the one provided by `LiquidGlassScaffold`, null = flat. |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | Picks the default `style`; pass your app's theme, not necessarily the system's. |
| `style` | `LiquidGlassSurfaceStyle` | `LiquidGlassDefaults.surfaceStyle(darkTheme)` | Every tunable value, see `LiquidGlassSurfaceStyle`. |
| `content` | `@Composable BoxScope.() -> Unit` | required | What is on the panel. It brings its own padding and colors. |

`LiquidGlassDefaults.surfaceStyle(darkTheme)` returns the default style.

### `LiquidGlassSurfaceStyle`

| Parameter | Light | Dark | What it does |
|---|---|---|---|
| `cornerRadius` | `Dp.Unspecified` | `Dp.Unspecified` | Corner radius of a rounded rectangle; `Dp.Unspecified` = a capsule. |
| `glassColor` | `#FAFAFA` @ 0.68 (0.95 below API 31) | `#242428` @ 0.78 (0.95 below API 31) | Color (with alpha) of the glass surface; lower alpha shows more of the page and is harder to read on. |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | Fill used instead of glass where there is no backdrop. |

#### `LiquidGlassSurfaceStyle.panel` (`LiquidGlassPanel`)

The frosted glass over the page.

| Parameter | Default | What it does |
|---|---|---|
| `blur` | `14.dp` | Blur of the content behind the bar (higher = more frosted, 0 = no blur). |
| `rimWidth` | `12.dp` | Width of the refracting rim along the bar's edge. |
| `rimRefraction` | `20.dp` | How strongly that rim bends the content behind it. |
| `saturation` | `1.5f` | Color saturation of the content behind the bar (1 = unchanged, higher = more vivid). |

#### `LiquidGlassSurfaceStyle.edge` (`LiquidGlassEdge`)

Lines along the edge. Off by default.

| Parameter | Default | What it does |
|---|---|---|
| `outlineWidth` | `0.7.dp` | Width of the dark line just outside the glass. |
| `outlineAlpha` | `0f` | Opacity of that dark line at the left and right ends (0 = off). |
| `outlineTopBottom` | `0.4f` | Strength of the dark line along the top and bottom, relative to the ends. |
| `lightWidth` | `1.dp` | Width of the light band just inside the top and bottom edges. |
| `lightAlpha` | `0f` | Opacity of that light band; it fades out toward the left and right ends (0 = off). |
