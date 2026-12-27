# 參數總表：其他元件

語言：[English](CONTROLS.md) · 繁體中文 · [简体中文](CONTROLS.zh-CN.md)

滑桿、開關、分段控制項、按鈕和玻璃面板所有可以調整的東西，由程式碼自動產生。底欄在 [PARAMETERS.zh-TW.md](PARAMETERS.zh-TW.md)。

表格裡是 `LiquidGlassDefaults` 給各元件的值。`lens`、`motion`、`panel`、`edge` 和 `glassColors` 用的類別底欄也在用，所以大部分說明是照底欄寫的：「底欄」讀成該元件的玻璃或軌道，「藥丸」讀成它的滑塊或膠囊，「分頁」讀成它移過去的選項。改某一組時請用 `copy`，例如 `style.lens.copy(...)`：自己從頭建的 `lens`、`motion`、`panel` 或 `edge`，拿到的是函式庫的預設值，不是這個元件的值。每個彈簧都是 `SpringConfig(dampingRatio, stiffness)`：剛性越高越快，阻尼比小於 1 會過衝。

- [`LiquidGlassSlider`](#liquidglassslider)
- [`LiquidGlassSwitch`](#liquidglassswitch)
- [`LiquidGlassSegmentedControl`](#liquidglasssegmentedcontrol)
- [`LiquidGlassButton`, `LiquidGlassIconButton`](#liquidglassbutton-liquidglassiconbutton)
- [`LiquidGlassSurface`](#liquidglasssurface)

## `LiquidGlassSlider`

放在頁面裡使用的水平滑桿。靜止時是膠囊軌道和實心滑塊；觸碰時滑塊浮起成透明的透鏡，邊緣看得到彎折的軌道。不需要背景內容：透鏡折射的是滑桿自己軌道的複本。

### 參數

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

### `LiquidGlassDefaults.sliderStyle`

| 參數 | 型別 | 淺色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 選淺色或深色的數值。 |
| `accentColor` | `Color` | `#007AFF` | `#0A84FF` | 軌道的填色部分和焦點環的顏色。 |

### `LiquidGlassSliderStyle`

#### `LiquidGlassSliderStyle.metrics` (`LiquidGlassSliderMetrics`)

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

#### `LiquidGlassSliderStyle.lens` (`LiquidGlassLens`)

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

#### `LiquidGlassSliderStyle.colors` (`LiquidGlassSliderColors`)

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

`LiquidGlassDefaults.sliderColors(darkTheme)` 回傳這組顏色。`LiquidGlassSliderColors` 本身沒有預設值，請從這個函式開始，用 `copy` 改。

#### `LiquidGlassSliderStyle.motion` (`LiquidGlassMotion`)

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

#### `LiquidGlassSliderStyle.edge` (`LiquidGlassEdge`)

浮起透鏡邊緣上的線；在素色背景上有助於看出透鏡。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0.12f` | `0.5f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0.6f` | `0.35f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

## `LiquidGlassSwitch`

開關。靜止時是平面軌道和實心滑塊；觸碰時滑塊浮起成透明的透鏡，在邊緣把軌道折彎。不使用頁面的背景內容，所以放在哪裡都能用，有沒有 `LiquidGlassScaffold` 都可以。

### 參數

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `checked` | `Boolean` | 必填 | 開關是否開啟。值一變，滑塊就跟著移動。 |
| `onCheckedChange` | `((Boolean) -> Unit)?` | 必填 | 使用者切換開關時呼叫；請跟著更新 `checked`。大約半秒後還沒變，滑塊會退回去。傳 null 時開關只顯示狀態，本身沒有觸控和語意資訊，用在整列自己是 `toggleable` 的情況。 |
| `modifier` | `Modifier` | `Modifier` | 套用在開關上。 |
| `enabled` | `Boolean` | `true` | false 時開關變淡，不接受觸控。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassSwitchStyle` | `LiquidGlassDefaults.switchStyle(darkTheme)` | 所有可調的數值，見 `LiquidGlassSwitchStyle`。 |

### `LiquidGlassDefaults.switchStyle`

| 參數 | 型別 | 淺色 | 深色 | 作用 |
|---|---|---|---|---|
| `darkTheme` | `Boolean` | 必填 | 必填 | 選淺色或深色的數值。 |
| `accentColor` | `Color` | `#1668E3` | `#2F81F7` | 開啟時的軌道和焦點環的顏色。預設值和關閉時的軌道一樣，與白色滑塊的對比至少 3:1。 |

### `LiquidGlassSwitchStyle`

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

#### `LiquidGlassSwitchStyle.lens` (`LiquidGlassLens`)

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

#### `LiquidGlassSwitchStyle.motion` (`LiquidGlassMotion`)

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

#### `LiquidGlassSwitchStyle.edge` (`LiquidGlassEdge`)

浮起透鏡邊緣上的線，讓它在素色背景上也看得見。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `outlineWidth` | `0.7.dp` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0.2f` | `0.5f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `1f` | `1f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0.7f` | `0.35f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

## `LiquidGlassSegmentedControl`

分段控制項：一排等寬的分段，用在關係密切的幾個選項，例如篩選條件或檢視模式。

放在頁面裡時不需要其他東西。放進 `LiquidGlassScaffold` 的 `bar` 插槽（或傳入代表後方內容的 `backdrop`）就會浮起：軌道是磨砂玻璃，透鏡裡也看得到頁面。

### 參數：自訂內容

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

### 參數：文字標籤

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

### `LiquidGlassSegmentedControlStyle`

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

#### `LiquidGlassSegmentedControlStyle.glassColors` (`LiquidGlassColors`)

浮起式控制項（有背景內容時）用的：玻璃表面、靜止膠囊、按住時的柔光和透鏡裡的畫面。

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `panelColor` | `#FAFAFA` @ 0.8（API 31 以下為 0.95） | `#242428` @ 0.78（API 31 以下為 0.95） | 玻璃底欄表面的顏色（含透明度）。 |
| `restingPillColor` | `black` @ 0.12 | `white` @ 0.2 | 靜止時灰色選取藥丸的顏色。 |
| `lensSeenBlur` | `6.dp` | `16.dp` | 透鏡裡看到的底欄的模糊；比 `panel.blur` 小，就能看到更多後方內容。 |
| `lensSeenSurfaceAlpha` | `0.68f` | `1f` | 透鏡裡看到的底欄面板的不透明度倍率；越小透鏡越透。 |
| `pressGlow` | `0f` | `0f` | 按住時跟著手指的白色柔光強度（0 = 關閉，1 = 全開）。 |

#### `LiquidGlassSegmentedControlStyle.panel` (`LiquidGlassPanel`)

浮起式控制項的磨砂軌道。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `blur` | `16.dp` | 底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底欄邊緣折射帶的寬度。 |
| `rimRefraction` | `14.dp` | 邊緣折射帶把後方內容彎折的強度。 |
| `saturation` | `1f` | 底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。 |

#### `LiquidGlassSegmentedControlStyle.lens` (`LiquidGlassLens`)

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

#### `LiquidGlassSegmentedControlStyle.motion` (`LiquidGlassMotion`)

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

#### `LiquidGlassSegmentedControlStyle.edge` (`LiquidGlassEdge`)

透鏡和浮起式軌道邊緣上的線。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

## `LiquidGlassButton`, `LiquidGlassIconButton`

浮起的玻璃按鈕：膠囊形，放文字，或圖示加文字。只放一個圖示時用 `LiquidGlassIconButton`。

它是設計來浮在頁面上的，請放進 `LiquidGlassScaffold` 的 `bar` 插槽，這樣才會折射頁面。沒有背景內容時（放在頁面裡）是半透明的平面填色。不要自己把它放在底欄或 `LiquidGlassSurface` 的玻璃上；在 `LiquidGlassSurface` 裡面時它會自己變成平面。

`LiquidGlassButton` 的圓形版本，放單一圖示，直徑是 `LiquidGlassButtonStyle.height`。請替圖示提供內容說明（content description）。在 `modifier` 指定尺寸可以放大或縮小。

### `LiquidGlassButton` 的參數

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

### `LiquidGlassIconButton` 的參數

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

### `LiquidGlassButtonStyle`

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

#### `LiquidGlassButtonStyle.panel` (`LiquidGlassPanel`)

蓋在頁面上的磨砂玻璃。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `blur` | `10.dp` | 底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。 |
| `rimWidth` | `10.dp` | 底欄邊緣折射帶的寬度。 |
| `rimRefraction` | `16.dp` | 邊緣折射帶把後方內容彎折的強度。 |
| `saturation` | `1.5f` | 底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。 |

#### `LiquidGlassButtonStyle.edge` (`LiquidGlassEdge`)

邊緣上的線。預設關閉。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |

#### `LiquidGlassButtonStyle.motion` (`LiquidGlassMotion`)

按鈕用到的彈簧：`liftX` 放大、`releaseScale` 縮回、`follow` 偏向手指、`rubberBand` 彈回原位。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `follow` | `SpringConfig(1f, 1000f)` | 按鈕偏向拖曳中手指的彈簧。 |
| `liftX` | `SpringConfig(0.6f, 250f)` | 按下時按鈕放大的彈簧。 |
| `releaseScale` | `SpringConfig(0.8f, 550f)` | 放手時按鈕縮回的彈簧。 |
| `rubberBand` | `SpringConfig(0.6f, 400f)` | 偏移之後彈回原位的彈簧。 |

對這個元件沒有作用：`tapSlide`、`pressGlow`、`liftY`、`releaseGlow`、`velocity`、`jellyStretchX`、`jellyStretchY`、`jellyLimit`。

## `LiquidGlassSurface`

固定不動的磨砂玻璃面板，給浮起的一小組內容用，例如播放列。觸碰它不會有反應，但觸控也不會傳到後面的頁面。

放進 `LiquidGlassScaffold` 的 `bar` 插槽才會折射頁面；沒有背景內容時是半透明的平面填色。玻璃上不疊玻璃：它裡面的 `LocalLiquidGlassBackdrop` 是 null，所以放在上面的 `LiquidGlassButton` 是平面的。

### 參數

| 參數 | 型別 | 預設值 | 作用 |
|---|---|---|---|
| `modifier` | `Modifier` | `Modifier` | 套用在面板上。 |
| `backdrop` | `Backdrop?` | `LocalLiquidGlassBackdrop.current` | 要折射的內容；預設用 `LiquidGlassScaffold` 提供的，null = 平面填色。 |
| `darkTheme` | `Boolean` | `isSystemInDarkTheme()` | 決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。 |
| `style` | `LiquidGlassSurfaceStyle` | `LiquidGlassDefaults.surfaceStyle(darkTheme)` | 所有可調的數值，見 `LiquidGlassSurfaceStyle`。 |
| `content` | `@Composable BoxScope.() -> Unit` | 必填 | 面板上的內容。內距和顏色由內容自己決定。 |

`LiquidGlassDefaults.surfaceStyle(darkTheme)` 回傳預設樣式。

### `LiquidGlassSurfaceStyle`

| 參數 | 淺色 | 深色 | 作用 |
|---|---|---|---|
| `cornerRadius` | `Dp.Unspecified` | `Dp.Unspecified` | 圓角矩形的圓角半徑；`Dp.Unspecified` = 膠囊形。 |
| `glassColor` | `#FAFAFA` @ 0.68（API 31 以下為 0.95） | `#242428` @ 0.78（API 31 以下為 0.95） | 玻璃表面的顏色（含透明度）；alpha 越低，透出越多頁面，上面的字也越難讀。 |
| `flatColor` | `black` @ 0.07 | `white` @ 0.12 | 沒有背景內容時代替玻璃的填色。 |

#### `LiquidGlassSurfaceStyle.panel` (`LiquidGlassPanel`)

蓋在頁面上的磨砂玻璃。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `blur` | `14.dp` | 底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。 |
| `rimWidth` | `12.dp` | 底欄邊緣折射帶的寬度。 |
| `rimRefraction` | `20.dp` | 邊緣折射帶把後方內容彎折的強度。 |
| `saturation` | `1.5f` | 底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。 |

#### `LiquidGlassSurfaceStyle.edge` (`LiquidGlassEdge`)

邊緣上的線。預設關閉。

| 參數 | 預設值 | 作用 |
|---|---|---|
| `outlineWidth` | `0.7.dp` | 緊貼玻璃外側的深色線的寬度。 |
| `outlineAlpha` | `0f` | 深色線在左右兩端的不透明度（0 = 關閉）。 |
| `outlineTopBottom` | `0.4f` | 深色線在上下緣的強度，相對於左右兩端。 |
| `lightWidth` | `1.dp` | 上下緣內側亮帶的寬度。 |
| `lightAlpha` | `0f` | 亮帶的不透明度，往左右兩端淡出（0 = 關閉）。 |
