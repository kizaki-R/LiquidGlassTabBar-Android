# LiquidGlassTabBar-Android

[English](README.md) · 繁體中文 · [简体中文](README.zh-CN.md)

Jetpack Compose 的玻璃元件，主角是底部分頁列（以下稱底欄）。按住選取藥丸時，它會變成一片玻璃透鏡：浮起來，把底欄後面的畫面模糊、折射，邊緣帶一圈很細的彩色邊，還會隨手指的速度微微變形。放手後停在最近的分頁；單擊則是藥丸滑向新的分頁。滑桿、開關、分段控制項、按鈕和面板用的是同一種玻璃。

![拖著藥丸滑過底欄，再點一下分頁](docs/images/drag.gif)

![按住藥丸時的四種樣子](docs/images/styles.png)

上排淺色、下排深色；左邊是預設樣式，右邊是 `clearStyle`。兩張圖都是在 API 33 模擬器上，從[範例 app](#範例-app) 擷取的。

## 裡面有哪些元件

| 元件 | 是什麼 | 放哪裡 |
|---|---|---|
| `LiquidGlassTabBar`、`LiquidGlassTab` | 有拖曳透鏡的底欄，以及其中一格分頁 | Scaffold 的 `bar` 區 |
| `LiquidGlassScaffold` | 包住你的畫面並錄下來，讓上面的玻璃有東西可以彎折 | 畫面最外層 |
| `LiquidGlassSlider` | 滑桿，可以連續，也可以有停駐點 | 頁面裡 |
| `LiquidGlassSwitch` | 開關 | 頁面裡 |
| `LiquidGlassSegmentedControl` | 一排 2 到 5 個左右的選項 | 頁面裡，或放進 `bar` 區浮起來 |
| `LiquidGlassButton`、`LiquidGlassIconButton` | 放文字的膠囊按鈕、放圖示的圓形按鈕 | `bar` 區；放在頁面裡是平面填色 |
| `LiquidGlassSurface` | 固定不動的面板，給浮起的一小組內容用，例如播放列 | `bar` 區 |

![按住中的開關、滑桿和分段控制項，加上兩顆按鈕，淺色和深色](docs/images/controls.png)

圖裡的開關、滑桿和分段控制項都正被按住，放開時是實心的。按鈕放在頁面裡，所以是平的。這張圖來自同一個 app 和模擬器。

每個元件都有自己的樣式，裡面是大小、顏色、折射和彈簧的數值。[可以調整哪些](#可以調整哪些)列出每個元件有幾項設定、管外觀的哪一部分；底下的表格則是每一項的說明和預設值。

透鏡是用 AGSL 著色器畫的，需要 Android 13（API 33）。

## 需求

下表是這個函式庫實際建置、執行時用的版本，更舊的工具版本沒試過。

| | 版本 |
|---|---|
| Android | `minSdk` 24；透鏡效果需要 API 33 以上；實機跑過 API 36 和 37，模擬器跑過 API 32 至 35 |
| Kotlin | 2.4.10 |
| Compose | BOM 2026.09.00（Compose 1.12） |
| Android Gradle Plugin | 9.2.1 |
| Gradle | 9.5.0 |
| JDK | 位元組碼 17，用 21 建置 |
| `compileSdk` | 37 |

模糊與折射來自 [Kyant0 的 backdrop 函式庫](https://github.com/Kyant0/AndroidLiquidGlass) 2.0.1，會自動帶進來。這個版本本身是用 Compose 1.12 和 Kotlin 2.4.10 建置的，專案如果用更舊的版本，依賴可能解析不了。

## 安裝

從 JitPack：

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
    implementation("com.github.kizaki-R:LiquidGlassTabBar-Android:main-SNAPSHOT")
}
```

這一頁寫的是 `main` 分支，還沒有正式發佈。`main-SNAPSHOT` 是 JitPack 給它最新狀態的名稱；想固定在某個版本，就換成那次提交的 hash。最新的正式版是 `v0.3.0`，只有底欄，請看[它自己的 README](https://github.com/kizaki-R/LiquidGlassTabBar-Android/tree/v0.3.0)。任何標籤或提交的正確寫法，都能在 <https://jitpack.io/#kizaki-R/LiquidGlassTabBar-Android> 查到。

也可以從原始碼引入：把 `liquidglass` 資料夾複製進專案（用 git submodule 也行），再 include 進來。如果 Gradle 找不到 `com.android.library` 外掛，就在根目錄的建置檔裡、緊接著 application 外掛宣告它，版本用你自己的 AGP 版本，並加上 `apply false`。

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
                    Icons.Outlined.Home to "首頁",
                    Icons.Outlined.Search to "搜尋",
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
        MyScreen(selected) // 畫面要延伸到底欄後面
    }
}
```

要 import 的是 `io.github.kizaki_r.liquidglass.LiquidGlassScaffold`、`LiquidGlassTabBar` 和 `LiquidGlassTab`。範例用 Material 3 的 `Icon`，圖示來自 `androidx.compose.material:material-icons-core`；Material 3 不會把這個套件對外提供，照抄範例就要自己加上。分頁裡放任何 composable 都可以。每個分頁會告訴無障礙服務自己有沒有被選取，名稱則取自你放進去的 `contentDescription` 或文字。無障礙服務觸發的點擊同樣走 `onTabSelected`，分頁不用另外寫點擊處理。

Scaffold 會把你的畫面錄下來，讓底欄有東西可以折射，整個設定就是這一層包裝。另外有兩條規則。真正的畫面要放在 Scaffold 的內容裡，而且要延伸到底欄後面，畫面若在底欄上方就結束，玻璃就沒有東西可以彎折。底欄則放在 `bar` 區，不要放進內容裡，否則它會折射到自己。

`tabsCount` 是底欄裡的格數。每一格都要有 `Modifier.weight(1f)`，`LiquidGlassTab` 已經加好了。

### 不是分頁的中間按鈕

用 `isSelectable` 標出那一格。藥丸會跳過它，它保留自己的點擊。

```kotlin
LiquidGlassTabBar(
    selectedIndex = selected,
    onTabSelected = { selected = it },
    tabsCount = 5,
    isSelectable = { it != 2 },
) {
    LiquidGlassTab { Icon(Icons.Outlined.Home, "首頁", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Search, "搜尋", tint = tint) }
    Box(
        Modifier.weight(1f).fillMaxHeight().clickable { /* 開啟發文畫面 */ },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Outlined.Add, contentDescription = "新增", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Favorite, "收藏", tint = tint) }
    LiquidGlassTab { Icon(Icons.Outlined.Person, "我的", tint = tint) }
}
```

### 再點一次目前的分頁

選取改變時才會呼叫 `onTabSelected`。點到已經選取的分頁，要用 `onTabReselected` 接，常見用途是把清單捲回頂部。拖一圈又回到原位不算。

```kotlin
LiquidGlassTabBar(
    selectedIndex = selected,
    onTabSelected = { selected = it },
    onTabReselected = { scope.launch { listState.animateScrollToItem(0) } },
    tabsCount = 4,
) { /* ... */ }
```

### 不讓使用者進入某個分頁

藥丸跟著 `selectedIndex` 走，App 自己改這個值也一樣。如果某次選取不該成立（例如要先登入），在 `onTabSelected` 裡不要改 `selectedIndex` 就好，藥丸大約半秒後會自己回去。

## 其他元件

### 放在頁面裡

滑桿、開關和分段控制項平常是實心的，碰到才會浮起來變成透鏡。透鏡彎折的是元件自己的軌道，所以不需要 Scaffold。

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
            steps = 4, // 停在 1、2、3、4；不寫就是連續的滑桿
            darkTheme = darkTheme,
        )
        LiquidGlassSwitch(checked = sound, onCheckedChange = { sound = it }, darkTheme = darkTheme)
        LiquidGlassSegmentedControl(
            selectedIndex = view,
            onSelectedIndexChange = { view = it },
            labels = listOf("清單", "格狀", "地圖"),
            darkTheme = darkTheme,
        )
    }
}
```

一切以你的狀態為準。在回呼裡不改狀態，滑桿的滑塊會留在原位，另外兩個大約半秒後自己回去。

### 浮在頁面上

按鈕和面板要放進 Scaffold 的 `bar` 區才是玻璃，因為那裡後面有頁面。

```kotlin
LiquidGlassScaffold(
    bar = {
        LiquidGlassIconButton(
            onClick = { /* 捲回頂部 */ },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
        ) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "回到頂部", tint = tint) }

        LiquidGlassSurface(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth()) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("正在播放", Modifier.weight(1f), color = tint)
                LiquidGlassButton(onClick = { /* 暫停 */ }) { Text("暫停", color = tint) }
            }
        }
    },
) { MyScreen(0) }
```

玻璃上不疊玻璃，所以像這樣放在面板上的按鈕是平的。想突顯某一個動作，就給那顆按鈕 `tint`。分段控制項放進這一區也會浮起來，軌道變成磨砂玻璃。

## 範例 app

`sample` 資料夾是一個小 app：底欄蓋在可捲動的清單上，中間有一顆按鈕，另有一頁放其他元件，也能在那裡打開通透樣式、深色主題，以及標籤的最低對比。介面有英文、繁體中文和簡體中文。

```bash
./gradlew :sample:installDebug
```

## 調整外觀

從你主題的預設樣式開始，只改要改的欄位。底欄最常動到的是這些：

| 想改什麼 | 欄位 | 怎麼改 |
|---|---|---|
| 透鏡大小 | `lens.liftScaleX`, `lens.liftScaleY` | 相對於靜止的藥丸，1 = 不放大 |
| 透鏡邊緣把後面彎折多深 | `lens.rimRefraction`, `lens.rimWidth` | 底欄的 `rimRefraction` 請小於約 8 dp |
| 彩色邊 | `lens.dispersion`, `lens.dispersionWidth` | 0 = 沒有 |
| 透鏡裡圖示和底欄的大小 | `lens.contentScale`, `lens.tabLiftScale` | 1 = 和外面一樣 |
| 透鏡裡面有多透 | `colors.lensSeenSurfaceAlpha`, `colors.lensSeenBlur` | 越低越透 |
| 底欄有多霧 | `panel.blur` | 0 = 不模糊 |
| 底欄有多透 | `colors.panelColor` | 改它的 alpha |
| 底欄後面的顏色有多鮮豔 | `panel.saturation` | 1 = 不變 |
| 底欄和藥丸的高度 | `metrics.barHeight`, `metrics.pillHeight` | 單位 dp |
| 單擊後滑過去的速度 | `motion.tapSlide` | 剛性越低越慢 |
| 放手後玻璃消退、透鏡縮回的速度 | `motion.releaseGlow`, `motion.releaseScale` | 剛性越低越慢 |
| 果凍變形 | `motion.jellyStretchX`, `motion.jellyStretchY`, `motion.jellyLimit` | 0 = 沒有 |
| 邊緣的深色外線和亮邊 | `edge.outlineAlpha`, `edge.lightAlpha` | 0 = 沒有 |
| 標籤和玻璃之間的對比 | `legibility.minContrast` | 1 = 關閉，4.5 = WCAG AA |

```kotlin
val base = LiquidGlassDefaults.style(darkTheme)
val style = base.copy(
    metrics = base.metrics.copy(barHeight = 60.dp, pillHeight = 54.dp), // 底欄和藥丸加高
    lens = base.lens.copy(liftScaleX = 1.6f, liftScaleY = 1.5f, dispersion = 3.dp), // 透鏡放大，彩色邊變細
    colors = base.colors.copy(panelColor = base.colors.panelColor.copy(alpha = 0.6f)), // 底欄更透
    motion = base.motion.copy(tapSlide = SpringConfig(0.85f, 300f)), // 單擊後滑得慢一點
)

LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = style) { /* ... */ }
```

`darkTheme` 請傳 App 自己的主題。它的預設值是系統主題，App 如果有自己的深色切換，就會對不上。樣式有七組：`metrics`、`panel`、`lens`、`colors`、`motion`、`edge`、`legibility`。請像上面那樣，從原本的樣式複製那一組再改。如果從頭建一組（例如 `LiquidGlassLens(dispersion = 3.dp)`），沒寫到的欄位都會回到函式庫的預設值。

另外有一套現成樣式 `LiquidGlassDefaults.clearStyle(darkTheme)`：底欄更透，玻璃外圍多一條深色線，上下緣內側多一道亮帶。底欄後面的文字會透出深色的糊影，採用前請在自己的畫面上確認圖示還看得清楚。

```kotlin
LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = LiquidGlassDefaults.clearStyle(darkTheme)) { /* ... */ }
```

還有兩項預設是關的。`legibility` 會讓標籤和玻璃之間保持最低對比，不管後面捲過什麼內容；`adaptedTo` 會跟隨系統的對比和「移除動畫」設定。

```kotlin
val style = LiquidGlassDefaults.clearStyle(darkTheme)
    .copy(legibility = LiquidGlassLegibility(minContrast = 4.5f)) // 至少 4.5:1，前提是標籤顏色做得到
    .adaptedTo(rememberLiquidGlassSystemSettings()) // 系統要求時提高對比，或取消變形

LiquidGlassTabBar(/* ... */ darkTheme = darkTheme, style = style) { /* ... */ }
```

### 其他元件

做法一樣，只是各有自己的樣式函式：`sliderStyle`、`switchStyle`、`segmentedControlStyle`、`buttonStyle`、`surfaceStyle`。

```kotlin
val base = LiquidGlassDefaults.sliderStyle(darkTheme, accentColor = Color(0xFF34A853))
val style = base.copy(
    metrics = base.metrics.copy(trackHeight = 8.dp, thumbWidth = 44.dp), // 軌道加粗，滑塊加寬
    lens = base.lens.copy(liftScaleX = 1.3f, dispersion = 0.dp), // 透鏡變小，不要彩色邊
)

