# LiquidGlassTabBar-Android

[English](README.md) · [繁體中文](README.zh-TW.md) · 简体中文

Jetpack Compose 的底部标签栏（以下称底栏）。按住选中胶囊时，它会变成一片玻璃透镜：浮起来，把底栏后面的画面模糊、折射，边缘带一圈很细的彩色边，还会随手指的速度微微变形。松手后停在最近的标签；单击则是胶囊滑向新的标签。

![拖着胶囊滑过底栏，再点一下标签](docs/images/drag.gif)

![按住胶囊时的四种样子](docs/images/styles.png)

上排浅色、下排深色；左边是默认样式，右边是 `clearStyle`。两张图都是在 API 33 模拟器上，从[示例 app](#示例-app) 截取的。

透镜是用 AGSL 着色器画的，需要 Android 13（API 33）。外观和动画背后的数值，是同一个 `LiquidGlassStyle` 对象的 47 个字段。每个字段的说明，以及透镜大小怎么算，都在[所有参数](#所有参数)。

## 要求

下表是这个库实际构建、运行时用的版本，更旧的工具版本没试过。

| | 版本 |
|---|---|
| Android | `minSdk` 24；透镜效果需要 API 33 以上；真机跑过 API 36 和 37，模拟器跑过 API 32 至 35 |
| Kotlin | 2.4.10 |
| Compose | BOM 2026.09.00（Compose 1.12） |
| Android Gradle Plugin | 9.2.1 |
| Gradle | 9.5.0 |
| JDK | 字节码 17，用 21 构建 |
| `compileSdk` | 37 |

模糊与折射来自 [Kyant0 的 backdrop 库](https://github.com/Kyant0/AndroidLiquidGlass) 2.0.1，会自动带进来。这个版本本身是用 Compose 1.12 和 Kotlin 2.4.10 构建的，项目如果用更旧的版本，依赖可能解析不了。

## 安装

从 JitPack：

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

任何标签的正确写法，都能在 <https://jitpack.io/#kizaki-R/LiquidGlassTabBar-Android> 查到。

也可以从源码引入：把 `liquidglass` 文件夹复制进项目（用 git submodule 也行），再 include 进来。如果 Gradle 找不到 `com.android.library` 插件，就在根目录的构建文件里、紧接着 application 插件声明它，版本用你自己的 AGP 版本，并加上 `apply false`。

```kotlin
// settings.gradle.kts
include(":liquidglass")

// app/build.gradle.kts
dependencies {
    implementation(project(":liquidglass"))
}
```

## 快速上手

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
                    Icons.Outlined.Home to "首页",
                    Icons.Outlined.Search to "搜索",
                    Icons.Outlined.Favorite to "收藏",
                    Icons.Outlined.Person to "我的",
                ).forEach { (icon, label) ->
                    LiquidGlassTab {
                        Icon(icon, contentDescription = label, tint = tint)
                    }
                }
            }
        },
    ) {
        MyScreen(selected) // 画面要延伸到底栏后面
    }
}
```

要 import 的是 `io.github.kizaki_r.liquidglass.LiquidGlassScaffold`、`LiquidGlassTabBar` 和 `LiquidGlassTab`。示例用 Material 3 的 `Icon`，图标来自 `androidx.compose.material:material-icons-core`；Material 3 不会把这个包对外提供，照抄示例就要自己加上。标签里放任何 composable 都可以。每个标签会告诉无障碍服务自己有没有被选中，名称则取自你放进去的 `contentDescription` 或文字。无障碍服务触发的点击同样走 `onTabSelected`，标签不用另外写点击处理。

Scaffold 会把你的画面录下来，让底栏有东西可以折射，整个设置就是这一层包装。另外有两条规则。真正的画面要放在 Scaffold 的内容里，而且要延伸到底栏后面，画面若在底栏上方就结束，玻璃就没有东西可以弯折。底栏则放在 `bar` 区，不要放进内容里，否则它会折射到自己。

`tabsCount` 是底栏里的格数。每一格都要有 `Modifier.weight(1f)`，`LiquidGlassTab` 已经加好了。

### 不是标签的中间按钮

用 `isSelectable` 标出那一格。胶囊会跳过它，它保留自己的点击。

```kotlin
LiquidGlassTabBar(
    selectedIndex = selected,
    onTabSelected = { selected = it },
    tabsCount = 5,
    isSelectable = { it != 2 },
) {
    LiquidGlassTab { Icon(Icons.Outlined.Home, "首页", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Search, "搜索", tint = tint) }
    Box(
        Modifier.weight(1f).fillMaxHeight().clickable { /* 打开发布界面 */ },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.Add, contentDescription = "新增", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Favorite, "收藏", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Person, "我的", tint = tint) }
}
```

### 再点一次当前的标签

选中项改变时才会调用 `onTabSelected`。点到已经选中的标签，要用 `onTabReselected` 接，常见用途是把列表滚回顶部。拖一圈又回到原位不算。

```kotlin
LiquidGlassTabBar(
    selectedIndex = selected,
    onTabSelected = { selected = it },
    onTabReselected = { scope.launch { listState.animateScrollToItem(0) } },
    tabsCount = 4,
) { /* ... */ }
```

### 不让用户进入某个标签

胶囊跟着 `selectedIndex` 走，App 自己改这个值也一样。如果某次选中不该成立（例如要先登录），在 `onTabSelected` 里不要改 `selectedIndex` 就好，胶囊大约半秒后会自己回去。

## 示例 app

`sample` 文件夹是一个小 app：底栏盖在可滚动的列表上，中间有一个按钮，还能切换通透样式和深色主题。

```bash
./gradlew :sample:installDebug
```

## 调整外观

从你主题的默认样式开始，只改要改的字段。

```kotlin
val base = LiquidGlassDefaults.style(darkTheme)
val style = base.copy(
    metrics = base.metrics.copy(barHeight = 60.dp, pillHeight = 54.dp), // 底栏和胶囊加高
    lens = base.lens.copy(liftScaleX = 1.6f, liftScaleY = 1.5f, dispersion = 3.dp), // 透镜放大，彩色边变细
    colors = base.colors.copy(panelColor = base.colors.panelColor.copy(alpha = 0.6f)), // 底栏更透
    motion = base.motion.copy(tapSlide = SpringConfig(0.85f, 300f)), // 单击后滑得慢一点
)

LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = style) { /* ... */ }
```

`darkTheme` 请传应用自己的主题。它的默认值是系统主题，应用如果有自己的深色切换，就会对不上。样式有七组：`metrics`、`panel`、`lens`、`colors`、`motion`、`edge`、`legibility`。请像上面那样，从原本的样式复制那一组再改。如果从头建一组（例如 `LiquidGlassLens(dispersion = 3.dp)`），没写到的字段都会回到库的默认值。

另外有一套现成样式 `LiquidGlassDefaults.clearStyle(darkTheme)`：底栏更透，玻璃外围多一条深色线，上下缘内侧多一道亮带。底栏后面的文字会透出深色的糊影，采用前请在自己的画面上确认图标还看得清楚。

```kotlin
LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = LiquidGlassDefaults.clearStyle(darkTheme)) { /* ... */ }
```

## 所有参数

同样的表格也单独放在 [docs/PARAMETERS.zh-CN.md](docs/PARAMETERS.zh-CN.md)。

<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->

滑动条、开关、分段控件、按钮和玻璃面板：[docs/CONTROLS.zh-CN.md](docs/CONTROLS.zh-CN.md)。跟随系统无障碍设置：[docs/PARAMETERS.zh-CN.md](docs/PARAMETERS.zh-CN.md#系统设置)。

### 透镜有多大

透镜没有自己的宽高字段，它是静止胶囊放大后的样子。最后一栏以宽 344 dp、5 格的底栏和默认样式为例。

| 画面上的东西 | 怎么算 | 例子 |
|---|---|---|
| 一格的宽度 | （底栏宽 − 2 × `metrics.contentPadding`）÷ `tabsCount` | 65.6 dp |
| 静止的胶囊 | （一格宽 + `metrics.pillExtraWidth`）× `metrics.pillHeight` | 75.6 × 48 dp |
| 按住时的透镜 | （胶囊宽 × `lens.liftScaleX`）×（胶囊高 × `lens.liftScaleY`） | 107.4 × 67.2 dp |
| 透镜里的图标 | `lens.tabLiftScale` × `lens.contentScale`，相对于透镜外的图标 | 1.15× |
| 按住时的底栏 | 宽 + `metrics.panelPressGrow`，高度按同样比例变大 | 356 × 55.9 dp |

想要指定大小的透镜，就用目标大小除以胶囊的大小。以这个例子来说，要 120 × 72 dp 的透镜，就设 `liftScaleX = 1.59f`、`liftScaleY = 1.5f`。快速移动时大小还会再变一点，见 `motion.jellyLimit`。

### 组件的参数

#### `LiquidGlassTabBar`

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

#### `LiquidGlassTab`

| 参数 | 默认值 | 作用 |
|---|---|---|
| `modifier` | `Modifier` | 应用在这一格上。 |
| `content` | 必填 | 图标、文字或其他内容，纵向排列。大小和静止时的颜色在这里自己设。 |

#### `LiquidGlassScaffold`

| 参数 | 默认值 | 作用 |
|---|---|---|
| `modifier` | `Modifier` | 应用在整个画面上。 |
| `bar` | 必填 | 放底栏的地方。这里是 `BoxScope`，可以用 `Modifier.align`。 |
| `backgroundColor` | `Color.Unspecified` | `content` 自己没画背景的地方，后面是什么颜色。只用于玻璃里看到的内容，不会画到屏幕上。`Color.Unspecified` = 主题的窗口背景（前提是它是纯色，而且系统为深色模式时它不是浅色）。 |
| `content` | 必填 | 你的画面，要延伸到底栏后面。 |

### `LiquidGlassStyle`

下面七组合起来就是 `LiquidGlassStyle`，共 47 个字段。长度单位是 dp，指按到底时在屏幕上的大小。

#### 尺寸与布局 (`metrics`)

底栏和选中胶囊的大小与布局。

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

#### 底栏玻璃 (`panel`)

底栏本身的磨砂玻璃，不含透镜。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `20.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

#### 透镜 (`lens`)

浮起的透镜，也就是按住时的选中胶囊。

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

#### 颜色 (`colors`)

玻璃的颜色，以及随主题而不同的透明度。浅色与深色的默认值不同。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8 | `#0C0C0E` @ 0.9 | 玻璃底栏表面的颜色（含透明度）。 |
| `restingPillColor` | `black` @ 0.08 | `white` @ 0.1 | 静止时灰色选中胶囊的颜色。 |
| `lensSeenBlur` | `6.dp` | `16.dp` | 透镜里看到的底栏的模糊；比 `panel.blur` 小，就能看到更多后方内容。 |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | 透镜里看到的底栏面板的不透明度倍率；越小透镜越透。 |
| `pressGlow` | `1f` | `0f` | 按住时跟着手指的白色柔光强度（0 = 关闭，1 = 全开）。 |

API 31 以下无法模糊，所以默认配色（这里和 `clearStyle` 都一样）的 `panelColor` 不透明度改为 0.95。自己设置的颜色不套用这一点。

#### 动画 (`motion`)

动画的快慢和手感。每个弹簧都是 `SpringConfig(dampingRatio, stiffness)`：刚度越高越快，阻尼比小于 1 会过冲。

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

#### 边缘线 (`edge`)

底栏和浮起的透镜边缘上的线。默认都关闭，`LiquidGlassDefaults.clearStyle` 会打开。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

#### 可读性 (`legibility`)

