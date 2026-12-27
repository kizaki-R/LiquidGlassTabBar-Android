# 参数总表

语言：[English](PARAMETERS.md) · [繁體中文](PARAMETERS.zh-TW.md) · 简体中文

`LiquidGlassTabBar` 所有可以调整的东西，由代码自动生成。

其他组件在 [CONTROLS.zh-CN.md](CONTROLS.zh-CN.md)。[系统设置](#系统设置)在本页最后。

## 透镜有多大

透镜没有自己的宽高字段，它是静止胶囊放大后的样子。最后一栏以宽 344 dp、5 格的底栏和默认样式为例。

| 画面上的东西 | 怎么算 | 例子 |
|---|---|---|
| 一格的宽度 | （底栏宽 − 2 × `metrics.contentPadding`）÷ `tabsCount` | 65.6 dp |
| 静止的胶囊 | （一格宽 + `metrics.pillExtraWidth`）× `metrics.pillHeight` | 75.6 × 48 dp |
| 按住时的透镜 | （胶囊宽 × `lens.liftScaleX`）×（胶囊高 × `lens.liftScaleY`） | 107.4 × 67.2 dp |
| 透镜里的图标 | `lens.tabLiftScale` × `lens.contentScale`，相对于透镜外的图标 | 1.15× |
| 按住时的底栏 | 宽 + `metrics.panelPressGrow`，高度按同样比例变大 | 356 × 55.9 dp |

想要指定大小的透镜，就用目标大小除以胶囊的大小。以这个例子来说，要 120 × 72 dp 的透镜，就设 `liftScaleX = 1.59f`、`liftScaleY = 1.5f`。快速移动时大小还会再变一点，见 `motion.jellyLimit`。

## 组件的参数

### `LiquidGlassTabBar`

| 参数 | 默认值 | 作用 |
|---|---|---|
| `selectedIndex` | 必填 | 当前选中的是第几格，从 0 算起。 |
| `onTabSelected` | 必填 | 用户选了别的标签时调用，传入新的格数；触控和无障碍服务都算。App 自己改 `selectedIndex` 时不会调用。 |
| `tabsCount` | 必填 | 底栏的总格数，不是标签的格子也要算。 |
| `modifier` | `Modifier` | 底栏的位置和宽度。底栏会填满拿到的宽度，在这里加水平 padding 就会变窄。 |
| `backdrop` | 由 `LiquidGlassScaffold` 提供 | 玻璃要弯折的内容。不用 Scaffold 时才需要自己传。 |
| `darkTheme` | `isSystemInDarkTheme()` | 决定 `style` 和 `accentColor` 的默认值。请传应用自己的主题。 |
| `style` | `LiquidGlassDefaults.style(darkTheme)` | 下面七组的所有数值。 |
| `accentColor` | 浅色为黑，深色为白 | 透镜里看到的图标和文字的颜色。 |
| `isSelectable` | 每一格都可以 | 胶囊要跳过的格子，返回 `false`。 |
| `onTabReselected` | 不做事 | 点到已经选中的标签时调用。 |
| `content` | 必填 | 每一格的内容，从第一格排到最后一格。 |

### `LiquidGlassTab`

| 参数 | 默认值 | 作用 |
|---|---|---|
| `modifier` | `Modifier` | 应用在这一格上。 |
| `content` | 必填 | 图标、文字或其他内容，纵向排列。大小和静止时的颜色在这里自己设。 |

### `LiquidGlassScaffold`

| 参数 | 默认值 | 作用 |
|---|---|---|
| `modifier` | `Modifier` | 应用在整个画面上。 |
| `bar` | 必填 | 放底栏的地方。这里是 `BoxScope`，可以用 `Modifier.align`。 |
| `backgroundColor` | `Color.Unspecified` | `content` 自己没画背景的地方，后面是什么颜色。只用于玻璃里看到的内容，不会画到屏幕上。`Color.Unspecified` = 主题的窗口背景（前提是它是纯色，而且系统为深色模式时它不是浅色）。 |
| `content` | 必填 | 你的画面，要延伸到底栏后面。 |

## `LiquidGlassStyle`

下面七组合起来就是 `LiquidGlassStyle`，共 47 个字段。长度单位是 dp，指按到底时在屏幕上的大小。

### 尺寸与布局 (`metrics`)

底栏和选中胶囊的大小与布局。类是 `LiquidGlassMetrics`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `barHeight` | `54.dp` | 玻璃底栏的高度。 |
| `pillHeight` | `48.dp` | 静止时选中胶囊的高度。按住后的透镜高度是它乘以 `lens.liftScaleY`。 |
| `contentPadding` | `8.dp` | 底栏左右边缘到第一格、最后一格之间的内边距。 |
| `pillInset` | `3.dp` | 胶囊停在第一格或最后一格时，离底栏边缘的最小距离。 |
| `pillExtraWidth` | `10.dp` | 胶囊比单个格子宽出多少。按住后的透镜宽度，是胶囊宽度乘以 `lens.liftScaleX`。 |
| `maxLensOverhang` | `14.dp` | 拖到两端时，浮起的透镜最多可以凸出底栏多远。 |
| `maxRubberBand` | `3.dp` | 手指拖过头时，整条底栏被横向拉动的最大距离（橡皮筋效果）。 |
| `panelPressGrow` | `12.dp` | 按住时，玻璃底栏（和它看不见的副本）在宽度上变大多少；是等比放大，所以高度也会按比例变高。 |

### 底栏玻璃 (`panel`)

底栏本身的磨砂玻璃，不含透镜。类是 `LiquidGlassPanel`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `20.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

### 透镜 (`lens`)

浮起的透镜，也就是按住时的选中胶囊。类是 `LiquidGlassLens`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.42f` | 按住后透镜宽度相对于静止胶囊的倍率（越大透镜越宽，1 = 不放大）。 |
| `liftScaleY` | `1.40f` | 按住后透镜高度相对于静止胶囊的倍率（越大透镜越高，1 = 不放大）。 |
| `contentScale` | `0.92f` | 透镜里看到的底栏面板，相对于透镜外底栏的大小（以透镜中心缩放）。 |
| `tabLiftScale` | `1.25f` | 透镜里的图标和文字相对于外面的倍率；实际看到的是这个值乘以 `contentScale`（默认约 1.15 倍）。 |
| `rimWidth` | `10.dp` | 透镜边缘折射带的宽度，从边缘向内量。 |
| `rimRefraction` | `6.dp` | 最外圈像素向内取样多深。要远小于约 8 dp：再深就会取样到底栏自己的面板，而不是后方内容，边缘的光影看起来像固定不动。 |
| `dispersionWidth` | `10.dp` | 透镜边缘色散（彩色边）带的宽度，内侧 40% 逐渐淡出。 |
| `dispersion` | `4.5.dp` | 色散的最大红蓝分离量，在两端最强。0 表示没有色散。 |
| `innerShadowRadius` | `9.dp` | 透镜边缘内阴影的模糊半径。 |
| `innerShadowOffsetY` | `6.dp` | 内阴影的垂直位移，形成上缘受光的斜面。 |
| `innerShadowAlpha` | `0.6f` | 内阴影的不透明度（0 = 关闭）。 |

### 颜色 (`colors`)

玻璃的颜色，以及随主题而不同的透明度。浅色与深色的默认值不同。类是 `LiquidGlassColors`。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8 | `#0C0C0E` @ 0.9 | 玻璃底栏表面的颜色（含透明度）。 |
| `restingPillColor` | `black` @ 0.08 | `white` @ 0.1 | 静止时灰色选中胶囊的颜色。 |
| `lensSeenBlur` | `6.dp` | `16.dp` | 透镜里看到的底栏的模糊；比 `panel.blur` 小，就能看到更多后方内容。 |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | 透镜里看到的底栏面板的不透明度倍率；越小透镜越透。 |
| `pressGlow` | `1f` | `0f` | 按住时跟着手指的白色柔光强度（0 = 关闭，1 = 全开）。 |

API 31 以下无法模糊，所以默认配色（这里和 `clearStyle` 都一样）的 `panelColor` 不透明度改为 0.95。自己设置的颜色不套用这一点。

`LiquidGlassDefaults.colors(darkTheme)` 返回这组颜色。`LiquidGlassColors` 本身没有默认值，请从这个函数开始，用 `copy` 改。

### 动画 (`motion`)

动画的快慢和手感。每个弹簧都是 `SpringConfig(dampingRatio, stiffness)`：刚度越高越快，阻尼比小于 1 会过冲。类是 `LiquidGlassMotion`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 450f)` | 单击后胶囊滑向该标签的弹簧；刚度越低，滑得越慢、越看得清楚。 |
| `follow` | `SpringConfig(1f, 1000f)` | 拖动时胶囊跟着手指的弹簧。 |
| `pressGlow` | `SpringConfig(1f, 1000f)` | 按下时玻璃效果（折射、高光、阴影）淡入的弹簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下时透镜变宽的弹簧。 |
| `liftY` | `SpringConfig(0.7f, 250f)` | 按下时透镜变高的弹簧。 |
| `releaseGlow` | `SpringConfig(1f, 700f)` | 放手时玻璃效果淡出的弹簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手时透镜缩回静止胶囊的弹簧。 |
| `velocity` | `SpringConfig(0.5f, 300f)` | 手指速度的平滑弹簧，速度再去驱动果冻拉伸。 |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | 拖过头放手后，底栏弹回原位的弹簧。 |
| `jellyStretchX` | `0.75f` | 每单位速度造成的宽度变化（越大越有果冻感，0 = 关闭）：往后面的标签移动时变宽，往前面移动时变窄。 |
| `jellyStretchY` | `0.25f` | 每单位速度造成的高度变化，方向和宽度相反。 |
| `jellyLimit` | `0.2f` | 上述变形的上限。0.2 时，透镜最多变宽 25% 或变窄 17%。请小于 1。 |

### 边缘线 (`edge`)

底栏和浮起的透镜边缘上的线。默认都关闭，`LiquidGlassDefaults.clearStyle` 会打开。类是 `LiquidGlassEdge`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

### 可读性 (`legibility`)

标签文字和后方玻璃之间的最低对比度。默认关闭。Android 13 起在模糊之后逐像素应用；更旧的版本改为让底栏面板更不透明。类是 `LiquidGlassLegibility`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `minContrast` | `1f` | 标签文字和后方玻璃之间的最低对比度（WCAG 比值，1 到 21）。1 = 关闭；4.5 是 AA 级。选中的标签也算在内：胶囊底下的玻璃会按底栏 `accentColor` 的需要调整，所以胶囊可能比底栏其他部分亮或暗。 |
| `labelColor` | `Color.Unspecified` | 未选中的标签文字的颜色。Unspecified = 浅色主题为黑，深色主题为白。任何玻璃都达不到 `minContrast` 的颜色，后面会垫纯白或纯黑。 |

## `clearStyle` 改了哪些值

`LiquidGlassDefaults.clearStyle(darkTheme)` 和默认样式只差这几个字段。

| 字段 | 浅色 | 深色 |
|---|---|---|
| `panel.blur` | `10.dp` | `10.dp` |
| `panel.saturation` | `1.5f` | `1.5f` |
| `colors.panelColor` | `#FAFAFA` @ 0.5 | `#121214` @ 0.76 |
| `colors.restingPillColor` | `black` @ 0.08 | `white` @ 0.07 |
| `colors.lensSeenBlur` | `4.dp` | `6.dp` |
| `edge.outlineAlpha` | `0.4f` | `0.6f` |
| `edge.lightAlpha` | `0.7f` | `0.3f` |

## 不能调整的部分

这些没有对应的字段：底栏和透镜的胶囊外形、两者外围的柔和阴影和细高光、底栏自己边缘的淡淡彩边、标签内各项目之间 1 dp 的间距，以及每格等宽。

## 系统设置

系统的无障碍设置对玻璃的要求。Android 没有公开的“降低透明度”设置；如果你的应用自己有这个开关，把 `contrast` 设为 1。

要把设置传给 `adaptedTo` 才会有变化。

```kotlin
style = LiquidGlassDefaults.style(darkTheme).adaptedTo(rememberLiquidGlassSystemSettings())
```

### `LiquidGlassSystemSettings`

| 参数 | 默认值 | 作用 |
|---|---|---|
| `contrast` | `0f` | 系统要求提高多少对比度，0 到 1：颜色对比度（Android 14 起）、高对比度文字（Android 16 起）。 |
| `removeAnimations` | `false` | 系统已关闭动画。 |

### `rememberLiquidGlassSystemSettings()`

这台设备的 `LiquidGlassSystemSettings`，设置变化时随之更新。

### `LiquidGlassStyle.adaptedTo`

按 `settings` 调整后的这个样式；设置没有任何要求时保持原样：要求更高对比度时玻璃更不透明、静止胶囊更明显、边缘线更明显；动画关闭时没有果冻拉伸，也没有橡皮筋效果。这是给底栏用的；其他控件的样式目前没有这个函数。

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `settings` | `LiquidGlassSystemSettings` | 必填 | 要依据的设置，通常是 `rememberLiquidGlassSystemSettings()`。 |