LiquidGlassSlider(value = volume, onValueChange = { volume = it }, darkTheme = darkTheme, style = style)
```

重點色是 `sliderStyle` 和 `switchStyle` 的參數；分段控制項在呼叫時傳 `accentColor`，按鈕則傳 `tint`。`lens`、`motion`、`panel`、`edge` 在每個元件裡欄位都相同，哪個元件用不到哪一項，它的表格會寫明。

## 所有參數

同樣的表格也單獨成頁：底欄和系統設定在 [docs/PARAMETERS.zh-TW.md](docs/PARAMETERS.zh-TW.md)，其他元件在 [docs/CONTROLS.zh-TW.md](docs/CONTROLS.zh-TW.md)。

<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->

### 可以調整哪些

呼叫參數是寫在 composable 上的；樣式欄位管外觀和動畫，從預設樣式用 `copy` 改。對該元件沒有作用的欄位不計入。下面先是底欄的表格，接著是其他元件，最後是系統設定。

| 元件 | 呼叫參數 | 樣式欄位 | 樣式管哪些 |
|---|---|---|---|
| `LiquidGlassTabBar` | 11 個 | 47 個，`LiquidGlassStyle` | `metrics`（8）：尺寸和間距<br>`panel`（4）：磨砂玻璃的模糊、邊緣折射、飽和度<br>`lens`（11）：透鏡大小、折射、彩色邊、內陰影<br>`colors`（5）：顏色和不透明度<br>`motion`（12）：速度和回彈、果凍變形<br>`edge`（5）：深色外線、亮邊<br>`legibility`（2）：標籤和玻璃之間的對比 |
| `LiquidGlassTab` | 2 個 | 無 |  |
| `LiquidGlassScaffold` | 4 個 | 無 |  |
| `LiquidGlassSlider` | 10 個 | 46 個，`LiquidGlassSliderStyle` | `metrics`（10）：尺寸和間距<br>`lens`（10）：透鏡大小、折射、彩色邊、內陰影<br>`colors`（9）：顏色和不透明度<br>`motion`（12）：速度和回彈、果凍變形<br>`edge`（5）：深色外線、亮邊 |
| `LiquidGlassSwitch` | 6 個 | 45 個，`LiquidGlassSwitchStyle` | 軌道和滑塊的大小與顏色、陰影、停用時的樣子（19）<br>`lens`（10）：透鏡大小、折射、彩色邊、內陰影<br>`motion`（11）：速度和回彈、果凍變形<br>`edge`（5）：深色外線、亮邊 |
| `LiquidGlassSegmentedControl` | 10 個；用 `labels` 時 9 個 | 48 個，`LiquidGlassSegmentedControlStyle` | 軌道、膠囊和標籤的大小、顏色、陰影（12）<br>`glassColors`（5）：浮起時的顏色和不透明度<br>`panel`（4）：磨砂玻璃的模糊、邊緣折射、飽和度<br>`lens`（11）：透鏡大小、折射、彩色邊、內陰影<br>`motion`（11）：速度和回彈、果凍變形<br>`edge`（5）：深色外線、亮邊 |
| `LiquidGlassButton`, `LiquidGlassIconButton` | 8 個 | 28 個，`LiquidGlassButtonStyle` | 大小、玻璃和著色、手指下的光、停用時的樣子（15）<br>`panel`（4）：磨砂玻璃的模糊、邊緣折射、飽和度<br>`edge`（5）：深色外線、亮邊<br>`motion`（4）：速度和回彈 |
| `LiquidGlassSurface` | 5 個 | 12 個，`LiquidGlassSurfaceStyle` | 圓角、玻璃的顏色（3）<br>`panel`（4）：磨砂玻璃的模糊、邊緣折射、飽和度<br>`edge`（5）：深色外線、亮邊 |

### 透鏡有多大

透鏡沒有自己的寬高欄位，它是靜止藥丸放大後的樣子。最後一欄以寬 344 dp、5 格的底欄和預設樣式為例。

| 畫面上的東西 | 怎麼算 | 例子 |
|---|---|---|
| 一格的寬度 | （底欄寬 − 2 × `metrics.contentPadding`）÷ `tabsCount` | 65.6 dp |
| 靜止的藥丸 | （一格寬 + `metrics.pillExtraWidth`）× `metrics.pillHeight` | 75.6 × 48 dp |
| 按住時的透鏡 | （藥丸寬 × `lens.liftScaleX`）×（藥丸高 × `lens.liftScaleY`） | 107.4 × 67.2 dp |
| 透鏡裡的圖示 | `lens.tabLiftScale` × `lens.contentScale`，相對於透鏡外的圖示 | 1.15× |
| 按住時的底欄 | 寬 + `metrics.panelPressGrow`，高度按同樣比例變大 | 356 × 55.9 dp |

想要指定大小的透鏡，就用目標大小除以藥丸的大小。以這個例子來說，要 120 × 72 dp 的透鏡，就設 `liftScaleX = 1.59f`、`liftScaleY = 1.5f`。快速移動時大小還會再變一點，見 `motion.jellyLimit`。

### 元件的參數

#### `LiquidGlassTabBar`

| 參數 | 預設值 | 作用 |
|---|---|---|
| `selectedIndex` | 必填 | 目前選取的是第幾格，從 0 算起。 |
| `onTabSelected` | 必填 | 使用者選了別的分頁時呼叫，傳入新的格數；觸控和無障礙服務都算。App 自己改 `selectedIndex` 時不會呼叫。 |
| `tabsCount` | 必填 | 底欄的總格數，不是分頁的格子也要算。 |
| `modifier` | `Modifier` | 底欄的位置和寬度。底欄會填滿拿到的寬度，在這裡加水平 padding 就會變窄。 |
| `backdrop` | 由 `LiquidGlassScaffold` 提供 | 玻璃要彎折的內容。不用 Scaffold 時才需要自己傳。 |
| `darkTheme` | `isSystemInDarkTheme()` | 決定 `style` 和 `accentColor` 的預設值。請傳 App 自己的主題。 |
| `style` | `LiquidGlassDefaults.style(darkTheme)` | 下面七組的所有數值。 |
| `accentColor` | 淺色為黑，深色為白 | 透鏡裡看到的圖示和文字的顏色。 |
| `isSelectable` | 每一格都可以 | 藥丸要跳過的格子，回傳 `false`。 |
| `onTabReselected` | 不做事 | 點到已經選取的分頁時呼叫。 |
| `content` | 必填 | 每一格的內容，從第一格排到最後一格。 |

#### `LiquidGlassTab`

| 參數 | 預設值 | 作用 |
|---|---|---|
| `modifier` | `Modifier` | 套用在這一格上。 |
| `content` | 必填 | 圖示、文字或其他內容，直向排列。大小和靜止時的顏色在這裡自己設。 |

#### `LiquidGlassScaffold`

| 參數 | 預設值 | 作用 |
|---|---|---|
| `modifier` | `Modifier` | 套用在整個畫面上。 |
| `bar` | 必填 | 放底欄的地方。這裡是 `BoxScope`，可以用 `Modifier.align`。 |
| `backgroundColor` | `Color.Unspecified` | `content` 自己沒畫背景的地方，後面是什麼顏色。只用在玻璃裡看到的內容，不會畫到畫面上。`Color.Unspecified` = 主題的視窗背景（前提是它是純色，而且系統為深色模式時它不是淺色）。 |
| `content` | 必填 | 你的畫面，要延伸到底欄後面。 |

### `LiquidGlassStyle`

下面七組合起來就是 `LiquidGlassStyle`，共 47 個欄位。長度單位是 dp，指按到底時在螢幕上的大小。

#### 尺寸與版面 (`metrics`)

底欄和選取藥丸的大小與版面。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `barHeight` | `54.dp` | 玻璃底欄的高度。 |
| `pillHeight` | `48.dp` | 靜止時選取藥丸的高度。按住後的透鏡高度是它乘上 `lens.liftScaleY`。 |
| `contentPadding` | `8.dp` | 底欄左右邊緣到第一格、最後一格之間的內縮。 |
| `pillInset` | `3.dp` | 藥丸停在第一格或最後一格時，離底欄邊緣的最小距離。 |
| `pillExtraWidth` | `10.dp` | 藥丸比單一格寬出多少。按住後的透鏡寬度，是藥丸寬度乘上 `lens.liftScaleX`。 |
| `maxLensOverhang` | `14.dp` | 拖到兩端時，浮起的透鏡最多可以凸出底欄多遠。 |
| `maxRubberBand` | `3.dp` | 手指拖過頭時，整條底欄被橫向拉動的最大距離（橡皮筋效果）。 |
| `panelPressGrow` | `12.dp` | 按住時，玻璃底欄（和它看不見的複本）在寬度上長大多少；是等比放大，所以高度也會按比例變高。 |

#### 底欄玻璃 (`panel`)

底欄本身的磨砂玻璃，不含透鏡。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底欄邊緣折射帶的寬度。 |
| `rimRefraction` | `20.dp` | 邊緣折射帶把後方內容彎折的強度。 |
| `saturation` | `1f` | 底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。 |

#### 透鏡 (`lens`)

浮起的透鏡，也就是按住時的選取藥丸。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.42f` | 按住後透鏡寬度相對於靜止藥丸的倍率（越大透鏡越寬，1 = 不放大）。 |
| `liftScaleY` | `1.40f` | 按住後透鏡高度相對於靜止藥丸的倍率（越大透鏡越高，1 = 不放大）。 |
| `contentScale` | `0.92f` | 透鏡裡看到的底欄面板，相對於透鏡外底欄的大小（以透鏡中心縮放）。 |
| `tabLiftScale` | `1.25f` | 透鏡裡的圖示和文字相對於外面的倍率；實際看到的是這個值乘上 `contentScale`（預設約 1.15 倍）。 |
| `rimWidth` | `10.dp` | 透鏡邊緣折射帶的寬度，從邊緣往內量。 |
| `rimRefraction` | `6.dp` | 最外圈像素往內取樣多深。要遠小於約 8 dp：再深就會取樣到底欄自己的面板，而不是後方內容，邊緣的光影看起來像固定不動。 |
| `dispersionWidth` | `10.dp` | 透鏡邊緣色散（彩色邊）帶的寬度，內側 40% 逐漸淡出。 |
| `dispersion` | `4.5.dp` | 色散的最大紅藍分離量，在兩端最強。0 表示沒有色散。 |
| `innerShadowRadius` | `9.dp` | 透鏡邊緣內陰影的模糊半徑。 |
| `innerShadowOffsetY` | `6.dp` | 內陰影的垂直位移，形成上緣受光的斜面。 |
| `innerShadowAlpha` | `0.6f` | 內陰影的不透明度（0 = 關閉）。 |

#### 顏色 (`colors`)

玻璃的顏色，以及隨主題而不同的透明度。淺色與深色的預設值不同。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8 | `#0C0C0E` @ 0.9 | 玻璃底欄表面的顏色（含透明度）。 |
| `restingPillColor` | `black` @ 0.08 | `white` @ 0.1 | 靜止時灰色選取藥丸的顏色。 |
| `lensSeenBlur` | `6.dp` | `16.dp` | 透鏡裡看到的底欄的模糊；比 `panel.blur` 小，就能看到更多後方內容。 |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | 透鏡裡看到的底欄面板的不透明度倍率；越小透鏡越透。 |
| `pressGlow` | `1f` | `0f` | 按住時跟著手指的白色柔光強度（0 = 關閉，1 = 全開）。 |

API 31 以下無法模糊，所以預設配色（這裡和 `clearStyle` 都一樣）的 `panelColor` 不透明度改為 0.95。自己設定的顏色不套用這一點。

#### 動畫 (`motion`)

動畫的快慢和手感。每個彈簧都是 `SpringConfig(dampingRatio, stiffness)`：剛性越高越快，阻尼比小於 1 會過衝。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 450f)` | 單擊後藥丸滑向該分頁的彈簧；剛性越低，滑得越慢、越看得清楚。 |
| `follow` | `SpringConfig(1f, 1000f)` | 拖曳時藥丸跟著手指的彈簧。 |
| `pressGlow` | `SpringConfig(1f, 1000f)` | 按下時玻璃效果（折射、高光、陰影）淡入的彈簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下時透鏡變寬的彈簧。 |
| `liftY` | `SpringConfig(0.7f, 250f)` | 按下時透鏡變高的彈簧。 |
| `releaseGlow` | `SpringConfig(1f, 700f)` | 放手時玻璃效果淡出的彈簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手時透鏡縮回靜止藥丸的彈簧。 |
| `velocity` | `SpringConfig(0.5f, 300f)` | 手指速度的平滑彈簧，速度再去驅動果凍拉伸。 |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | 拖過頭放手後，底欄彈回原位的彈簧。 |
| `jellyStretchX` | `0.75f` | 每單位速度造成的寬度變化（越大越有果凍感，0 = 關閉）：往後面的分頁移動時變寬，往前面移動時變窄。 |
| `jellyStretchY` | `0.25f` | 每單位速度造成的高度變化，方向和寬度相反。 |
| `jellyLimit` | `0.2f` | 上述變形的上限。0.2 時，透鏡最多變寬 25% 或變窄 17%。請小於 1。 |

#### 邊緣線 (`edge`)

底欄和浮起的透鏡邊緣上的線。預設都關閉，`LiquidGlassDefaults.clearStyle` 會打開。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

#### 可讀性 (`legibility`)

分頁文字和後方玻璃之間的最低對比度。預設關閉。Android 13 起在模糊之後逐像素套用；更舊的版本改成讓底欄面板更不透明。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `minContrast` | `1f` | 分頁文字和後方玻璃之間的最低對比度（WCAG 比值，1 到 21）。1 = 關閉；4.5 是 AA 等級。選取中的分頁也算在內：藥丸底下的玻璃會依底欄 `accentColor` 的需要調整，所以藥丸可能比底欄其他部分亮或暗。 |
| `labelColor` | `Color.Unspecified` | 未選取的分頁文字的顏色。Unspecified = 淺色主題為黑，深色主題為白。任何玻璃都達不到 `minContrast` 的顏色，後面會墊純白或純黑。 |

### `clearStyle` 改了哪些值

`LiquidGlassDefaults.clearStyle(darkTheme)` 和預設樣式只差這幾個欄位。

| 欄位 | 淺色 | 深色 |
|---|---|---|
| `panel.blur` | `10.dp` | `10.dp` |
| `panel.saturation` | `1.5f` | `1.5f` |
| `colors.panelColor` | `#FAFAFA` @ 0.5 | `#121214` @ 0.76 |
| `colors.restingPillColor` | `black` @ 0.08 | `white` @ 0.07 |
| `colors.lensSeenBlur` | `4.dp` | `6.dp` |
| `edge.outlineAlpha` | `0.4f` | `0.6f` |
| `edge.lightAlpha` | `0.7f` | `0.3f` |

### 不能調整的部分

這些沒有對應的欄位：底欄和透鏡的膠囊外形、兩者外圍的柔和陰影和細高光、底欄自己邊緣的淡淡彩邊、分頁內各項目之間 1 dp 的間距，以及每格等寬。

### 其他元件的參數表

點元件名稱就會展開它的表格。

表格裡是 `LiquidGlassDefaults` 給各元件的值。`lens`、`motion`、`panel`、`edge` 和 `glassColors` 用的類別底欄也在用，所以大部分說明是照底欄寫的：「底欄」讀成該元件的玻璃或軌道，「藥丸」讀成它的滑塊或膠囊，「分頁」讀成它移過去的選項。改某一組時請用 `copy`，例如 `style.lens.copy(...)`：自己從頭建的 `lens`、`motion`、`panel` 或 `edge`，拿到的是函式庫的預設值，不是這個元件的值。每個彈簧都是 `SpringConfig(dampingRatio, stiffness)`：剛性越高越快，阻尼比小於 1 會過衝。

<details>
<summary><code>LiquidGlassSlider</code>：呼叫參數 10 個，樣式欄位 46 個</summary>

放在頁面裡使用的水平滑桿。靜止時是膠囊軌道和實心滑塊；觸碰時滑塊浮起成透明的透鏡，邊緣看得到彎折的軌道。不需要背景內容：透鏡折射的是滑桿自己軌道的複本。

#### 參數

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `value` | `Float` | 必填 | 目前的值；滑塊一律顯示它，超出 `valueRange` 時限制在範圍內。 |
| `onValueChange` | `(Float) -> Unit` | 必填 | 傳入使用者要求的值時呼叫；請跟著更新 `value`。如果你維持原值或改成別的值，滑塊顯示你保留的值。 |
| `modifier` | `Modifier` | `Modifier` | 滑桿的位置和寬度。 |
| `enabled` | `Boolean` | `true` | false 時不接受觸控、按鍵和無障礙操作，滑桿變淡。 |
| `valueRange` | `ClosedFloatingPointRange<Float>` | `0f..1f` | 軌道兩端代表的值。 |
| `steps` | `Int` | `0` | 兩端之間的停靠點數量；0 = 連續。 |
| `onValueChangeFinished` | `(() -> Unit)?` | `null` | 一次觸控、按鍵或無障礙操作結束時呼叫一次，例如用來儲存數值。被取消的手勢只有在已經改過值時才會呼叫。 |
| `neutralValue` | `Float` | `valueRange.start` | 填色部分的起點；數值可以往兩個方向調整時，把它設在 `valueRange` 裡面。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassSliderStyle` | `LiquidGlassDefaults.sliderStyle(darkTheme)` | 所有可調的數值，見 `LiquidGlassSliderStyle`。 |

#### `LiquidGlassDefaults.sliderStyle`

| 參數 | 型別 | 淺色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 選淺色或深色的數值。 |
| `accentColor` | `Color` | `#007AFF` | `#0A84FF` | 軌道的填色部分和焦點環的顏色。 |

#### `LiquidGlassSliderStyle`

##### `LiquidGlassSliderStyle.metrics` (`LiquidGlassSliderMetrics`)

軌道、滑塊、刻度點和陰影的尺寸。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `trackHeight` | `6.dp` | 膠囊軌道的高度。 |
| `thumbWidth` | `38.dp` | 靜止時滑塊的寬度。浮起的透鏡是它乘上 `lens.liftScaleX`。 |
| `thumbHeight` | `24.dp` | 靜止時滑塊的高度。浮起的透鏡是它乘上 `lens.liftScaleY`。 |
| `tickSize` | `3.dp` | `steps` 大於 0 時畫出的刻度點直徑（0 = 不畫）。停靠點的間距小於直徑的兩倍時不畫。 |
| `maxRubberBand` | `4.dp` | 手指拖過端點時，軌道那一端最多被拉出多遠。軌道兩端內縮這麼多。 |
| `focusRingWidth` | `2.dp` | 滑桿有鍵盤焦點時，滑塊內側焦點環的寬度（0 = 不畫）。 |
| `restingShadowRadius` | `6.dp` | 靜止滑塊下方陰影的模糊半徑。 |
| `restingShadowOffsetY` | `2.dp` | 靜止陰影往下的位移。 |
| `liftedShadowRadius` | `10.dp` | 浮起透鏡下方陰影的模糊半徑。 |
| `liftedShadowOffsetY` | `4.dp` | 浮起陰影往下的位移。 |

##### `LiquidGlassSliderStyle.lens` (`LiquidGlassLens`)

浮起的滑塊。`contentScale` 是透鏡裡看到的軌道大小（大於 1 是放大），Android 13 以上才有作用；沒有用到 `tabLiftScale`。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.5f` | 按住後透鏡寬度相對於靜止藥丸的倍率（越大透鏡越寬，1 = 不放大）。 |
| `liftScaleY` | `1.55f` | 按住後透鏡高度相對於靜止藥丸的倍率（越大透鏡越高，1 = 不放大）。 |
| `contentScale` | `1.25f` | 透鏡裡看到的軌道相對於透鏡外的大小，以透鏡中心縮放（大於 1 = 放大）。 |
| `rimWidth` | `11.dp` | 透鏡邊緣折射帶的寬度，從邊緣往內量。 |
| `rimRefraction` | `11.dp` | 最外圈像素往內取樣多深。 |
| `dispersionWidth` | `8.dp` | 透鏡邊緣色散（彩色邊）帶的寬度，內側 40% 逐漸淡出。 |
| `dispersion` | `3.dp` | 色散的最大紅藍分離量，在兩端最強。0 表示沒有色散。 |
| `innerShadowRadius` | `4.dp` | 透鏡邊緣內陰影的模糊半徑。 |
| `innerShadowOffsetY` | `2.dp` | 內陰影的垂直位移，形成上緣受光的斜面。 |
| `innerShadowAlpha` | `0.3f` | 內陰影的不透明度（0 = 關閉）。 |

對這個元件沒有作用：`tabLiftScale`。

##### `LiquidGlassSliderStyle.colors` (`LiquidGlassSliderColors`)

依主題而定的顏色。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `accentColor` | `#007AFF` | `#0A84FF` | 軌道的填色部分和焦點環。 |
| `trackColor` | `black` @ 0.12 | `white` @ 0.2 | 軌道沒填色的部分。 |
| `thumbColor` | `white` | `white` | 靜止時的滑塊。 |
| `tickColor` | `black` @ 0.3 | `white` @ 0.45 | 沒填色部分上的刻度點。 |
| `accentTickColor` | `white` @ 0.75 | `white` @ 0.75 | 填色部分上的刻度點。 |
| `restingShadowColor` | `black` @ 0.2 | `black` @ 0.35 | 靜止滑塊下方的陰影；它的透明度就是強度。 |
| `liftedShadowColor` | `black` @ 0.18 | `black` @ 0.4 | 浮起透鏡下方的陰影；它的透明度就是強度。 |
| `disabledThumbColor` | `#F1F1F3` | `#7C7C82` | 滑桿停用時的滑塊。請用不透明的顏色：軌道在滑塊底下是連續的。 |
| `disabledAlpha` | `0.4f` | `0.4f` | 滑桿停用時軌道和陰影的不透明度。 |

##### `LiquidGlassSliderStyle.motion` (`LiquidGlassMotion`)

動畫時間：`tapSlide` 是滑向點擊位置的移動，`rubberBand` 是軌道彈回原位；浮起、放手、速度和果凍相關的值和底欄的作用相同。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 450f)` | 單擊後藥丸滑向該分頁的彈簧；剛性越低，滑得越慢、越看得清楚。 |
| `follow` | `SpringConfig(1f, 1000f)` | 滑塊直接畫在 `value` 的位置，不靠這個彈簧移動。這個彈簧用來量測滑塊速度（供果凍拉伸使用），並決定放手動畫何時開始。 |
| `pressGlow` | `SpringConfig(1f, 1000f)` | 按下時玻璃效果（折射、高光、陰影）淡入的彈簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下時透鏡變寬的彈簧。 |
| `liftY` | `SpringConfig(0.7f, 250f)` | 按下時透鏡變高的彈簧。 |
| `releaseGlow` | `SpringConfig(1f, 700f)` | 放手時玻璃效果淡出的彈簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手時透鏡縮回靜止藥丸的彈簧。 |
| `velocity` | `SpringConfig(0.5f, 300f)` | 手指速度的平滑彈簧，速度再去驅動果凍拉伸。 |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | 拖過頭放手後，底欄彈回原位的彈簧。 |
| `jellyStretchX` | `0.75f` | 每單位速度造成的寬度變化（越大越有果凍感，0 = 關閉）：往後面的分頁移動時變寬，往前面移動時變窄。 |
| `jellyStretchY` | `0.25f` | 每單位速度造成的高度變化，方向和寬度相反。 |
| `jellyLimit` | `0.2f` | 上述變形的上限。0.2 時，透鏡最多變寬 25% 或變窄 17%。請小於 1。 |

##### `LiquidGlassSliderStyle.edge` (`LiquidGlassEdge`)

浮起透鏡邊緣上的線；在素色背景上有助於看出透鏡。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0.12f` | `0.5f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0.6f` | `0.35f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

</details>

<details>
<summary><code>LiquidGlassSwitch</code>：呼叫參數 6 個，樣式欄位 45 個</summary>

開關。靜止時是平面軌道和實心滑塊；觸碰時滑塊浮起成透明的透鏡，在邊緣把軌道折彎。不使用頁面的背景內容，所以放在哪裡都能用，有沒有 `LiquidGlassScaffold` 都可以。

#### 參數

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `checked` | `Boolean` | 必填 | 開關是否開啟。值一變，滑塊就跟著移動。 |
| `onCheckedChange` | `((Boolean) -> Unit)?` | 必填 | 使用者切換開關時呼叫；請跟著更新 `checked`。大約半秒後還沒變，滑塊會退回去。傳 null 時開關只顯示狀態，本身沒有觸控和語意資訊，用在整列自己是 `toggleable` 的情況。 |
| `modifier` | `Modifier` | `Modifier` | 套用在開關上。 |
| `enabled` | `Boolean` | `true` | false 時開關變淡，不接受觸控。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassSwitchStyle` | `LiquidGlassDefaults.switchStyle(darkTheme)` | 所有可調的數值，見 `LiquidGlassSwitchStyle`。 |

#### `LiquidGlassDefaults.switchStyle`

| 參數 | 型別 | 淺色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 選淺色或深色的數值。 |
| `accentColor` | `Color` | `#1668E3` | `#2F81F7` | 開啟時的軌道和焦點環的顏色。預設值和關閉時的軌道一樣，與白色滑塊的對比至少 3:1。 |

#### `LiquidGlassSwitchStyle`

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `uncheckedTrackColor` | `#8E8E93` | `#636369` | 關閉時軌道的顏色。依滑塊位置和 `checkedTrackColor` 混合。 |
| `checkedTrackColor` | `#1668E3` | `#2F81F7` | 開啟時軌道的顏色，也就是你的強調色。 |
| `focusRingColor` | `#1668E3` | `#2F81F7` | 開關有鍵盤焦點時，軌道外圈焦點環的顏色。 |
| `thumbColor` | `white` | `white` | 實心滑塊的顏色。 |
| `trackWidth` | `60.dp` | `60.dp` | 軌道的寬度。 |
| `trackHeight` | `28.dp` | `28.dp` | 軌道的高度。觸控範圍的高度不會低於 48 dp。 |
| `thumbWidth` | `36.dp` | `36.dp` | 靜止滑塊的寬度。移動距離是軌道寬度減掉它，再減掉兩側的間隙。 |
| `thumbHeight` | `24.dp` | `24.dp` | 靜止滑塊的高度。軌道比它高出部分的一半，就是它周圍的間隙。 |
| `shadowRadius` | `6.dp` | `6.dp` | 靜止滑塊下方陰影的模糊半徑。 |
| `shadowOffsetY` | `2.dp` | `2.dp` | 該陰影往下的位移。 |
| `shadowAlpha` | `0.28f` | `0.28f` | 該陰影的不透明度（0 = 關閉）。 |
| `liftedShadowRadius` | `14.dp` | `14.dp` | 浮起透鏡下方陰影的模糊半徑。 |
| `liftedShadowOffsetY` | `4.dp` | `4.dp` | 浮起透鏡陰影往下的位移。 |
| `liftedShadowAlpha` | `0.18f` | `0.18f` | 浮起透鏡陰影的不透明度（0 = 關閉）。 |
| `liftedThumbAlpha` | `0f` | `0f` | 浮起的透鏡上保留多少 `thumbColor`（0 = 透明玻璃）。 |
| `unrefractedThumbAlpha` | `0.45f` | `0.45f` | 沒有透鏡著色器時（Android 13 之前）的同一個值：浮起的滑塊是半透明的，但不會折射。 |
| `disabledAlpha` | `0.4f` | `0.4f` | 停用時軌道和陰影的不透明度。 |
| `disabledThumbAlpha` | `0.85f` | `0.45f` | 停用時滑塊的不透明度。要比軌道高，在淺色軌道上才看得見。 |
| `focusRingWidth` | `2.dp` | `2.dp` | 鍵盤焦點環的寬度。 |

##### `LiquidGlassSwitchStyle.lens` (`LiquidGlassLens`)

浮起的滑塊。透鏡比軌道高，所以邊緣要彎折得夠遠，才能把軌道的顏色帶到透鏡邊緣：`rimRefraction` 或 `contentScale` 太小時，軌道上下會露出頁面。這裡沒有用到 `tabLiftScale`。`contentScale` 決定透鏡裡看到的軌道大小，而且只有在透鏡著色器能遮住它和外面軌道的落差時才生效。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.5f` | 按住後透鏡寬度相對於靜止藥丸的倍率（越大透鏡越寬，1 = 不放大）。 |
| `liftScaleY` | `1.6f` | 按住後透鏡高度相對於靜止藥丸的倍率（越大透鏡越高，1 = 不放大）。 |
| `contentScale` | `1f` | 透鏡裡看到的軌道相對於透鏡外的大小，以透鏡中心縮放（大於 1 = 放大）。 |
| `rimWidth` | `10.dp` | 透鏡邊緣折射帶的寬度，從邊緣往內量。 |
| `rimRefraction` | `10.dp` | 最外圈像素往內取樣多深。 |
| `dispersionWidth` | `8.dp` | 透鏡邊緣色散（彩色邊）帶的寬度，內側 40% 逐漸淡出。 |
| `dispersion` | `1.5.dp` | 色散的最大紅藍分離量，在兩端最強。0 表示沒有色散。 |
| `innerShadowRadius` | `4.dp` | 透鏡邊緣內陰影的模糊半徑。 |
| `innerShadowOffsetY` | `3.dp` | 內陰影的垂直位移，形成上緣受光的斜面。 |
| `innerShadowAlpha` | `0.3f` | 內陰影的不透明度（0 = 關閉）。 |

對這個元件沒有作用：`tabLiftScale`。

##### `LiquidGlassSwitchStyle.motion` (`LiquidGlassMotion`)

時間和拉伸。點擊或 App 改值時用 `tapSlide` 移動滑塊；沒有用到 `rubberBand`。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 500f)` | 單擊後藥丸滑向該分頁的彈簧；剛性越低，滑得越慢、越看得清楚。 |
| `follow` | `SpringConfig(1f, 1000f)` | 拖曳時藥丸跟著手指的彈簧。 |
| `pressGlow` | `SpringConfig(1f, 1000f)` | 按下時玻璃效果（折射、高光、陰影）淡入的彈簧。 |
| `liftX` | `SpringConfig(0.7f, 350f)` | 按下時透鏡變寬的彈簧。 |
| `liftY` | `SpringConfig(0.75f, 350f)` | 按下時透鏡變高的彈簧。 |
| `releaseGlow` | `SpringConfig(1f, 700f)` | 放手時玻璃效果淡出的彈簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手時透鏡縮回靜止藥丸的彈簧。 |
| `velocity` | `SpringConfig(0.5f, 300f)` | 手指速度的平滑彈簧，速度再去驅動果凍拉伸。 |
| `jellyStretchX` | `0.75f` | 每單位速度造成的寬度變化（越大越有果凍感，0 = 關閉）：往後面的分頁移動時變寬，往前面移動時變窄。 |
| `jellyStretchY` | `0.25f` | 每單位速度造成的高度變化，方向和寬度相反。 |
| `jellyLimit` | `0.2f` | 上述變形的上限。0.2 時，透鏡最多變寬 25% 或變窄 17%。請小於 1。 |

對這個元件沒有作用：`rubberBand`。

##### `LiquidGlassSwitchStyle.edge` (`LiquidGlassEdge`)

浮起透鏡邊緣上的線，讓它在素色背景上也看得見。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0.2f` | `0.5f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `1f` | `1f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0.7f` | `0.35f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

</details>

<details>
<summary><code>LiquidGlassSegmentedControl</code>：呼叫參數 10 個；用 <code>labels</code> 時 9 個，樣式欄位 48 個</summary>

分段控制項：一排等寬的分段，用在關係密切的幾個選項，例如篩選條件或檢視模式。

放在頁面裡時不需要其他東西。放進 `LiquidGlassScaffold` 的 `bar` 插槽（或傳入代表後方內容的 `backdrop`）就會浮起：軌道是磨砂玻璃，透鏡裡也看得到頁面。

#### 參數：自訂內容

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `selectedIndex` | `Int` | 必填 | 選取中分段的索引，從 0 到 `count` - 1。值一變，膠囊就跟著移動。 |
| `onSelectedIndexChange` | `(index: Int) -> Unit` | 必填 | 使用者選了另一個分段時呼叫；請跟著更新 `selectedIndex`。大約半秒後還沒改成那一段，膠囊會退回去。App 自己改 `selectedIndex` 時不會呼叫，使用者選已經選取的分段時也不會。 |
| `count` | `Int` | 必填 | 分段數量，設計上用於 2 到約 5 段。 |
| `modifier` | `Modifier` | `Modifier` | 控制項的位置和寬度。沒指定寬度時，是最寬分段的寬度乘上分段數。 |
| `enabled` | `Boolean` | `true` | 停用的控制項會變淡，不接受觸控和無障礙點擊。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 浮起式控制項後方的內容；放在頁面裡的控制項傳 null。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassSegmentedControlStyle` | `LiquidGlassDefaults.segmentedControlStyle(darkTheme)` | 所有可調的數值。 |
| `accentColor` | `Color` | `if (darkTheme) Color.White else Color.Black` | 透鏡裡看到的標籤顏色（不想變色就傳平常的標籤顏色）。 |
| `content` | `@Composable (index: Int) -> Unit` | 必填 | 畫出一個分段的文字或圖示。它本身收不到點擊。 |

#### 參數：文字標籤

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `selectedIndex` | `Int` | 必填 | 選取中分段的索引，從 0 到 `count` - 1。值一變，膠囊就跟著移動。 |
| `onSelectedIndexChange` | `(index: Int) -> Unit` | 必填 | 使用者選了另一個分段時呼叫；請跟著更新 `selectedIndex`。大約半秒後還沒改成那一段，膠囊會退回去。App 自己改 `selectedIndex` 時不會呼叫，使用者選已經選取的分段時也不會。 |
| `labels` | `List<String>` | 必填 | 每個分段一個文字標籤。 |
| `modifier` | `Modifier` | `Modifier` | 控制項的位置和寬度。沒指定寬度時，是最寬分段的寬度乘上分段數。 |
| `enabled` | `Boolean` | `true` | 停用的控制項會變淡，不接受觸控和無障礙點擊。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 浮起式控制項後方的內容；放在頁面裡的控制項傳 null。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassSegmentedControlStyle` | `LiquidGlassDefaults.segmentedControlStyle(darkTheme)` | 所有可調的數值。 |
| `accentColor` | `Color` | `if (darkTheme) Color.White else Color.Black` | 透鏡裡看到的標籤顏色（不想變色就傳平常的標籤顏色）。 |

`LiquidGlassDefaults.segmentedControlStyle(darkTheme)` 回傳預設樣式。

#### `LiquidGlassSegmentedControlStyle`

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `trackColor` | `#767680` @ 0.14 | `#767680` @ 0.28 | 控制項放在頁面裡時軌道的填色。 |
| `thumbColor` | `white` | `#636368` | 控制項放在頁面裡時，選取分段上的實心膠囊。 |
| `thumbShadowColor` | `black` @ 0.14 | `black` @ 0.24 | 該膠囊下方的陰影；設成透明就沒有陰影。 |
| `labelColor` | `black` @ 0.88 | `white` @ 0.94 | 控制項 `labels` 版本的文字顏色。自訂的 `content` 自己決定顏色。 |
| `trackHeight` | `40.dp` | `40.dp` | 畫出來的軌道高度。觸控範圍的高度不會低於 48 dp。 |
| `thumbInset` | `3.dp` | `3.dp` | 靜止膠囊和軌道邊緣之間的間隙。 |
| `labelPadding` | `16.dp` | `16.dp` | 每個標籤左右兩側的留白。沒指定寬度時，控制項的寬度由它決定。 |
| `labelSize` | `14.sp` | `14.sp` | `labels` 版本的文字大小。 |
| `thumbShadowRadius` | `4.dp` | `4.dp` | 靜止膠囊陰影的模糊半徑。比膠囊周圍的空間大很多時，超出的部分會被裁掉。 |
| `thumbShadowOffsetY` | `1.dp` | `1.dp` | 該陰影往膠囊下方的位移。 |
| `maxLensOverhang` | `8.dp` | `8.dp` | 浮起的透鏡最多可以超出軌道端點多遠。 |
| `disabledAlpha` | `0.4f` | `0.4f` | 停用時膠囊和標籤（以及頁面內軌道）的不透明度。 |

##### `LiquidGlassSegmentedControlStyle.glassColors` (`LiquidGlassColors`)

浮起式控制項（有背景內容時）用的：玻璃表面、靜止膠囊、按住時的柔光和透鏡裡的畫面。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8（API 31 以下為 0.95） | `#242428` @ 0.78（API 31 以下為 0.95） | 玻璃底欄表面的顏色（含透明度）。 |
| `restingPillColor` | `black` @ 0.12 | `white` @ 0.2 | 靜止時灰色選取藥丸的顏色。 |
| `lensSeenBlur` | `6.dp` | `16.dp` | 透鏡裡看到的底欄的模糊；比 `panel.blur` 小，就能看到更多後方內容。 |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | 透鏡裡看到的底欄面板的不透明度倍率；越小透鏡越透。 |
| `pressGlow` | `0f` | `0f` | 按住時跟著手指的白色柔光強度（0 = 關閉，1 = 全開）。 |

##### `LiquidGlassSegmentedControlStyle.panel` (`LiquidGlassPanel`)

浮起式控制項的磨砂軌道。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底欄邊緣折射帶的寬度。 |
| `rimRefraction` | `14.dp` | 邊緣折射帶把後方內容彎折的強度。 |
| `saturation` | `1f` | 底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。 |

##### `LiquidGlassSegmentedControlStyle.lens` (`LiquidGlassLens`)