标签文字和后方玻璃之间的最低对比度。默认关闭。Android 13 起在模糊之后逐像素应用；更旧的版本改为让底栏面板更不透明。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `minContrast` | `1f` | 标签文字和后方玻璃之间的最低对比度（WCAG 比值，1 到 21）。1 = 关闭；4.5 是 AA 级。选中的标签也算在内：胶囊底下的玻璃会按底栏 `accentColor` 的需要调整，所以胶囊可能比底栏其他部分亮或暗。 |
| `labelColor` | `Color.Unspecified` | 未选中的标签文字的颜色。Unspecified = 浅色主题为黑，深色主题为白。任何玻璃都达不到 `minContrast` 的颜色，后面会垫纯白或纯黑。 |

### `clearStyle` 改了哪些值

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

### 不能调整的部分

这些没有对应的字段：底栏和透镜的胶囊外形、两者外围的柔和阴影和细高光、底栏自己边缘的淡淡彩边、标签内各项目之间 1 dp 的间距，以及每格等宽。

<!-- end of parameters -->

## 搭配 AI 编程助手

`skills/liquid-glass-tab-bar` 文件夹是一个 Claude Code 技能，内容是怎么加上这个底栏、哪个字段对应哪种外观，以及哪些错要避开。

Claude Code 用插件安装：

```bash
claude plugin marketplace add kizaki-R/LiquidGlassTabBar-Android
claude plugin install liquid-glass-tab-bar@liquid-glass-tab-bar --scope user
```

其他助手可以用 [Skills CLI](https://skills.sh)，它会读同一个文件夹：

```bash
npx skills add kizaki-R/LiquidGlassTabBar-Android -g
```

也可以手动把文件夹复制到项目的 `.claude/skills/`（或 `~/.claude/skills/`）。Claude Code 的两个命令，在 Windows 的 Claude Code 2.1.319 上安装成功了；`npx skills` 那条还没跑过。

## 工作方式

底栏分三层。

1. 玻璃面板。把底栏后面的内容模糊、轻微折射，上面再画你的标签。
2. 面板和标签的隐藏副本，另外录成一个 backdrop。除了透镜，没有东西会显示它。
3. 胶囊。静止时是一个灰色胶囊。按住后放大到原来的 1.42 × 1.40，透过它同时看到页面和隐藏的副本。副本以透镜中心缩到 0.92，所以透镜边缘和面板边缘之间，会露出约 8 dp 的真实画面。

这约 8 dp 的距离，决定边缘能往内取样多深。backdrop 库自己的透镜，在屏幕上大约往内取样 9 到 17 dp，一定落在面板副本上，所以边缘的光影从来不随后面的内容变化。这里的透镜是自写的着色器，由库的版本改写，默认的 `lens.rimRefraction` 6 dp 留在这段距离以内；超过约 8 dp，就会变回那种固定的样子。

彩色边在着色器里有自己的宽度和强度，不再依赖折射量，因为面板亮边所在的位置，折射量几乎是零。

## 限制

- 只支持 Android。透镜需要 API 33；API 32 会跳过透镜着色器，胶囊画成没有折射和彩边的半透明形状，这条路径只在模拟器跑过，浅色和深色主题都有；API 32 以下还没跑过。
- 真机跑过两部手机：Android 16（API 36）和 Android 17（API 37）；另在 x86_64 模拟器跑过 API 32 至 35。模拟器是软件渲染，不能代表帧率。低端机型的性能没有测过，也没有计划测；目标机型若在意流畅度，请自行实测。
- 彩色边很细，内容里有锐利边缘的地方最容易看到，纯色背景上很淡。
- 从右到左的布局在一部手机（API 37）和 API 33 模拟器跑过，只试了浅色主题。
- 选中状态是在一部手机和模拟器上，从无障碍信息读出来确认的；无障碍服务触发的点击只有 JVM 上的自动测试验证过。两者都还没用 TalkBack 实际听过。
- 每格等宽、排成一行。徽标、文字标签之类的东西，放在你传进来的标签内容里。

## 来源与许可

建立在 Kyant0 的 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（backdrop 2.0.1、shapes 1.2.1）之上。拖动动画、交互高光、拖动手势检测，以及透镜着色器的折射数学，改写自该项目（Apache-2.0）；[NOTICE](NOTICE) 有逐项列出。

以 [Apache License 2.0](LICENSE) 授权。
