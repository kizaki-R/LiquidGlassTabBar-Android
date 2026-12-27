# LiquidGlassTabBar-Android

[English](README.md) · 繁體中文 · [简体中文](README.zh-CN.md)

Jetpack Compose 的底部分頁列（以下稱底欄）。按住選取藥丸時，它會變成一片玻璃透鏡：浮起來，把底欄後面的畫面模糊、折射，邊緣帶一圈很細的彩色邊，還會隨手指的速度微微變形。放手後停在最近的分頁；單擊則是藥丸滑向新的分頁。

![拖著藥丸滑過底欄，再點一下分頁](docs/images/drag.gif)

![按住藥丸時的四種樣子](docs/images/styles.png)

上排淺色、下排深色；左邊是預設樣式，右邊是 `clearStyle`。兩張圖都是在 API 33 模擬器上，從[範例 app](#範例-app) 擷取的。

透鏡是用 AGSL 著色器畫的，需要 Android 13（API 33）。外觀和動畫背後的數值，是同一個 `LiquidGlassStyle` 物件的 47 個欄位。每個欄位的說明，以及透鏡大小怎麼算，都在[所有參數](#所有參數)。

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
    implementation("com.github.kizaki-R:LiquidGlassTabBar-Android:v0.4.0")
}
```

任何標籤的正確寫法，都能在 <https://jitpack.io/#kizaki-R/LiquidGlassTabBar-Android> 查到。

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

## 範例 app

`sample` 資料夾是一個小 app：底欄蓋在可捲動的清單上，中間有一顆按鈕，還能切換通透樣式和深色主題。

```bash
./gradlew :sample:installDebug
```

## 調整外觀

從你主題的預設樣式開始，只改要改的欄位。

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

## 所有參數

同樣的表格也單獨放在 [docs/PARAMETERS.zh-TW.md](docs/PARAMETERS.zh-TW.md)。

<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->

滑桿、開關、分段控制項、按鈕和玻璃面板：[docs/CONTROLS.zh-TW.md](docs/CONTROLS.zh-TW.md)。跟隨系統無障礙設定：[docs/PARAMETERS.zh-TW.md](docs/PARAMETERS.zh-TW.md#系統設定)。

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

<!-- end of parameters -->

## 搭配 AI 程式助手

`skills/liquid-glass-tab-bar` 資料夾是一個 Claude Code 技能，內容是怎麼加上這個底欄、哪個欄位對應哪種外觀，以及哪些錯要避開。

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

## 限制

- 只支援 Android。透鏡需要 API 33；API 32 會略過透鏡著色器，膠囊畫成沒有折射和彩邊的半透明形狀，這條路徑只在模擬器跑過，淺色和深色主題都有；API 32 以下還沒跑過。
- 實機跑過兩支手機：Android 16（API 36）和 Android 17（API 37）；另在 x86_64 模擬器跑過 API 32 至 35。模擬器是軟體繪製，不能代表畫面流暢度。低階機型的效能沒有量過，也沒有計畫量；目標機型若在意流暢度，請自行實測。
- 彩色邊很細，內容裡有銳利邊緣的地方最容易看到，純色背景上很淡。
- 從右到左的版面在一支手機（API 37）和 API 33 模擬器跑過，只試了淺色主題。
- 選取狀態是在一支手機和模擬器上，從無障礙資訊讀出來確認的；無障礙服務觸發的點擊只有 JVM 上的自動測試驗證過。兩者都還沒用 TalkBack 實際聽過。
- 每格等寬、排成一列。徽章、文字標籤之類的東西，放在你傳進來的分頁內容裡。

## 來源與授權

建立在 Kyant0 的 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（backdrop 2.0.1、shapes 1.2.1）之上。拖曳動畫、互動高光、拖曳手勢偵測，以及透鏡著色器的折射數學，改寫自該專案（Apache-2.0）；[NOTICE](NOTICE) 有逐項列出。

以 [Apache License 2.0](LICENSE) 授權。