浮起的膠囊。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `liftScaleX` | `1.2f` | 按住後透鏡寬度相對於靜止藥丸的倍率（越大透鏡越寬，1 = 不放大）。 |
| `liftScaleY` | `1.4f` | 按住後透鏡高度相對於靜止藥丸的倍率（越大透鏡越高，1 = 不放大）。 |
| `contentScale` | `0.94f` | 透鏡裡看到的底欄面板，相對於透鏡外底欄的大小（以透鏡中心縮放）。 |
| `tabLiftScale` | `1.18f` | 透鏡裡的分段標籤相對於外面的倍率；實際看到的是這個值乘上 `contentScale`。 |
| `rimWidth` | `9.dp` | 透鏡邊緣折射帶的寬度，從邊緣往內量。 |
| `rimRefraction` | `6.dp` | 最外圈像素往內取樣多深。 |
| `dispersionWidth` | `8.dp` | 透鏡邊緣色散（彩色邊）帶的寬度，內側 40% 逐漸淡出。 |
| `dispersion` | `3.dp` | 色散的最大紅藍分離量，在兩端最強。0 表示沒有色散。 |
| `innerShadowRadius` | `6.dp` | 透鏡邊緣內陰影的模糊半徑。 |
| `innerShadowOffsetY` | `4.dp` | 內陰影的垂直位移，形成上緣受光的斜面。 |
| `innerShadowAlpha` | `0.4f` | 內陰影的不透明度（0 = 關閉）。 |

##### `LiquidGlassSegmentedControlStyle.motion` (`LiquidGlassMotion`)

膠囊的彈簧和果凍變形。這裡沒有用到 `rubberBand`。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `tapSlide` | `SpringConfig(0.85f, 450f)` | 單擊後藥丸滑向該分頁的彈簧；剛性越低，滑得越慢、越看得清楚。 |
| `follow` | `SpringConfig(1f, 1000f)` | 拖曳時藥丸跟著手指的彈簧。 |
| `pressGlow` | `SpringConfig(1f, 1000f)` | 按下時玻璃效果（折射、高光、陰影）淡入的彈簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下時透鏡變寬的彈簧。 |
| `liftY` | `SpringConfig(0.7f, 250f)` | 按下時透鏡變高的彈簧。 |
| `releaseGlow` | `SpringConfig(1f, 700f)` | 放手時玻璃效果淡出的彈簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手時透鏡縮回靜止藥丸的彈簧。 |
| `velocity` | `SpringConfig(0.5f, 300f)` | 手指速度的平滑彈簧，速度再去驅動果凍拉伸。 |
| `jellyStretchX` | `0.5f` | 每單位速度造成的寬度變化（越大越有果凍感，0 = 關閉）：往後面的分頁移動時變寬，往前面移動時變窄。 |
| `jellyStretchY` | `0.2f` | 每單位速度造成的高度變化，方向和寬度相反。 |
| `jellyLimit` | `0.12f` | 上述變形的上限。0.2 時，透鏡最多變寬 25% 或變窄 17%。請小於 1。 |

對這個元件沒有作用：`rubberBand`。

##### `LiquidGlassSegmentedControlStyle.edge` (`LiquidGlassEdge`)

透鏡和浮起式軌道邊緣上的線。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

</details>

<details>
<summary><code>LiquidGlassButton</code>, <code>LiquidGlassIconButton</code>：呼叫參數 8 個，樣式欄位 28 個</summary>

浮起的玻璃按鈕：膠囊形，放文字，或圖示加文字。只放一個圖示時用 `LiquidGlassIconButton`。

它是設計來浮在頁面上的，請放進 `LiquidGlassScaffold` 的 `bar` 插槽，這樣才會折射頁面。沒有背景內容時（放在頁面裡）是半透明的平面填色。不要自己把它放在底欄或 `LiquidGlassSurface` 的玻璃上；在 `LiquidGlassSurface` 裡面時它會自己變成平面。

`LiquidGlassButton` 的圓形版本，放單一圖示，直徑是 `LiquidGlassButtonStyle.height`。請替圖示提供內容說明（content description）。在 `modifier` 指定尺寸可以放大或縮小。

#### `LiquidGlassButton` 的參數

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `onClick` | `() -> Unit` | 必填 | 點擊、用鍵盤啟動或由無障礙服務啟動時呼叫。 |
| `modifier` | `Modifier` | `Modifier` | 套用在按鈕上。 |
| `enabled` | `Boolean` | `true` | false 時不接受點擊，內容變淡；有色調的按鈕改用 `style.disabledTint`。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的內容；預設用 `LiquidGlassScaffold` 提供的，null = 平面填色。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassButtonStyle` | `LiquidGlassDefaults.buttonStyle(darkTheme)` | 所有可調的數值，見 `LiquidGlassButtonStyle`。 |
| `tint` | `Color` | `Color.Unspecified` | 替玻璃上色，用在唯一的主要動作；不指定就是透明玻璃。 |
| `content` | `@Composable RowScope.() -> Unit` | 必填 | 文字，或圖示加文字，橫向排列。顏色由內容自己決定。 |

#### `LiquidGlassIconButton` 的參數

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `onClick` | `() -> Unit` | 必填 | 點擊、用鍵盤啟動或由無障礙服務啟動時呼叫。 |
| `modifier` | `Modifier` | `Modifier` | 套用在按鈕上。 |
| `enabled` | `Boolean` | `true` | false 時不接受點擊，內容變淡；有色調的按鈕改用 `style.disabledTint`。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的內容；預設用 `LiquidGlassScaffold` 提供的，null = 平面填色。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassButtonStyle` | `LiquidGlassDefaults.buttonStyle(darkTheme)` | 所有可調的數值，見 `LiquidGlassButtonStyle`。 |
| `tint` | `Color` | `Color.Unspecified` | 替玻璃上色，用在唯一的主要動作；不指定就是透明玻璃。 |
| `content` | `@Composable () -> Unit` | 必填 | 圖示。請提供內容說明（content description）。 |

`LiquidGlassDefaults.buttonStyle(darkTheme)` 回傳預設樣式。

#### `LiquidGlassButtonStyle`

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `height` | `48.dp` | `48.dp` | 按鈕的高度，也是圓形按鈕的直徑。小於 48 dp 時，觸控範圍仍是 48 dp。 |
| `horizontalPadding` | `18.dp` | `18.dp` | 膠囊按鈕兩端和內容之間的留白。 |
| `contentSpacing` | `6.dp` | `6.dp` | 內容各項目之間的間距，例如圖示和文字。 |
| `glassColor` | `#FAFAFA` @ 0.62（API 31 以下為 0.95） | `#28282C` @ 0.72（API 31 以下為 0.95） | 玻璃表面的顏色（含透明度）；alpha 越低，透出越多頁面，上面的字也越難讀。 |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | 沒有背景內容時（也就是放在頁面裡的按鈕）代替玻璃的填色。 |
| `tintAlpha` | `0.8f` | `0.8f` | 玻璃上色調的不透明度；越低越看得到後面的內容。 |
| `glowColor` | `white` @ 0.85 | `white` @ 0.28 | 從手指位置散開的光的顏色（含透明度）。 |
| `tintGlowColor` | `white` @ 0.3 | `white` @ 0.3 | 有色調按鈕上的同一個值：比較淡，光在白色文字下方時文字仍讀得到。 |
| `pressShade` | `black` @ 0.09 | `white` @ 0.03 | 按住時蓋在整個按鈕上的顏色（含透明度），讓光在淺色玻璃上也看得出來。 |
| `glowRadius` | `72.dp` | `72.dp` | 光散開之後能到多遠。 |
| `pressGrow` | `6.dp` | `6.dp` | 按住時按鈕較長的那一邊變長多少；整個按鈕等比放大。 |
| `maxLean` | `5.dp` | `5.dp` | 按鈕朝拖曳中的手指最多偏移多遠（0 = 不動）。 |
| `disabledAlpha` | `0.38f` | `0.38f` | 停用按鈕內容的不透明度。有色調的按鈕淡得比較少（這個值的 1.6 倍），以保持可讀。 |
| `disabledTint` | `#8E8E93` @ 0.7 | `#636366` @ 0.8 | 停用的有色調按鈕改用這個顏色（含透明度），不用它原本的色調。 |
| `focusColor` | `black` @ 0.75 | `white` @ 0.85 | 按鈕有鍵盤焦點時焦點環的顏色。 |

##### `LiquidGlassButtonStyle.panel` (`LiquidGlassPanel`)

蓋在頁面上的磨砂玻璃。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `blur` | `10.dp` | 底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底欄邊緣折射帶的寬度。 |
| `rimRefraction` | `16.dp` | 邊緣折射帶把後方內容彎折的強度。 |
| `saturation` | `1.5f` | 底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。 |

