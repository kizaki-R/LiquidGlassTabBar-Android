# 参数总表：其他组件

语言：[English](CONTROLS.md) · [繁體中文](CONTROLS.zh-TW.md) · 简体中文

滑动条、开关、分段控件、按钮和玻璃面板所有可以调整的东西，由代码自动生成。底栏在 [PARAMETERS.zh-CN.md](PARAMETERS.zh-CN.md)。

表格里是 `LiquidGlassDefaults` 给各组件的值。`lens`、`motion`、`panel`、`edge` 和 `glassColors` 用的类底栏也在用，所以大部分说明是按底栏写的：“底栏”读作该组件的玻璃或轨道，“胶囊”读作它的滑块或胶囊，“标签”读作它移过去的选项。改某一组时请用 `copy`，例如 `style.lens.copy(...)`：自己从头建的 `lens`、`motion`、`panel` 或 `edge`，拿到的是库的默认值，不是这个组件的值。每个弹簧都是 `SpringConfig(dampingRatio, stiffness)`：刚度越高越快，阻尼比小于 1 会过冲。

- [`LiquidGlassSlider`](#liquidglassslider)
- [`LiquidGlassSwitch`](#liquidglassswitch)
- [`LiquidGlassSegmentedControl`](#liquidglasssegmentedcontrol)
- [`LiquidGlassButton`, `LiquidGlassIconButton`](#liquidglassbutton-liquidglassiconbutton)
- [`LiquidGlassSurface`](#liquidglasssurface)

## `LiquidGlassSlider`

放在页面里使用的水平滑动条。静止时是胶囊轨道和实心滑块；触摸时滑块浮起成透明的透镜，边缘看得到弯折的轨道。不需要背景内容：透镜折射的是滑动条自己轨道的副本。

### 参数

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `value` | `Float` | 必填 | 当前的值；滑块总是显示它，超出 `valueRange` 时限制在范围内。 |
| `onValueChange` | `(Float) -> Unit` | 必填 | 用户要求某个值时调用；请相应更新 `value`。如果你保持原值或改成别的值，滑块显示你保留的值。 |
| `modifier` | `Modifier` | `Modifier` | 滑动条的位置和宽度。 |
| `enabled` | `Boolean` | `true` | false 时不接受触摸、按键和无障碍操作，滑动条变淡。 |
| `valueRange` | `ClosedFloatingPointRange<Float>` | `0f..1f` | 轨道两端代表的值。 |
| `steps` | `Int` | `0` | 两端之间的停靠点数量；0 = 连续。 |
| `onValueChangeFinished` | `(() -> Unit)?` | `null` | 一次触摸、按键或无障碍操作结束时调用一次，例如用来保存数值。被取消的手势只有在已经改过值时才会调用。 |
| `neutralValue` | `Float` | `valueRange.start` | 填充部分的起点；数值可以往两个方向调整时，把它设在 `valueRange` 内部。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassSliderStyle` | `LiquidGlassDefaults.sliderStyle(darkTheme)` | 所有可调的数值，见 `LiquidGlassSliderStyle`。 |

### `LiquidGlassDefaults.sliderStyle`

| 参数 | 类型 | 浅色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 选浅色或深色的数值。 |
| `accentColor` | `Color` | `#007AFF` | `#0A84FF` | 轨道的填充部分和焦点环的颜色。 |

### `LiquidGlassSliderStyle`

#### `LiquidGlassSliderStyle.metrics` (`LiquidGlassSliderMetrics`)

轨道、滑块、刻度点和阴影的尺寸。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `trackHeight` | `6.dp` | 胶囊轨道的高度。 |
| `thumbWidth` | `38.dp` | 静止时滑块的宽度。浮起的透镜是它乘以 `lens.liftScaleX`。 |
| `thumbHeight` | `24.dp` | 静止时滑块的高度。浮起的透镜是它乘以 `lens.liftScaleY`。 |
| `tickSize` | `3.dp` | `steps` 大于 0 时画出的刻度点直径（0 = 不画）。停靠点的间距小于直径的两倍时不画。 |
| `maxRubberBand` | `4.dp` | 手指拖过端点时，轨道那一端最多被拉出多远。轨道两端内缩这么多。 |
| `focusRingWidth` | `2.dp` | 滑动条有键盘焦点时，滑块内侧焦点环的宽度（0 = 不画）。 |
| `restingShadowRadius` | `6.dp` | 静止滑块下方阴影的模糊半径。 |
| `restingShadowOffsetY` | `2.dp` | 静止阴影向下的偏移。 |
| `liftedShadowRadius` | `10.dp` | 浮起透镜下方阴影的模糊半径。 |
| `liftedShadowOffsetY` | `4.dp` | 浮起阴影向下的偏移。 |

#### `LiquidGlassSliderStyle.lens` (`LiquidGlassLens`)

浮起的滑块。`contentScale` 是透镜里看到的轨道大小（大于 1 是放大），Android 13 以上才有作用；没有用到 `tabLiftScale`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.5f` | 按住后透镜宽度相对于静止胶囊的倍率（越大透镜越宽，1 = 不放大）。 |
| `liftScaleY` | `1.55f` | 按住后透镜高度相对于静止胶囊的倍率（越大透镜越高，1 = 不放大）。 |
| `contentScale` | `1.25f` | 透镜里看到的轨道相对于透镜外的大小，以透镜中心缩放（大于 1 = 放大）。 |
| `rimWidth` | `11.dp` | 透镜边缘折射带的宽度，从边缘向内量。 |
| `rimRefraction` | `11.dp` | 最外圈像素向内取样多深。 |
| `dispersionWidth` | `8.dp` | 透镜边缘色散（彩色边）带的宽度，内侧 40% 逐渐淡出。 |
| `dispersion` | `3.dp` | 色散的最大红蓝分离量，在两端最强。0 表示没有色散。 |
| `innerShadowRadius` | `4.dp` | 透镜边缘内阴影的模糊半径。 |
| `innerShadowOffsetY` | `2.dp` | 内阴影的垂直位移，形成上缘受光的斜面。 |
| `innerShadowAlpha` | `0.3f` | 内阴影的不透明度（0 = 关闭）。 |

对这个组件没有作用：`tabLiftScale`。

#### `LiquidGlassSliderStyle.colors` (`LiquidGlassSliderColors`)

按主题决定的颜色。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `accentColor` | `#007AFF` | `#0A84FF` | 轨道的填充部分和焦点环。 |
| `trackColor` | `black` @ 0.12 | `white` @ 0.2 | 轨道未填充的部分。 |
| `thumbColor` | `white` | `white` | 静止时的滑块。 |
| `tickColor` | `black` @ 0.3 | `white` @ 0.45 | 未填充部分上的刻度点。 |
| `accentTickColor` | `white` @ 0.75 | `white` @ 0.75 | 填充部分上的刻度点。 |
| `restingShadowColor` | `black` @ 0.2 | `black` @ 0.35 | 静止滑块下方的阴影；它的透明度就是强度。 |
| `liftedShadowColor` | `black` @ 0.18 | `black` @ 0.4 | 浮起透镜下方的阴影；它的透明度就是强度。 |
| `disabledThumbColor` | `#F1F1F3` | `#7C7C82` | 滑动条禁用时的滑块。请用不透明的颜色：轨道在滑块下面是连续的。 |
| `disabledAlpha` | `0.4f` | `0.4f` | 滑动条禁用时轨道和阴影的不透明度。 |

`LiquidGlassDefaults.sliderColors(darkTheme)` 返回这组颜色。`LiquidGlassSliderColors` 本身没有默认值，请从这个函数开始，用 `copy` 改。

#### `LiquidGlassSliderStyle.motion` (`LiquidGlassMotion`)

动画时间：`tapSlide` 是滑向点击位置的移动，`rubberBand` 是轨道弹回原位；浮起、放手、速度和果冻相关的值和底栏的作用相同。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 450f)` | 单击后胶囊滑向该标签的弹簧；刚度越低，滑得越慢、越看得清楚。 |
| `follow` | `SpringConfig(1f, 1000f)` | 滑块直接画在 `value` 的位置，不靠这个弹簧移动。这个弹簧用来测量滑块速度（供果冻拉伸使用），并决定放手动画何时开始。 |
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

#### `LiquidGlassSliderStyle.edge` (`LiquidGlassEdge`)

浮起透镜边缘上的线；在纯色背景上有助于看出透镜。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0.12f` | `0.5f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0.6f` | `0.35f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

## `LiquidGlassSwitch`

开关。静止时是平面轨道和实心滑块；触摸时滑块浮起成透明的透镜，在边缘把轨道折弯。不使用页面的背景内容，所以放在哪里都能用，有没有 `LiquidGlassScaffold` 都可以。

### 参数

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `checked` | `Boolean` | 必填 | 开关是否打开。值一变，滑块就跟着移动。 |
| `onCheckedChange` | `((Boolean) -> Unit)?` | 必填 | 用户拨动开关时调用；请相应更新 `checked`。大约半秒后还没变，滑块会退回去。传 null 时开关只显示状态，本身没有触摸和语义信息，用于整行自身是 `toggleable` 的情况。 |
| `modifier` | `Modifier` | `Modifier` | 应用在开关上。 |
| `enabled` | `Boolean` | `true` | false 时开关变淡，不接受触摸。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassSwitchStyle` | `LiquidGlassDefaults.switchStyle(darkTheme)` | 所有可调的数值，见 `LiquidGlassSwitchStyle`。 |

### `LiquidGlassDefaults.switchStyle`

| 参数 | 类型 | 浅色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 选浅色或深色的数值。 |
| `accentColor` | `Color` | `#1668E3` | `#2F81F7` | 打开时的轨道和焦点环的颜色。默认值和关闭时的轨道一样，与白色滑块的对比至少 3:1。 |

### `LiquidGlassSwitchStyle`

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `uncheckedTrackColor` | `#8E8E93` | `#636369` | 关闭时轨道的颜色。按滑块位置和 `checkedTrackColor` 混合。 |
| `checkedTrackColor` | `#1668E3` | `#2F81F7` | 打开时轨道的颜色，也就是你的强调色。 |
| `focusRingColor` | `#1668E3` | `#2F81F7` | 开关有键盘焦点时，轨道外圈焦点环的颜色。 |
| `thumbColor` | `white` | `white` | 实心滑块的颜色。 |
| `trackWidth` | `60.dp` | `60.dp` | 轨道的宽度。 |
| `trackHeight` | `28.dp` | `28.dp` | 轨道的高度。触摸范围的高度不会低于 48 dp。 |
| `thumbWidth` | `36.dp` | `36.dp` | 静止滑块的宽度。移动距离是轨道宽度减去它，再减去两侧的间隙。 |
| `thumbHeight` | `24.dp` | `24.dp` | 静止滑块的高度。轨道比它高出部分的一半，就是它周围的间隙。 |
| `shadowRadius` | `6.dp` | `6.dp` | 静止滑块下方阴影的模糊半径。 |
| `shadowOffsetY` | `2.dp` | `2.dp` | 该阴影向下的偏移。 |
| `shadowAlpha` | `0.28f` | `0.28f` | 该阴影的不透明度（0 = 关闭）。 |
| `liftedShadowRadius` | `14.dp` | `14.dp` | 浮起透镜下方阴影的模糊半径。 |
| `liftedShadowOffsetY` | `4.dp` | `4.dp` | 浮起透镜阴影向下的偏移。 |
| `liftedShadowAlpha` | `0.18f` | `0.18f` | 浮起透镜阴影的不透明度（0 = 关闭）。 |
| `liftedThumbAlpha` | `0f` | `0f` | 浮起的透镜上保留多少 `thumbColor`（0 = 透明玻璃）。 |
| `unrefractedThumbAlpha` | `0.45f` | `0.45f` | 没有透镜着色器时（Android 13 之前）的同一个值：浮起的滑块是半透明的，但不会折射。 |
| `disabledAlpha` | `0.4f` | `0.4f` | 禁用时轨道和阴影的不透明度。 |
| `disabledThumbAlpha` | `0.85f` | `0.45f` | 禁用时滑块的不透明度。要比轨道高，在浅色轨道上才看得见。 |
| `focusRingWidth` | `2.dp` | `2.dp` | 键盘焦点环的宽度。 |

#### `LiquidGlassSwitchStyle.lens` (`LiquidGlassLens`)

浮起的滑块。透镜比轨道高，所以边缘要弯折得够远，才能把轨道的颜色带到透镜边缘：`rimRefraction` 或 `contentScale` 太小时，轨道上下会露出页面。这里没有用到 `tabLiftScale`。`contentScale` 决定透镜里看到的轨道大小，而且只有在透镜着色器能遮住它和外面轨道的落差时才生效。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.5f` | 按住后透镜宽度相对于静止胶囊的倍率（越大透镜越宽，1 = 不放大）。 |
| `liftScaleY` | `1.6f` | 按住后透镜高度相对于静止胶囊的倍率（越大透镜越高，1 = 不放大）。 |
| `contentScale` | `1f` | 透镜里看到的轨道相对于透镜外的大小，以透镜中心缩放（大于 1 = 放大）。 |
| `rimWidth` | `10.dp` | 透镜边缘折射带的宽度，从边缘向内量。 |
| `rimRefraction` | `10.dp` | 最外圈像素向内取样多深。 |
| `dispersionWidth` | `8.dp` | 透镜边缘色散（彩色边）带的宽度，内侧 40% 逐渐淡出。 |
| `dispersion` | `1.5.dp` | 色散的最大红蓝分离量，在两端最强。0 表示没有色散。 |
| `innerShadowRadius` | `4.dp` | 透镜边缘内阴影的模糊半径。 |
| `innerShadowOffsetY` | `3.dp` | 内阴影的垂直位移，形成上缘受光的斜面。 |
| `innerShadowAlpha` | `0.3f` | 内阴影的不透明度（0 = 关闭）。 |

对这个组件没有作用：`tabLiftScale`。

#### `LiquidGlassSwitchStyle.motion` (`LiquidGlassMotion`)

时间和拉伸。点击或 App 改值时用 `tapSlide` 移动滑块；没有用到 `rubberBand`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 500f)` | 单击后胶囊滑向该标签的弹簧；刚度越低，滑得越慢、越看得清楚。 |
| `follow` | `SpringConfig(1f, 1000f)` | 拖动时胶囊跟着手指的弹簧。 |
| `pressGlow` | `SpringConfig(1f, 1000f)` | 按下时玻璃效果（折射、高光、阴影）淡入的弹簧。 |
| `liftX` | `SpringConfig(0.7f, 350f)` | 按下时透镜变宽的弹簧。 |
| `liftY` | `SpringConfig(0.75f, 350f)` | 按下时透镜变高的弹簧。 |
| `releaseGlow` | `SpringConfig(1f, 700f)` | 放手时玻璃效果淡出的弹簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手时透镜缩回静止胶囊的弹簧。 |
| `velocity` | `SpringConfig(0.5f, 300f)` | 手指速度的平滑弹簧，速度再去驱动果冻拉伸。 |
| `jellyStretchX` | `0.75f` | 每单位速度造成的宽度变化（越大越有果冻感，0 = 关闭）：往后面的标签移动时变宽，往前面移动时变窄。 |
| `jellyStretchY` | `0.25f` | 每单位速度造成的高度变化，方向和宽度相反。 |
| `jellyLimit` | `0.2f` | 上述变形的上限。0.2 时，透镜最多变宽 25% 或变窄 17%。请小于 1。 |

对这个组件没有作用：`rubberBand`。

#### `LiquidGlassSwitchStyle.edge` (`LiquidGlassEdge`)

浮起透镜边缘上的线，让它在纯色背景上也看得见。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0.2f` | `0.5f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `1f` | `1f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0.7f` | `0.35f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

## `LiquidGlassSegmentedControl`

分段控件：一排等宽的分段，用于关系密切的几个选项，例如筛选条件或视图模式。

放在页面里时不需要其他东西。放进 `LiquidGlassScaffold` 的 `bar` 插槽（或传入代表后方内容的 `backdrop`）就会浮起：轨道是磨砂玻璃，透镜里也看得到页面。

### 参数：自定义内容

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `selectedIndex` | `Int` | 必填 | 选中分段的索引，从 0 到 `count` - 1。值一变，胶囊就跟着移动。 |
| `onSelectedIndexChange` | `(index: Int) -> Unit` | 必填 | 用户选了另一个分段时调用；请相应更新 `selectedIndex`。大约半秒后还没改成那一段，胶囊会退回去。App 自己改 `selectedIndex` 时不会调用，用户选已经选中的分段时也不会。 |
| `count` | `Int` | 必填 | 分段数量，设计上用于 2 到约 5 段。 |
| `modifier` | `Modifier` | `Modifier` | 控件的位置和宽度。没指定宽度时，是最宽分段的宽度乘以分段数。 |
| `enabled` | `Boolean` | `true` | 禁用的控件会变淡，不接受触摸和无障碍点击。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 浮起式控件后方的内容；放在页面里的控件传 null。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassSegmentedControlStyle` | `LiquidGlassDefaults.segmentedControlStyle(darkTheme)` | 所有可调的数值。 |
| `accentColor` | `Color` | `if (darkTheme) Color.White else Color.Black` | 透镜里看到的标签颜色（不想变色就传平常的标签颜色）。 |
| `content` | `@Composable (index: Int) -> Unit` | 必填 | 绘制一个分段的文字或图标。它本身收不到点击。 |

### 参数：文字标签

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `selectedIndex` | `Int` | 必填 | 选中分段的索引，从 0 到 `count` - 1。值一变，胶囊就跟着移动。 |
| `onSelectedIndexChange` | `(index: Int) -> Unit` | 必填 | 用户选了另一个分段时调用；请相应更新 `selectedIndex`。大约半秒后还没改成那一段，胶囊会退回去。App 自己改 `selectedIndex` 时不会调用，用户选已经选中的分段时也不会。 |
| `labels` | `List<String>` | 必填 | 每个分段一个文字标签。 |
| `modifier` | `Modifier` | `Modifier` | 控件的位置和宽度。没指定宽度时，是最宽分段的宽度乘以分段数。 |
| `enabled` | `Boolean` | `true` | 禁用的控件会变淡，不接受触摸和无障碍点击。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 浮起式控件后方的内容；放在页面里的控件传 null。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassSegmentedControlStyle` | `LiquidGlassDefaults.segmentedControlStyle(darkTheme)` | 所有可调的数值。 |
| `accentColor` | `Color` | `if (darkTheme) Color.White else Color.Black` | 透镜里看到的标签颜色（不想变色就传平常的标签颜色）。 |

`LiquidGlassDefaults.segmentedControlStyle(darkTheme)` 返回默认样式。

### `LiquidGlassSegmentedControlStyle`

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `trackColor` | `#767680` @ 0.14 | `#767680` @ 0.28 | 控件放在页面里时轨道的填充色。 |
| `thumbColor` | `white` | `#636368` | 控件放在页面里时，选中分段上的实心胶囊。 |
| `thumbShadowColor` | `black` @ 0.14 | `black` @ 0.24 | 该胶囊下方的阴影；设成透明就没有阴影。 |
| `labelColor` | `black` @ 0.88 | `white` @ 0.94 | 控件 `labels` 版本的文字颜色。自定义的 `content` 自己决定颜色。 |
| `trackHeight` | `40.dp` | `40.dp` | 画出来的轨道高度。触摸范围的高度不会低于 48 dp。 |
| `thumbInset` | `3.dp` | `3.dp` | 静止胶囊和轨道边缘之间的间隙。 |
| `labelPadding` | `16.dp` | `16.dp` | 每个标签左右两侧的留白。没指定宽度时，控件的宽度由它决定。 |
| `labelSize` | `14.sp` | `14.sp` | `labels` 版本的文字大小。 |
| `thumbShadowRadius` | `4.dp` | `4.dp` | 静止胶囊阴影的模糊半径。比胶囊周围的空间大很多时，超出的部分会被裁掉。 |
| `thumbShadowOffsetY` | `1.dp` | `1.dp` | 该阴影向胶囊下方的偏移。 |
| `maxLensOverhang` | `8.dp` | `8.dp` | 浮起的透镜最多可以超出轨道端点多远。 |
| `disabledAlpha` | `0.4f` | `0.4f` | 禁用时胶囊和标签（以及页面内轨道）的不透明度。 |

#### `LiquidGlassSegmentedControlStyle.glassColors` (`LiquidGlassColors`)

浮起式控件（有背景内容时）用的：玻璃表面、静止胶囊、按住时的柔光和透镜里的画面。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8（API 31 以下为 0.95） | `#242428` @ 0.78（API 31 以下为 0.95） | 玻璃底栏表面的颜色（含透明度）。 |
| `restingPillColor` | `black` @ 0.12 | `white` @ 0.2 | 静止时灰色选中胶囊的颜色。 |
| `lensSeenBlur` | `6.dp` | `16.dp` | 透镜里看到的底栏的模糊；比 `panel.blur` 小，就能看到更多后方内容。 |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | 透镜里看到的底栏面板的不透明度倍率；越小透镜越透。 |
| `pressGlow` | `0f` | `0f` | 按住时跟着手指的白色柔光强度（0 = 关闭，1 = 全开）。 |

#### `LiquidGlassSegmentedControlStyle.panel` (`LiquidGlassPanel`)

浮起式控件的磨砂轨道。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `14.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

#### `LiquidGlassSegmentedControlStyle.lens` (`LiquidGlassLens`)

浮起的胶囊。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.2f` | 按住后透镜宽度相对于静止胶囊的倍率（越大透镜越宽，1 = 不放大）。 |
| `liftScaleY` | `1.4f` | 按住后透镜高度相对于静止胶囊的倍率（越大透镜越高，1 = 不放大）。 |
| `contentScale` | `0.94f` | 透镜里看到的底栏面板，相对于透镜外底栏的大小（以透镜中心缩放）。 |
| `tabLiftScale` | `1.18f` | 透镜里的分段标签相对于外面的倍率；实际看到的是这个值乘以 `contentScale`。 |
| `rimWidth` | `9.dp` | 透镜边缘折射带的宽度，从边缘向内量。 |
| `rimRefraction` | `6.dp` | 最外圈像素向内取样多深。 |
| `dispersionWidth` | `8.dp` | 透镜边缘色散（彩色边）带的宽度，内侧 40% 逐渐淡出。 |
| `dispersion` | `3.dp` | 色散的最大红蓝分离量，在两端最强。0 表示没有色散。 |
| `innerShadowRadius` | `6.dp` | 透镜边缘内阴影的模糊半径。 |
| `innerShadowOffsetY` | `4.dp` | 内阴影的垂直位移，形成上缘受光的斜面。 |
| `innerShadowAlpha` | `0.4f` | 内阴影的不透明度（0 = 关闭）。 |

#### `LiquidGlassSegmentedControlStyle.motion` (`LiquidGlassMotion`)

胶囊的弹簧和果冻变形。这里没有用到 `rubberBand`。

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
| `jellyStretchX` | `0.5f` | 每单位速度造成的宽度变化（越大越有果冻感，0 = 关闭）：往后面的标签移动时变宽，往前面移动时变窄。 |
| `jellyStretchY` | `0.2f` | 每单位速度造成的高度变化，方向和宽度相反。 |
| `jellyLimit` | `0.12f` | 上述变形的上限。0.2 时，透镜最多变宽 25% 或变窄 17%。请小于 1。 |

对这个组件没有作用：`rubberBand`。

#### `LiquidGlassSegmentedControlStyle.edge` (`LiquidGlassEdge`)

透镜和浮起式轨道边缘上的线。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

## `LiquidGlassButton`, `LiquidGlassIconButton`

浮起的玻璃按钮：胶囊形，放文字，或图标加文字。只放一个图标时用 `LiquidGlassIconButton`。

它是设计来浮在页面上的，请放进 `LiquidGlassScaffold` 的 `bar` 插槽，这样才会折射页面。没有背景内容时（放在页面里）是半透明的平面填充。不要自己把它放在底栏或 `LiquidGlassSurface` 的玻璃上；在 `LiquidGlassSurface` 里面时它会自己变成平面。

`LiquidGlassButton` 的圆形版本，放单个图标，直径是 `LiquidGlassButtonStyle.height`。请为图标提供内容说明（content description）。在 `modifier` 指定尺寸可以放大或缩小。

### `LiquidGlassButton` 的参数

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `onClick` | `() -> Unit` | 必填 | 点击、用键盘激活或由无障碍服务激活时调用。 |
| `modifier` | `Modifier` | `Modifier` | 应用在按钮上。 |
| `enabled` | `Boolean` | `true` | false 时不接受点击，内容变淡；有色调的按钮改用 `style.disabledTint`。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的内容；默认用 `LiquidGlassScaffold` 提供的，null = 平面填充。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassButtonStyle` | `LiquidGlassDefaults.buttonStyle(darkTheme)` | 所有可调的数值，见 `LiquidGlassButtonStyle`。 |
| `tint` | `Color` | `Color.Unspecified` | 给玻璃上色，用于唯一的主要操作；不指定就是透明玻璃。 |
| `content` | `@Composable RowScope.() -> Unit` | 必填 | 文字，或图标加文字，横向排列。颜色由内容自己决定。 |

### `LiquidGlassIconButton` 的参数

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `onClick` | `() -> Unit` | 必填 | 点击、用键盘激活或由无障碍服务激活时调用。 |
| `modifier` | `Modifier` | `Modifier` | 应用在按钮上。 |
| `enabled` | `Boolean` | `true` | false 时不接受点击，内容变淡；有色调的按钮改用 `style.disabledTint`。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的内容；默认用 `LiquidGlassScaffold` 提供的，null = 平面填充。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassButtonStyle` | `LiquidGlassDefaults.buttonStyle(darkTheme)` | 所有可调的数值，见 `LiquidGlassButtonStyle`。 |
| `tint` | `Color` | `Color.Unspecified` | 给玻璃上色，用于唯一的主要操作；不指定就是透明玻璃。 |
| `content` | `@Composable () -> Unit` | 必填 | 图标。请提供内容说明（content description）。 |

`LiquidGlassDefaults.buttonStyle(darkTheme)` 返回默认样式。

### `LiquidGlassButtonStyle`

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `height` | `48.dp` | `48.dp` | 按钮的高度，也是圆形按钮的直径。小于 48 dp 时，触摸范围仍是 48 dp。 |
| `horizontalPadding` | `18.dp` | `18.dp` | 胶囊按钮两端和内容之间的留白。 |
| `contentSpacing` | `6.dp` | `6.dp` | 内容各项目之间的间距，例如图标和文字。 |
| `glassColor` | `#FAFAFA` @ 0.62（API 31 以下为 0.95） | `#28282C` @ 0.72（API 31 以下为 0.95） | 玻璃表面的颜色（含透明度）；alpha 越低，透出越多页面，上面的字也越难读。 |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | 没有背景内容时（也就是放在页面里的按钮）代替玻璃的填充色。 |
| `tintAlpha` | `0.8f` | `0.8f` | 玻璃上色调的不透明度；越低越看得到后面的内容。 |
| `glowColor` | `white` @ 0.85 | `white` @ 0.28 | 从手指位置散开的光的颜色（含透明度）。 |
| `tintGlowColor` | `white` @ 0.3 | `white` @ 0.3 | 有色调按钮上的同一个值：比较淡，光在白色文字下方时文字仍读得到。 |
| `pressShade` | `black` @ 0.09 | `white` @ 0.03 | 按住时盖在整个按钮上的颜色（含透明度），让光在浅色玻璃上也看得出来。 |
| `glowRadius` | `72.dp` | `72.dp` | 光散开之后能到多远。 |
| `pressGrow` | `6.dp` | `6.dp` | 按住时按钮较长的那一边变长多少；整个按钮等比放大。 |
| `maxLean` | `5.dp` | `5.dp` | 按钮朝拖动中的手指最多偏移多远（0 = 不动）。 |
| `disabledAlpha` | `0.38f` | `0.38f` | 禁用按钮内容的不透明度。有色调的按钮淡得比较少（这个值的 1.6 倍），以保持可读。 |
| `disabledTint` | `#8E8E93` @ 0.7 | `#636366` @ 0.8 | 禁用的有色调按钮改用这个颜色（含透明度），不用它原本的色调。 |
| `focusColor` | `black` @ 0.75 | `white` @ 0.85 | 按钮有键盘焦点时焦点环的颜色。 |

#### `LiquidGlassButtonStyle.panel` (`LiquidGlassPanel`)

盖在页面上的磨砂玻璃。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `10.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `16.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1.5f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

#### `LiquidGlassButtonStyle.edge` (`LiquidGlassEdge`)

边缘上的线。默认关闭。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

#### `LiquidGlassButtonStyle.motion` (`LiquidGlassMotion`)

按钮用到的弹簧：`liftX` 放大、`releaseScale` 缩回、`follow` 偏向手指、`rubberBand` 弹回原位。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `follow` | `SpringConfig(1f, 1000f)` | 按钮偏向拖动中手指的弹簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下时按钮放大的弹簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手时按钮缩回的弹簧。 |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | 偏移之后弹回原位的弹簧。 |

对这个组件没有作用：`tapSlide`、`pressGlow`、`liftY`、`releaseGlow`、`velocity`、`jellyStretchX`、`jellyStretchY`、`jellyLimit`。

## `LiquidGlassSurface`

固定不动的磨砂玻璃面板，给浮起的一小组内容用，例如播放栏。触摸它不会有反应，但触摸也不会传到后面的页面。

放进 `LiquidGlassScaffold` 的 `bar` 插槽才会折射页面；没有背景内容时是半透明的平面填充。玻璃上不叠玻璃：它里面的 `LocalLiquidGlassBackdrop` 是 null，所以放在上面的 `LiquidGlassButton` 是平面的。

### 参数

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `modifier` | `Modifier` | `Modifier` | 应用在面板上。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的内容；默认用 `LiquidGlassScaffold` 提供的，null = 平面填充。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassSurfaceStyle` | `LiquidGlassDefaults.surfaceStyle(darkTheme)` | 所有可调的数值，见 `LiquidGlassSurfaceStyle`。 |
| `content` | `@Composable BoxScope.() -> Unit` | 必填 | 面板上的内容。内边距和颜色由内容自己决定。 |

`LiquidGlassDefaults.surfaceStyle(darkTheme)` 返回默认样式。

### `LiquidGlassSurfaceStyle`

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `cornerRadius` | `Dp.Unspecified` | `Dp.Unspecified` | 圆角矩形的圆角半径；`Dp.Unspecified` = 胶囊形。 |
| `glassColor` | `#FAFAFA` @ 0.68（API 31 以下为 0.95） | `#242428` @ 0.78（API 31 以下为 0.95） | 玻璃表面的颜色（含透明度）；alpha 越低，透出越多页面，上面的字也越难读。 |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | 没有背景内容时代替玻璃的填充色。 |

#### `LiquidGlassSurfaceStyle.panel` (`LiquidGlassPanel`)

盖在页面上的磨砂玻璃。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `14.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `20.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1.5f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

#### `LiquidGlassSurfaceStyle.edge` (`LiquidGlassEdge`)

边缘上的线。默认关闭。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |
