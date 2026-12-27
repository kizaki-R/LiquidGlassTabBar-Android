# LiquidGlassTabBar-Android

[English](README.md) · [繁體中文](README.zh-TW.md) · 简体中文

Jetpack Compose 的玻璃组件，主角是底部标签栏（以下称底栏）。按住选中胶囊时，它会变成一片玻璃透镜：浮起来，把底栏后面的画面模糊、折射，边缘带一圈很细的彩色边，还会随手指的速度微微变形。松手后停在最近的标签；单击则是胶囊滑向新的标签。滑动条、开关、分段控件、按钮和面板用的是同一种玻璃。

[安装](#安装) · [快速上手](#快速上手) · [其他组件](#其他组件) · [触摸、键盘与无障碍](#触摸键盘与无障碍) · [调整外观](#调整外观) · [所有参数](#所有参数) · [旧版 Android](#旧版-android) · [限制](#限制) · [更新记录](CHANGELOG.md)（英文）

![拖着胶囊滑过底栏，再点一下标签](docs/images/drag.gif)

![按住胶囊时的四种样子](docs/images/styles.png)

上排浅色、下排深色；左边是默认样式，右边是 `clearStyle`。两张图都是在 API 33 模拟器上，从[示例 app](#示例-app) 截取的。

## 里面有哪些组件

| 组件 | 是什么 | 放哪里 |
|---|---|---|
| [`LiquidGlassTabBar`](#快速上手)、`LiquidGlassTab` | 有拖动透镜的底栏，以及其中一格标签 | Scaffold 的 `bar` 区 |
| [`LiquidGlassScaffold`](#快速上手) | 包住你的画面并录下来，让上面的玻璃有东西可以弯折 | 画面最外层 |
| [`LiquidGlassSlider`](#放在页面里) | 滑动条，可以连续，也可以有停靠点 | 页面里 |
| [`LiquidGlassSwitch`](#放在页面里) | 开关 | 页面里 |
| [`LiquidGlassSegmentedControl`](#放在页面里) | 一排 2 到 5 个左右的选项 | 页面里，或放进 `bar` 区浮起来 |
| [`LiquidGlassButton`](#浮在页面上)、`LiquidGlassIconButton` | 放文字的胶囊按钮、放图标的圆形按钮 | `bar` 区；放在页面里是平面填充 |
| [`LiquidGlassSurface`](#浮在页面上) | 固定不动的面板，给浮起的一小组内容用，例如播放栏 | `bar` 区 |

![按住中的开关、滑动条和分段控件，加上两个按钮，浅色和深色](docs/images/controls.png)

图里的开关、滑动条和分段控件都正被按住，松开时是实心的。按钮放在页面里，所以是平的。这张图来自同一个 app 和模拟器。

除了 Scaffold 和单个标签，每个组件都有自己的样式，里面是大小、颜色、折射和弹簧的数值。[可以调整哪些](#可以调整哪些)列出每个组件有几项设置、管外观的哪一部分；底下的表格则是每一项的说明和默认值。

透镜是用 AGSL 着色器画的，需要 Android 13（API 33）；[旧版 Android](#旧版-android) 的外观比较简单。

## 要求

下表是这个库实际构建、运行时用的版本，更旧的工具版本没试过。

| | 版本 |
|---|---|
| Android | `minSdk` 24；透镜效果需要 API 33 以上；`v0.4.0` 在 API 36（真机）和 API 33（模拟器）跑过，更早的版本另外跑过 API 37（真机）和 API 32、34、35（模拟器） |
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

tag 要照原样写，包含前面的 `v`。这一页写的是 `v0.4.0`；`v0.3.0` 和更早的版本只有底栏。任何 tag 或提交的正确写法，都能在 <https://jitpack.io/#kizaki-R/LiquidGlassTabBar-Android> 查到。

也可以从源码引入：把 `liquidglass` 文件夹复制进项目（用 git submodule 也行），再 include 进来。如果 Gradle 找不到 `com.android.library` 插件，就在根目录的构建文件里、紧接着 application 插件声明它，版本用你自己的 AGP 版本，并加上 `apply false`。

```kotlin
// settings.gradle.kts
include(":liquidglass")

// app/build.gradle.kts
dependencies {
    implementation(project(":liquidglass"))
}
```

### 从 0.3.0 升级

- 删掉 `LiquidGlassTab` 的 `onClick` 参数。旧写法还能编译，行为不变，只会出现弃用警告。
- 用户自己选标签时才会调用 `onTabSelected`，应用自己改 `selectedIndex` 时不再调用。如果你靠后者做事，请把那段移到改索引的地方。
- `onTabSelected` 之后 `selectedIndex` 没有变，胶囊大约半秒后会自己回去；以前会停在被拒绝的标签上。
- Android 11 及以下，底栏默认的不透明度是 95%；以前浅色是 80%、深色是 90%。

其他改动见[更新记录](CHANGELOG.md)（英文）。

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

库里的东西都在 `io.github.kizaki_r.liquidglass` 这个包里，这个示例要 import 其中的 `LiquidGlassScaffold`、`LiquidGlassTabBar` 和 `LiquidGlassTab`。示例用 Material 3 的 `Icon`，图标来自 `androidx.compose.material:material-icons-core`；Material 3 不会把这个包对外提供，照抄示例就要自己加上。标签里放任何 composable 都可以。每个标签会告诉无障碍服务自己有没有被选中，名称则取自你放进去的 `contentDescription` 或文字。无障碍服务触发的点击同样走 `onTabSelected`，标签不用另外写点击处理。

Scaffold 会把你的画面录下来，让底栏有东西可以折射，整个设置就是这一层包装。另外有两条规则。真正的画面要放在 Scaffold 的内容里，而且要延伸到底栏后面，画面若在底栏上方就结束，玻璃就没有东西可以弯折。底栏则要放在 `bar` 区；放进内容里，它找不到录下来的画面，会直接报错停止，错误信息会写明原因。

`tabsCount` 是底栏里的格数。每一格都要有 `Modifier.weight(1f)`，`LiquidGlassTab` 已经加好了。

### 对话框、缩放与背景

- 对话框、弹出窗口、底部面板都是独立的窗口，录下来的画面在那里对不准。要在里面用玻璃，就在那个窗口里再放一个 `LiquidGlassScaffold`。
- 不要单独缩放底栏（例如用 `Modifier.scale`），否则玻璃里的画面会和页面错开。请让整个 Scaffold 一起动，或用 offset 移动底栏。
- 画面没有自己画背景的地方，玻璃会用主题的窗口背景。那里实际透出的如果是别的颜色，就把它传给 `backgroundColor`。
- 如果布局是自己搭的、自己传 `backdrop`，不要在它录制的内容里使用它，否则应用会在原生代码里崩溃。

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

## 其他组件

### 放在页面里

滑动条、开关和分段控件平时是实心的，碰到才会浮起来变成透镜。透镜弯折的是组件自己的轨道，所以不需要 Scaffold。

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
            steps = 4, // 停在 1、2、3、4；不写就是连续的滑动条
            darkTheme = darkTheme,
        )
        LiquidGlassSwitch(checked = sound, onCheckedChange = { sound = it }, darkTheme = darkTheme)
        LiquidGlassSegmentedControl(
            selectedIndex = view,
            onSelectedIndexChange = { view = it },
            labels = listOf("列表", "网格", "地图"),
            darkTheme = darkTheme,
        )
    }
}
```

滑动条也可以从范围中间的某一点开始填充，并在手指松开时通知你。分段里可以放图标或任何内容：

```kotlin
var balance by remember { mutableFloatStateOf(0f) }
LiquidGlassSlider(
    value = balance,
    onValueChange = { balance = it },
    onValueChangeFinished = { /* 在这里存一次就好，不用每动一下就存 */ },
    valueRange = -1f..1f,
    neutralValue = 0f, // 从中间开始填充
)

var layout by remember { mutableIntStateOf(0) }
LiquidGlassSegmentedControl(
    selectedIndex = layout,
    onSelectedIndexChange = { layout = it },
    count = 2,
) { index ->
    if (index == 0) Icon(Icons.Outlined.Home, contentDescription = "首页", tint = tint)
    else Icon(Icons.Outlined.Place, contentDescription = "附近", tint = tint)
}
```

一切以你的状态为准。在回调里不改状态，滑动条的滑块会留在原位，另外两个大约半秒后自己回去。

### 浮在页面上

按钮和面板要放进 Scaffold 的 `bar` 区才是玻璃，因为那里后面有页面。

```kotlin
LiquidGlassScaffold(
    bar = {
        LiquidGlassIconButton(
            onClick = { /* 滚回顶部 */ },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
        ) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "回到顶部", tint = tint) }

        LiquidGlassSurface(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth()) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("正在播放", Modifier.weight(1f), color = tint)
                LiquidGlassButton(onClick = { /* 暂停 */ }) { Text("暂停", color = tint) }
            }
        }
    },
) { MyScreen(0) }
```

玻璃上不叠玻璃，所以像这样放在面板上的按钮是平的。分段控件放进这一区也会浮起来，轨道变成磨砂玻璃。想突出某一个操作，就给那个按钮 `tint`：

```kotlin
LiquidGlassButton(onClick = { /* 保存 */ }, tint = Color(0xFF1668E3)) { Text("保存", color = Color.White) }
```

## 触摸、键盘与无障碍

| 组件 | 触摸 | 键盘 | 无障碍角色 |
|---|---|---|---|
| 底栏 | 点标签，或按住底栏拖动，胶囊停在最近的标签 | 还不支持 | 标签，并报告是否选中 |
| 滑动条 | 拖滑块、在轨道上横向拖，或点轨道 | 左右键：一个停靠点，没设 `steps` 时是 1%；Page Up／Down：10%，一个停靠点比较大时就走一个；Home／End | 范围内的数值，可以由服务设置 |
| 开关 | 点、拖或快速一拨 | Enter、空格键 | 开关 |
| 分段控件 | 点，或按住横向拖 | 还不支持 | 单选按钮，并报告是否选中 |
| 按钮 | 点；移到外面才松手就取消 | Enter、空格键 | 按钮 |
| 玻璃面板 | 没有动作，但会挡住触摸，不让它传到后面的页面 | | |

从滑动条、开关或分段控件上开始的纵向滑动，会滚动外面的页面。滑动条、开关和按钮取得键盘焦点时会画出一圈外框。图标要给 `contentDescription`，否则那个标签或按钮就没有名称。

## 示例 app

`sample` 文件夹是一个小 app：底栏盖在可滚动的列表上，中间有一个按钮，另有一页放其他组件，也能在那里打开通透样式、深色主题，以及标签的最低对比。界面有英文、繁体中文和简体中文。

```bash
./gradlew :sample:installDebug
```

## 调整外观

从你主题的默认样式开始，只改要改的字段。底栏最常动到的是这些：

| 想改什么 | 字段 | 怎么改 |
|---|---|---|
| 透镜大小 | `lens.liftScaleX`, `lens.liftScaleY` | 相对于静止的胶囊，1 = 不放大 |
| 透镜边缘把后面弯折多深 | `lens.rimRefraction`, `lens.rimWidth` | 底栏的 `rimRefraction` 请小于约 8 dp |
| 彩色边 | `lens.dispersion`, `lens.dispersionWidth` | 0 = 没有 |
| 透镜里图标和底栏的大小 | `lens.contentScale`, `lens.tabLiftScale` | 1 = 和外面一样 |
| 透镜里面有多透 | `colors.lensSeenSurfaceAlpha`, `colors.lensSeenBlur` | 越低越透 |
| 底栏有多雾 | `panel.blur` | 0 = 不模糊 |
| 底栏有多透 | `colors.panelColor` | 改它的 alpha |
| 底栏后面的颜色有多鲜艳 | `panel.saturation` | 1 = 不变 |
| 底栏和胶囊的高度 | `metrics.barHeight`, `metrics.pillHeight` | 单位 dp |
| 单击后滑过去的速度 | `motion.tapSlide` | 刚度越低越慢 |
| 松手后玻璃消退、透镜缩回的速度 | `motion.releaseGlow`, `motion.releaseScale` | 刚度越低越慢 |
| 果冻变形 | `motion.jellyStretchX`, `motion.jellyStretchY`, `motion.jellyLimit` | 0 = 没有 |
| 边缘的深色外线和亮边 | `edge.outlineAlpha`, `edge.lightAlpha` | 0 = 没有 |
| 标签和玻璃之间的对比 | `legibility.minContrast` | 1 = 关闭，4.5 = WCAG AA |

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

还有两项默认是关的。`legibility` 会让标签和玻璃之间保持最低对比，不管后面滚过什么内容；`adaptedTo` 会跟随系统的对比度和“移除动画”设置。

```kotlin
val style = LiquidGlassDefaults.clearStyle(darkTheme)
    .copy(legibility = LiquidGlassLegibility(minContrast = 4.5f)) // 至少 4.5:1，前提是标签颜色做得到
    .adaptedTo(rememberLiquidGlassSystemSettings()) // 系统要求时提高对比，或取消变形

LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = style) { /* ... */ }
```

### 其他组件

做法一样，只是各有自己的样式函数：`sliderStyle`、`switchStyle`、`segmentedControlStyle`、`buttonStyle`、`surfaceStyle`。

```kotlin
val base = LiquidGlassDefaults.sliderStyle(darkTheme, accentColor = Color(0xFF34A853))
val style = base.copy(
    metrics = base.metrics.copy(trackHeight = 8.dp, thumbWidth = 44.dp), // 轨道加粗，滑块加宽
    lens = base.lens.copy(liftScaleX = 1.3f, dispersion = 0.dp), // 透镜变小，不要彩色边
)

LiquidGlassSlider(value = volume, onValueChange = { volume = it }, darkTheme = darkTheme, style = style)
```

强调色是 `sliderStyle` 和 `switchStyle` 的参数；分段控件在调用时传 `accentColor`，按钮则传 `tint`。`lens`、`motion`、`panel`、`edge` 在每个组件里字段都相同，哪个组件用不到哪一项，它的表格会写明。

## 所有参数

同样的表格也单独成页：底栏和系统设置在 [docs/PARAMETERS.zh-CN.md](docs/PARAMETERS.zh-CN.md)，其他组件在 [docs/CONTROLS.zh-CN.md](docs/CONTROLS.zh-CN.md)。

<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->

### 可以调整哪些

调用参数是写在 composable 上的；样式字段管外观和动画，从默认样式用 `copy` 改。对该组件没有作用的字段不计入。下面先是底栏的表格，接着是其他组件，最后是系统设置。

| 组件 | 设置 | 样式管哪些 |
|---|---|---|
| `LiquidGlassTabBar` | 调用参数 11 个<br>样式字段 47 个 | `metrics`（8）：尺寸和间距<br>`panel`（4）：磨砂玻璃的模糊、边缘折射、饱和度<br>`lens`（11）：透镜大小、折射、彩色边、内阴影<br>`colors`（5）：颜色和不透明度<br>`motion`（12）：速度和回弹、果冻变形<br>`edge`（5）：深色外线、亮边<br>`legibility`（2）：标签和玻璃之间的对比 |
| `LiquidGlassTab` | 调用参数 2 个 | 没有样式。 |
| `LiquidGlassScaffold` | 调用参数 4 个 | 没有样式。 |
| `LiquidGlassSlider` | 调用参数 10 个<br>样式字段 46 个 | `metrics`（10）：尺寸和间距<br>`lens`（10）：透镜大小、折射、彩色边、内阴影<br>`colors`（9）：颜色和不透明度<br>`motion`（12）：速度和回弹、果冻变形<br>`edge`（5）：深色外线、亮边 |
| `LiquidGlassSwitch` | 调用参数 6 个<br>样式字段 45 个 | 轨道和滑块的大小与颜色、阴影、禁用时的样子（19）<br>`lens`（10）：透镜大小、折射、彩色边、内阴影<br>`motion`（11）：速度和回弹、果冻变形<br>`edge`（5）：深色外线、亮边 |
| `LiquidGlassSegmentedControl` | 调用参数 10 个；用 `labels` 时 9 个<br>样式字段 48 个 | 轨道、胶囊和标签的大小、颜色、阴影（12）<br>`glassColors`（5）：浮起时的颜色和不透明度<br>`panel`（4）：磨砂玻璃的模糊、边缘折射、饱和度<br>`lens`（11）：透镜大小、折射、彩色边、内阴影<br>`motion`（11）：速度和回弹、果冻变形<br>`edge`（5）：深色外线、亮边 |
| `LiquidGlassButton`<br>`LiquidGlassIconButton` | 调用参数 8 个<br>样式字段 28 个 | 大小、玻璃和着色、手指下的光、禁用时的样子（15）<br>`panel`（4）：磨砂玻璃的模糊、边缘折射、饱和度<br>`edge`（5）：深色外线、亮边<br>`motion`（4）：速度和回弹 |
| `LiquidGlassSurface` | 调用参数 5 个<br>样式字段 12 个 | 圆角、玻璃的颜色（3）<br>`panel`（4）：磨砂玻璃的模糊、边缘折射、饱和度<br>`edge`（5）：深色外线、亮边 |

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

#### 底栏玻璃 (`panel`)

底栏本身的磨砂玻璃，不含透镜。类是 `LiquidGlassPanel`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `20.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

#### 透镜 (`lens`)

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

#### 颜色 (`colors`)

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

#### 动画 (`motion`)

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

#### 边缘线 (`edge`)

底栏和浮起的透镜边缘上的线。默认都关闭，`LiquidGlassDefaults.clearStyle` 会打开。类是 `LiquidGlassEdge`。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

#### 可读性 (`legibility`)

标签文字和后方玻璃之间的最低对比度。默认关闭。Android 13 起在模糊之后逐像素应用；更旧的版本改为让底栏面板更不透明。类是 `LiquidGlassLegibility`。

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

### 其他组件的参数表

点组件名称就会展开它的表格。

表格里是 `LiquidGlassDefaults` 给各组件的值。`lens`、`motion`、`panel`、`edge` 和 `glassColors` 用的类底栏也在用，所以大部分说明是按底栏写的：“底栏”读作该组件的玻璃或轨道，“胶囊”读作它的滑块或胶囊，“标签”读作它移过去的选项。改某一组时请用 `copy`，例如 `style.lens.copy(...)`：自己从头建的 `lens`、`motion`、`panel` 或 `edge`，拿到的是库的默认值，不是这个组件的值。每个弹簧都是 `SpringConfig(dampingRatio, stiffness)`：刚度越高越快，阻尼比小于 1 会过冲。

<details>
<summary><code>LiquidGlassSlider</code>：调用参数 10 个，样式字段 46 个</summary>

放在页面里使用的水平滑动条。静止时是胶囊轨道和实心滑块；触摸时滑块浮起成透明的透镜，边缘看得到弯折的轨道。不需要背景内容：透镜折射的是滑动条自己轨道的副本。

#### 参数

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

#### `LiquidGlassDefaults.sliderStyle`

| 参数 | 类型 | 浅色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 选浅色或深色的数值。 |
| `accentColor` | `Color` | `#007AFF` | `#0A84FF` | 轨道的填充部分和焦点环的颜色。 |

#### `LiquidGlassSliderStyle`

##### `LiquidGlassSliderStyle.metrics` (`LiquidGlassSliderMetrics`)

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

##### `LiquidGlassSliderStyle.lens` (`LiquidGlassLens`)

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

##### `LiquidGlassSliderStyle.colors` (`LiquidGlassSliderColors`)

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

##### `LiquidGlassSliderStyle.motion` (`LiquidGlassMotion`)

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

##### `LiquidGlassSliderStyle.edge` (`LiquidGlassEdge`)

浮起透镜边缘上的线；在纯色背景上有助于看出透镜。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0.12f` | `0.5f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0.6f` | `0.35f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

</details>

<details>
<summary><code>LiquidGlassSwitch</code>：调用参数 6 个，样式字段 45 个</summary>

开关。静止时是平面轨道和实心滑块；触摸时滑块浮起成透明的透镜，在边缘把轨道折弯。不使用页面的背景内容，所以放在哪里都能用，有没有 `LiquidGlassScaffold` 都可以。

#### 参数

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `checked` | `Boolean` | 必填 | 开关是否打开。值一变，滑块就跟着移动。 |
| `onCheckedChange` | `((Boolean) -> Unit)?` | 必填 | 用户拨动开关时调用；请相应更新 `checked`。大约半秒后还没变，滑块会退回去。传 null 时开关只显示状态，本身没有触摸和语义信息，用于整行自身是 `toggleable` 的情况。 |
| `modifier` | `Modifier` | `Modifier` | 应用在开关上。 |
| `enabled` | `Boolean` | `true` | false 时开关变淡，不接受触摸。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassSwitchStyle` | `LiquidGlassDefaults.switchStyle(darkTheme)` | 所有可调的数值，见 `LiquidGlassSwitchStyle`。 |

#### `LiquidGlassDefaults.switchStyle`

| 参数 | 类型 | 浅色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 选浅色或深色的数值。 |
| `accentColor` | `Color` | `#1668E3` | `#2F81F7` | 打开时的轨道和焦点环的颜色。默认值和关闭时的轨道一样，与白色滑块的对比至少 3:1。 |

#### `LiquidGlassSwitchStyle`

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

##### `LiquidGlassSwitchStyle.lens` (`LiquidGlassLens`)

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

##### `LiquidGlassSwitchStyle.motion` (`LiquidGlassMotion`)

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

##### `LiquidGlassSwitchStyle.edge` (`LiquidGlassEdge`)

浮起透镜边缘上的线，让它在纯色背景上也看得见。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0.2f` | `0.5f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `1f` | `1f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0.7f` | `0.35f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

</details>

<details>
<summary><code>LiquidGlassSegmentedControl</code>：调用参数 10 个；用 <code>labels</code> 时 9 个，样式字段 48 个</summary>

分段控件：一排等宽的分段，用于关系密切的几个选项，例如筛选条件或视图模式。

放在页面里时不需要其他东西。放进 `LiquidGlassScaffold` 的 `bar` 插槽（或传入代表后方内容的 `backdrop`）就会浮起：轨道是磨砂玻璃，透镜里也看得到页面。

#### 参数：自定义内容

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

#### 参数：文字标签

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

#### `LiquidGlassSegmentedControlStyle`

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

##### `LiquidGlassSegmentedControlStyle.glassColors` (`LiquidGlassColors`)

浮起式控件（有背景内容时）用的：玻璃表面、静止胶囊、按住时的柔光和透镜里的画面。

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8（API 31 以下为 0.95） | `#242428` @ 0.78（API 31 以下为 0.95） | 玻璃底栏表面的颜色（含透明度）。 |
| `restingPillColor` | `black` @ 0.12 | `white` @ 0.2 | 静止时灰色选中胶囊的颜色。 |
| `lensSeenBlur` | `6.dp` | `16.dp` | 透镜里看到的底栏的模糊；比 `panel.blur` 小，就能看到更多后方内容。 |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | 透镜里看到的底栏面板的不透明度倍率；越小透镜越透。 |
| `pressGlow` | `0f` | `0f` | 按住时跟着手指的白色柔光强度（0 = 关闭，1 = 全开）。 |

##### `LiquidGlassSegmentedControlStyle.panel` (`LiquidGlassPanel`)

浮起式控件的磨砂轨道。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `14.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

##### `LiquidGlassSegmentedControlStyle.lens` (`LiquidGlassLens`)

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

##### `LiquidGlassSegmentedControlStyle.motion` (`LiquidGlassMotion`)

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

##### `LiquidGlassSegmentedControlStyle.edge` (`LiquidGlassEdge`)

透镜和浮起式轨道边缘上的线。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

</details>

<details>
<summary><code>LiquidGlassButton</code>, <code>LiquidGlassIconButton</code>：调用参数 8 个，样式字段 28 个</summary>

浮起的玻璃按钮：胶囊形，放文字，或图标加文字。只放一个图标时用 `LiquidGlassIconButton`。

它是设计来浮在页面上的，请放进 `LiquidGlassScaffold` 的 `bar` 插槽，这样才会折射页面。没有背景内容时（放在页面里）是半透明的平面填充。不要自己把它放在底栏或 `LiquidGlassSurface` 的玻璃上；在 `LiquidGlassSurface` 里面时它会自己变成平面。

`LiquidGlassButton` 的圆形版本，放单个图标，直径是 `LiquidGlassButtonStyle.height`。请为图标提供内容说明（content description）。在 `modifier` 指定尺寸可以放大或缩小。

#### `LiquidGlassButton` 的参数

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

#### `LiquidGlassIconButton` 的参数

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

#### `LiquidGlassButtonStyle`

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

##### `LiquidGlassButtonStyle.panel` (`LiquidGlassPanel`)

盖在页面上的磨砂玻璃。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `10.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `16.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1.5f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

##### `LiquidGlassButtonStyle.edge` (`LiquidGlassEdge`)

边缘上的线。默认关闭。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

##### `LiquidGlassButtonStyle.motion` (`LiquidGlassMotion`)

按钮用到的弹簧：`liftX` 放大、`releaseScale` 缩回、`follow` 偏向手指、`rubberBand` 弹回原位。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `follow` | `SpringConfig(1f, 1000f)` | 按钮偏向拖动中手指的弹簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下时按钮放大的弹簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手时按钮缩回的弹簧。 |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | 偏移之后弹回原位的弹簧。 |

对这个组件没有作用：`tapSlide`、`pressGlow`、`liftY`、`releaseGlow`、`velocity`、`jellyStretchX`、`jellyStretchY`、`jellyLimit`。

</details>

<details>
<summary><code>LiquidGlassSurface</code>：调用参数 5 个，样式字段 12 个</summary>

固定不动的磨砂玻璃面板，给浮起的一小组内容用，例如播放栏。触摸它不会有反应，但触摸也不会传到后面的页面。

放进 `LiquidGlassScaffold` 的 `bar` 插槽才会折射页面；没有背景内容时是半透明的平面填充。玻璃上不叠玻璃：它里面的 `LocalLiquidGlassBackdrop` 是 null，所以放在上面的 `LiquidGlassButton` 是平面的。

#### 参数

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `modifier` | `Modifier` | `Modifier` | 应用在面板上。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的内容；默认用 `LiquidGlassScaffold` 提供的，null = 平面填充。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。 |
| `style` | `LiquidGlassSurfaceStyle` | `LiquidGlassDefaults.surfaceStyle(darkTheme)` | 所有可调的数值，见 `LiquidGlassSurfaceStyle`。 |
| `content` | `@Composable BoxScope.() -> Unit` | 必填 | 面板上的内容。内边距和颜色由内容自己决定。 |

`LiquidGlassDefaults.surfaceStyle(darkTheme)` 返回默认样式。

#### `LiquidGlassSurfaceStyle`

| 参数 | 浅色 | 深色 | 作用 |
|---|---|---|---|
| `cornerRadius` | `Dp.Unspecified` | `Dp.Unspecified` | 圆角矩形的圆角半径；`Dp.Unspecified` = 胶囊形。 |
| `glassColor` | `#FAFAFA` @ 0.68（API 31 以下为 0.95） | `#242428` @ 0.78（API 31 以下为 0.95） | 玻璃表面的颜色（含透明度）；alpha 越低，透出越多页面，上面的字也越难读。 |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | 没有背景内容时代替玻璃的填充色。 |

##### `LiquidGlassSurfaceStyle.panel` (`LiquidGlassPanel`)

盖在页面上的磨砂玻璃。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `blur` | `14.dp` | 底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底栏边缘折射带的宽度。 |
| `rimRefraction` | `20.dp` | 边缘折射带把后方内容弯折的强度。 |
| `saturation` | `1.5f` | 底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。 |

##### `LiquidGlassSurfaceStyle.edge` (`LiquidGlassEdge`)

边缘上的线。默认关闭。

| 参数 | 默认值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 紧贴玻璃外侧的深色线的宽度。 |
| `outlineAlpha` | `0f` | 深色线在左右两端的不透明度（0 = 关闭）。 |
| `outlineTopBottom` | `0.4f` | 深色线在上下缘的强度，相对于左右两端。 |
| `lightWidth` | `1.dp` | 上下缘内侧亮带的宽度。 |
| `lightAlpha` | `0f` | 亮带的不透明度，往左右两端淡出（0 = 关闭）。 |

</details>

### 系统设置

系统的无障碍设置对玻璃的要求。Android 没有公开的“降低透明度”设置；如果你的应用自己有这个开关，把 `contrast` 设为 1。

要把设置传给 `adaptedTo` 才会有变化。

```kotlin
style = LiquidGlassDefaults.style(darkTheme).adaptedTo(rememberLiquidGlassSystemSettings())
```

#### `LiquidGlassSystemSettings`

| 参数 | 默认值 | 作用 |
|---|---|---|
| `contrast` | `0f` | 系统要求提高多少对比度，0 到 1：颜色对比度（Android 14 起）、高对比度文字（Android 16 起）。 |
| `removeAnimations` | `false` | 系统已关闭动画。 |

#### `rememberLiquidGlassSystemSettings()`

这台设备的 `LiquidGlassSystemSettings`，设置变化时随之更新。

#### `LiquidGlassStyle.adaptedTo`

按 `settings` 调整后的这个样式；设置没有任何要求时保持原样：要求更高对比度时玻璃更不透明、静止胶囊更明显、边缘线更明显；动画关闭时没有果冻拉伸，也没有橡皮筋效果。这是给底栏用的；其他控件的样式目前没有这个函数。

| 参数 | 类型 | 默认值 | 作用 |
|---|---|---|---|
| `settings` | `LiquidGlassSystemSettings` | 必填 | 要依据的设置，通常是 `rememberLiquidGlassSystemSettings()`。 |

<!-- end of parameters -->

## 搭配 AI 编程助手

`skills/liquid-glass-tab-bar` 文件夹是一个 Claude Code 技能，内容是怎么加上这个底栏和其他组件、哪个字段对应哪种外观，以及哪些错要避开。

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

滑动条、开关和分段控件用同一种透镜，看的是自己轨道的隐藏副本。透镜要到第一次触碰才建立，放了很多组件的页面打开时负担比较小。

## 旧版 Android

这个库从 Android 7（API 24）就能安装，组件和参数都一样，差别在玻璃的样子：

| | Android 13 及以上 | Android 12（API 31、32） | Android 11 及以下 |
|---|---|---|---|
| 玻璃后面的模糊和饱和度 | 有 | 有 | 没有，改用不透明度 95% 的默认颜色 |
| 透镜和面板边缘的弯折、彩色边 | 有 | 没有；胶囊或滑块照样浮起，只是单纯的半透明 | 没有 |
| `legibility` | 逐像素套用 | 让整块面板更不透明 | 让整块面板更不透明 |

这张表是照代码整理的。Android 12 只在 API 32 模拟器上，用更早版本的底栏跑过浅色和深色；更旧的 Android 都没跑过。

## 限制

- 只支持 Android，透镜需要 API 33。
- `v0.4.0` 在一部 Android 16（API 36）手机和 API 33 模拟器上跑过。更早版本的底栏，另外在一部 Android 17（API 37）手机和 API 32、34、35 模拟器上跑过。模拟器是软件渲染，不能代表帧率。低端机型的性能没有测过，也没有计划测；目标机型若在意流畅度，请自行实测。
- 动画顺不顺，请用 release 版判断；示例 app 的 debug 版几乎每次点击都会掉帧。在那部 Android 16 手机上，120 Hz、release 版，点 30 次标签有 7 次掉帧，最长停 25 毫秒。多半发生在新页面要在一帧之内组好的时候，所以你自己的页面如果很重，胶囊会停得更久。
- 底栏和分段控件还不能用键盘操作；`adaptedTo` 目前只有底栏能用。
- 彩色边很细，内容里有锐利边缘的地方最容易看到，纯色背景上很淡。
- 底栏从右到左的布局，用 `v0.3.0` 在一部手机（API 37）和 API 33 模拟器跑过，只试了浅色主题；其他组件没有这样跑过。
- 选中状态是在一部手机和模拟器上，从无障碍信息读出来确认的；无障碍服务触发的点击只有 JVM 上的自动测试验证过。两者都还没用 TalkBack 实际听过。
- 每格等宽、排成一行。徽标、文字标签之类的东西，放在你传进来的标签内容里。

## 构建与测试

```bash
./gradlew :liquidglass:testDebugUnitTest :liquidglass:assembleRelease
```

测试用 Robolectric 在电脑上跑，不需要手机。其中一部分会和 `liquidglass/src/test/goldens` 里的图比对；刻意改了外观，就加上 `-Pgoldens=record` 重新生成。

这里和 `docs/` 里的参数表是从源代码生成的。改了参数、默认值或它的注释之后，请执行 `python tools/gen_params.py`。推送到 `main` 或开 pull request 时，GitHub Actions 会跑测试并检查表格。

## 来源与许可

建立在 Kyant0 的 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（backdrop 2.0.1、shapes 1.2.1）之上。拖动动画、交互高光、拖动手势检测，以及透镜着色器的折射数学，改写自该项目（Apache-2.0）；[NOTICE](NOTICE) 有逐项列出。

以 [Apache License 2.0](LICENSE) 授权。