##### `LiquidGlassButtonStyle.edge` (`LiquidGlassEdge`)

邊緣上的線。預設關閉。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

##### `LiquidGlassButtonStyle.motion` (`LiquidGlassMotion`)

按鈕用到的彈簧：`liftX` 放大、`releaseScale` 縮回、`follow` 偏向手指、`rubberBand` 彈回原位。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `follow` | `SpringConfig(1f, 1000f)` | 按鈕偏向拖曳中手指的彈簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下時按鈕放大的彈簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手時按鈕縮回的彈簧。 |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | 偏移之後彈回原位的彈簧。 |

對這個元件沒有作用：`tapSlide`、`pressGlow`、`liftY`、`releaseGlow`、`velocity`、`jellyStretchX`、`jellyStretchY`、`jellyLimit`。

</details>

<details>
<summary><code>LiquidGlassSurface</code>：呼叫參數 5 個，樣式欄位 12 個</summary>

固定不動的磨砂玻璃面板，給浮起的一小組內容用，例如播放列。觸碰它不會有反應，但觸控也不會傳到後面的頁面。

放進 `LiquidGlassScaffold` 的 `bar` 插槽才會折射頁面；沒有背景內容時是半透明的平面填色。玻璃上不疊玻璃：它裡面的 `LocalLiquidGlassBackdrop` 是 null，所以放在上面的 `LiquidGlassButton` 是平面的。

#### 參數

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `modifier` | `Modifier` | `Modifier` | 套用在面板上。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的內容；預設用 `LiquidGlassScaffold` 提供的，null = 平面填色。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassSurfaceStyle` | `LiquidGlassDefaults.surfaceStyle(darkTheme)` | 所有可調的數值，見 `LiquidGlassSurfaceStyle`。 |
| `content` | `@Composable BoxScope.() -> Unit` | 必填 | 面板上的內容。內距和顏色由內容自己決定。 |

`LiquidGlassDefaults.surfaceStyle(darkTheme)` 回傳預設樣式。

#### `LiquidGlassSurfaceStyle`

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `cornerRadius` | `Dp.Unspecified` | `Dp.Unspecified` | 圓角矩形的圓角半徑；`Dp.Unspecified` = 膠囊形。 |
| `glassColor` | `#FAFAFA` @ 0.68（API 31 以下為 0.95） | `#242428` @ 0.78（API 31 以下為 0.95） | 玻璃表面的顏色（含透明度）；alpha 越低，透出越多頁面，上面的字也越難讀。 |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | 沒有背景內容時代替玻璃的填色。 |

##### `LiquidGlassSurfaceStyle.panel` (`LiquidGlassPanel`)

蓋在頁面上的磨砂玻璃。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `blur` | `14.dp` | 底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底欄邊緣折射帶的寬度。 |
| `rimRefraction` | `20.dp` | 邊緣折射帶把後方內容彎折的強度。 |
| `saturation` | `1.5f` | 底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。 |

##### `LiquidGlassSurfaceStyle.edge` (`LiquidGlassEdge`)

邊緣上的線。預設關閉。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

</details>

### 系統設定

系統的無障礙設定對玻璃的要求。Android 沒有公開的「降低透明度」設定；如果你的 App 自己有這個開關，把 `contrast` 設成 1。

要把設定傳給 `adaptedTo` 才會有變化。

```kotlin
style = LiquidGlassDefaults.style(darkTheme).adaptedTo(rememberLiquidGlassSystemSettings())
```

#### `LiquidGlassSystemSettings`

| 參數 | 預設值 | 作用 |
|---|---|---|
| `contrast` | `0f` | 系統要求提高多少對比度，0 到 1：顏色對比度（Android 14 起）、高對比文字（Android 16 起）。 |
| `removeAnimations` | `false` | 系統已關閉動畫。 |

#### `rememberLiquidGlassSystemSettings()`

這台裝置的 `LiquidGlassSystemSettings`，設定改變時跟著更新。

#### `LiquidGlassStyle.adaptedTo`

依 `settings` 調整後的這個樣式；設定沒有任何要求時保持原樣：要求更高對比時玻璃更不透明、靜止藥丸更明顯、邊緣線更明顯；動畫關閉時沒有果凍拉伸，也沒有橡皮筋效果。這是給底欄用的；其他控制項的樣式目前沒有這個函式。

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `settings` | `LiquidGlassSystemSettings` | 必填 | 要依據的設定，通常是 `rememberLiquidGlassSystemSettings()`。 |

<!-- end of parameters -->

## 搭配 AI 程式助手

`skills/liquid-glass-tab-bar` 資料夾是一個 Claude Code 技能，內容是怎麼加上這個底欄和其他元件、哪個欄位對應哪種外觀，以及哪些錯要避開。

Claude Code 用外掛安裝：

```bash
claude plugin marketplace add kizaki-R/LiquidGlassTabBar-Android
claude plugin install liquid-glass-tab-bar@liquid-glass-tab-bar --scope user
```

其他助手可以用 [Skills CLI](https://skills.sh)，它會讀同一個資料夾：

```bash
npx skills add kizaki-R/LiquidGlassTabBar-Android -g
```

也可以手動把資料夾複製到專案的 `.claude/skills/`（或 `~/.claude/skills/`）。Claude Code 的兩個指令，在 Windows 的 Claude Code 2.1.319 上裝成功了；`npx skills` 那條還沒跑過。

## 運作方式

底欄分三層。

1. 玻璃面板。把底欄後面的內容模糊、輕微折射，上面再畫你的分頁。
2. 面板和分頁的隱藏複本，另外錄成一個 backdrop。除了透鏡，沒有東西會顯示它。
3. 藥丸。靜止時是一個灰色膠囊。按住後放大到原來的 1.42 × 1.40，透過它同時看到頁面和隱藏的複本。複本以透鏡中心縮到 0.92，所以透鏡邊緣和面板邊緣之間，會露出約 8 dp 的真實畫面。

這約 8 dp 的距離，決定邊緣能往內取樣多深。backdrop 函式庫自己的透鏡，在螢幕上大約往內取樣 9 到 17 dp，一定落在面板複本上，所以邊緣的光影從來不隨後面的內容變化。這裡的透鏡是自寫的著色器，由函式庫的版本改寫，預設的 `lens.rimRefraction` 6 dp 留在這段距離以內；超過約 8 dp，就會變回那種固定的樣子。

彩色邊在著色器裡有自己的寬度和強度，不再依賴折射量，因為面板亮邊所在的位置，折射量幾乎是零。

滑桿、開關和分段控制項用同一種透鏡，看的是自己軌道的隱藏複本。透鏡要到第一次碰觸才建立，放了很多元件的頁面打開時負擔比較小。

## 限制

- 只支援 Android。透鏡需要 API 33；API 32 會略過透鏡著色器，膠囊畫成沒有折射和彩邊的半透明形狀，這條路徑只在模擬器跑過，淺色和深色主題都有；API 32 以下還沒跑過。
- 底欄在實機跑過兩支手機：Android 16（API 36）和 Android 17（API 37）；另在 x86_64 模擬器跑過 API 32 至 35。模擬器是軟體繪製，不能代表畫面流暢度。低階機型的效能沒有量過，也沒有計畫量；目標機型若在意流暢度，請自行實測。
- 其他元件在一支 Android 16（API 36）手機和 API 33 模擬器上跑過。
- 動畫順不順，請用 release 版判斷；範例 app 的 debug 版幾乎每次點擊都會掉格。同一支手機、120 Hz、release 版，點 30 次分頁有 7 次掉格，最長停 25 毫秒。多半發生在新頁面要在一格之內組好的時候，所以你自己的頁面如果很重，藥丸會停得更久。
- 分段控制項還不能用鍵盤操作；`adaptedTo` 目前只有底欄能用。
- 彩色邊很細，內容裡有銳利邊緣的地方最容易看到，純色背景上很淡。
- 從右到左的版面在一支手機（API 37）和 API 33 模擬器跑過，只試了淺色主題。
- 選取狀態是在一支手機和模擬器上，從無障礙資訊讀出來確認的；無障礙服務觸發的點擊只有 JVM 上的自動測試驗證過。兩者都還沒用 TalkBack 實際聽過。
- 每格等寬、排成一列。徽章、文字標籤之類的東西，放在你傳進來的分頁內容裡。

## 來源與授權

建立在 Kyant0 的 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（backdrop 2.0.1、shapes 1.2.1）之上。拖曳動畫、互動高光、拖曳手勢偵測，以及透鏡著色器的折射數學，改寫自該專案（Apache-2.0）；[NOTICE](NOTICE) 有逐項列出。

以 [Apache License 2.0](LICENSE) 授權。
