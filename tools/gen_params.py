"""Generates docs/PARAMETERS*.md and the parameter section of the READMEs, so the tables can never drift from the code.

Names and default values are read from the source, and so are the worked sizes. English descriptions are the KDoc comments; the
Traditional and Simplified Chinese descriptions live in ZH below (keyed by "group.field"). The parameters of the
composables are described in COMPONENTS; the script stops if a name or a default there no longer matches the source.

Run from the repository root:  python tools/gen_params.py
"""
import os
import re

ROOT = os.path.join(os.path.dirname(__file__), "..")
PKG = os.path.join(ROOT, "liquidglass", "src", "main", "java", "io", "github", "kizaki_r", "liquidglass")
SRC = os.path.join(PKG, "LiquidGlassStyle.kt")
OUT = os.path.join(ROOT, "docs")

GROUPS = [  # (class name, key, English title)
    ("LiquidGlassMetrics", "metrics", "Metrics"),
    ("LiquidGlassPanel", "panel", "Panel"),
    ("LiquidGlassLens", "lens", "Lens"),
    ("LiquidGlassColors", "colors", "Colors"),
    ("LiquidGlassMotion", "motion", "Motion"),
    ("LiquidGlassEdge", "edge", "Edge lines"),
]

TITLES = {
    "en": {"metrics": "Metrics", "panel": "Panel", "lens": "Lens", "colors": "Colors", "motion": "Motion", "edge": "Edge lines"},
    "zh-TW": {"metrics": "尺寸與版面", "panel": "底欄玻璃", "lens": "透鏡", "colors": "顏色", "motion": "動畫", "edge": "邊緣線"},
    "zh-CN": {"metrics": "尺寸与布局", "panel": "底栏玻璃", "lens": "透镜", "colors": "颜色", "motion": "动画", "edge": "边缘线"},
}

GROUP_INTRO = {
    "metrics": (
        "Size and layout of the bar and the selection pill.",
        "底欄和選取藥丸的大小與版面。",
        "底栏和选中胶囊的大小与布局。",
    ),
    "panel": (
        "The frosted glass of the bar itself, not the lens.",
        "底欄本身的磨砂玻璃，不含透鏡。",
        "底栏本身的磨砂玻璃，不含透镜。",
    ),
    "lens": (
        "The lifted lens: the selection pill while it is pressed.",
        "浮起的透鏡，也就是按住時的選取藥丸。",
        "浮起的透镜，也就是按住时的选中胶囊。",
    ),
    "colors": (
        "Colors and the theme-dependent opacity of the glass. The defaults differ for light and dark.",
        "玻璃的顏色，以及隨主題而不同的透明度。淺色與深色的預設值不同。",
        "玻璃的颜色，以及随主题而不同的透明度。浅色与深色的默认值不同。",
    ),
    "motion": (
        "Timing and feel. Every spring is `SpringConfig(dampingRatio, stiffness)`: higher stiffness is faster, a damping ratio below 1 overshoots.",
        "動畫的快慢和手感。每個彈簧都是 `SpringConfig(dampingRatio, stiffness)`：剛性越高越快，阻尼比小於 1 會過衝。",
        "动画的快慢和手感。每个弹簧都是 `SpringConfig(dampingRatio, stiffness)`：刚度越高越快，阻尼比小于 1 会过冲。",
    ),
    "edge": (
        "Lines along the edge of the bar and of the lifted lens. Both are off by default; `LiquidGlassDefaults.clearStyle` turns them on.",
        "底欄和浮起的透鏡邊緣上的線。預設都關閉，`LiquidGlassDefaults.clearStyle` 會打開。",
        "底栏和浮起的透镜边缘上的线。默认都关闭，`LiquidGlassDefaults.clearStyle` 会打开。",
    ),
}

ZH = {
    "metrics.barHeight": ("玻璃底欄的高度。", "玻璃底栏的高度。"),
    "metrics.pillHeight": ("靜止時選取藥丸的高度。按住後的透鏡高度是它乘上 `lens.liftScaleY`。", "静止时选中胶囊的高度。按住后的透镜高度是它乘以 `lens.liftScaleY`。"),
    "metrics.contentPadding": ("底欄左右邊緣到第一格、最後一格之間的內縮。", "底栏左右边缘到第一格、最后一格之间的内边距。"),
    "metrics.pillInset": ("藥丸停在第一格或最後一格時，離底欄邊緣的最小距離。", "胶囊停在第一格或最后一格时，离底栏边缘的最小距离。"),
    "metrics.pillExtraWidth": ("藥丸比單一格寬出多少。按住後的透鏡寬度，是藥丸寬度乘上 `lens.liftScaleX`。", "胶囊比单个格子宽出多少。按住后的透镜宽度，是胶囊宽度乘以 `lens.liftScaleX`。"),
    "metrics.maxLensOverhang": ("拖到兩端時，浮起的透鏡最多可以凸出底欄多遠。", "拖到两端时，浮起的透镜最多可以凸出底栏多远。"),
    "metrics.maxRubberBand": ("手指拖過頭時，整條底欄被橫向拉動的最大距離（橡皮筋效果）。", "手指拖过头时，整条底栏被横向拉动的最大距离（橡皮筋效果）。"),
    "metrics.panelPressGrow": ("按住時，玻璃底欄（和它看不見的複本）在寬度上長大多少；是等比放大，所以高度也會按比例變高。", "按住时，玻璃底栏（和它看不见的副本）在宽度上变大多少；是等比放大，所以高度也会按比例变高。"),
    "panel.blur": ("底欄後方內容的模糊半徑（越大越霧，0 = 不模糊）。", "底栏后方内容的模糊半径（越大越雾，0 = 不模糊）。"),
    "panel.rimWidth": ("底欄邊緣折射帶的寬度。", "底栏边缘折射带的宽度。"),
    "panel.rimRefraction": ("邊緣折射帶把後方內容彎折的強度。", "边缘折射带把后方内容弯折的强度。"),
    "panel.saturation": ("底欄後方內容的色彩飽和度（1 = 不變，越大越鮮豔）。", "底栏后方内容的色彩饱和度（1 = 不变，越大越鲜艳）。"),
    "lens.liftScaleX": ("按住後透鏡寬度相對於靜止藥丸的倍率（越大透鏡越寬，1 = 不放大）。", "按住后透镜宽度相对于静止胶囊的倍率（越大透镜越宽，1 = 不放大）。"),
    "lens.liftScaleY": ("按住後透鏡高度相對於靜止藥丸的倍率（越大透鏡越高，1 = 不放大）。", "按住后透镜高度相对于静止胶囊的倍率（越大透镜越高，1 = 不放大）。"),
    "lens.contentScale": ("透鏡裡看到的底欄面板，相對於透鏡外底欄的大小（以透鏡中心縮放）。", "透镜里看到的底栏面板，相对于透镜外底栏的大小（以透镜中心缩放）。"),
    "lens.tabLiftScale": ("透鏡裡的圖示和文字相對於外面的倍率；實際看到的是這個值乘上 `contentScale`（預設約 1.15 倍）。", "透镜里的图标和文字相对于外面的倍率；实际看到的是这个值乘以 `contentScale`（默认约 1.15 倍）。"),
    "lens.rimWidth": ("透鏡邊緣折射帶的寬度，從邊緣往內量。", "透镜边缘折射带的宽度，从边缘向内量。"),
    "lens.rimRefraction": ("最外圈像素往內取樣多深。要遠小於約 8 dp：再深就會取樣到底欄自己的面板，而不是後方內容，邊緣的光影看起來像固定不動。", "最外圈像素向内取样多深。要远小于约 8 dp：再深就会取样到底栏自己的面板，而不是后方内容，边缘的光影看起来像固定不动。"),
    "lens.dispersionWidth": ("透鏡邊緣色散（彩色邊）帶的寬度，內側 40% 逐漸淡出。", "透镜边缘色散（彩色边）带的宽度，内侧 40% 逐渐淡出。"),
    "lens.dispersion": ("色散的最大紅藍分離量，在兩端最強。0 表示沒有色散。", "色散的最大红蓝分离量，在两端最强。0 表示没有色散。"),
    "lens.innerShadowRadius": ("透鏡邊緣內陰影的模糊半徑。", "透镜边缘内阴影的模糊半径。"),
    "lens.innerShadowOffsetY": ("內陰影的垂直位移，形成上緣受光的斜面。", "内阴影的垂直位移，形成上缘受光的斜面。"),
    "lens.innerShadowAlpha": ("內陰影的不透明度（0 = 關閉）。", "内阴影的不透明度（0 = 关闭）。"),
    "colors.panelColor": ("玻璃底欄表面的顏色（含透明度）。", "玻璃底栏表面的颜色（含透明度）。"),
    "colors.restingPillColor": ("靜止時灰色選取藥丸的顏色。", "静止时灰色选中胶囊的颜色。"),
    "colors.lensSeenBlur": ("透鏡裡看到的底欄的模糊；比 `panel.blur` 小，就能看到更多後方內容。", "透镜里看到的底栏的模糊；比 `panel.blur` 小，就能看到更多后方内容。"),
    "colors.lensSeenSurfaceAlpha": ("透鏡裡看到的底欄面板的不透明度倍率；越小透鏡越透。", "透镜里看到的底栏面板的不透明度倍率；越小透镜越透。"),
    "colors.pressGlow": ("按住時跟著手指的白色柔光強度（0 = 關閉，1 = 全開）。", "按住时跟着手指的白色柔光强度（0 = 关闭，1 = 全开）。"),
    "motion.tapSlide": ("單擊後藥丸滑向該分頁的彈簧；剛性越低，滑得越慢、越看得清楚。", "单击后胶囊滑向该标签的弹簧；刚度越低，滑得越慢、越看得清楚。"),
    "motion.follow": ("拖曳時藥丸跟著手指的彈簧。", "拖动时胶囊跟着手指的弹簧。"),
    "motion.pressGlow": ("按下時玻璃效果（折射、高光、陰影）淡入的彈簧。", "按下时玻璃效果（折射、高光、阴影）淡入的弹簧。"),
    "motion.liftX": ("按下時透鏡變寬的彈簧。", "按下时透镜变宽的弹簧。"),
    "motion.liftY": ("按下時透鏡變高的彈簧。", "按下时透镜变高的弹簧。"),
    "motion.releaseGlow": ("放手時玻璃效果淡出的彈簧。", "放手时玻璃效果淡出的弹簧。"),
    "motion.releaseScale": ("放手時透鏡縮回靜止藥丸的彈簧。", "放手时透镜缩回静止胶囊的弹簧。"),
    "motion.velocity": ("手指速度的平滑彈簧，速度再去驅動果凍拉伸。", "手指速度的平滑弹簧，速度再去驱动果冻拉伸。"),
    "motion.rubberBand": ("拖過頭放手後，底欄彈回原位的彈簧。", "拖过头放手后，底栏弹回原位的弹簧。"),
    "motion.jellyStretchX": ("每單位速度造成的寬度變化（越大越有果凍感，0 = 關閉）：往後面的分頁移動時變寬，往前面移動時變窄。", "每单位速度造成的宽度变化（越大越有果冻感，0 = 关闭）：往后面的标签移动时变宽，往前面移动时变窄。"),
    "motion.jellyStretchY": ("每單位速度造成的高度變化，方向和寬度相反。", "每单位速度造成的高度变化，方向和宽度相反。"),
    "motion.jellyLimit": ("上述變形的上限。0.2 時，透鏡最多變寬 25% 或變窄 17%。請小於 1。", "上述变形的上限。0.2 时，透镜最多变宽 25% 或变窄 17%。请小于 1。"),
    "edge.outlineWidth": ("緊貼玻璃外側的深色線的寬度。", "紧贴玻璃外侧的深色线的宽度。"),
    "edge.outlineAlpha": ("深色線在左右兩端的不透明度（0 = 關閉）。", "深色线在左右两端的不透明度（0 = 关闭）。"),
    "edge.outlineTopBottom": ("深色線在上下緣的強度，相對於左右兩端。", "深色线在上下缘的强度，相对于左右两端。"),
    "edge.lightWidth": ("上下緣內側亮帶的寬度。", "上下缘内侧亮带的宽度。"),
    "edge.lightAlpha": ("亮帶的不透明度，往左右兩端淡出（0 = 關閉）。", "亮带的不透明度，往左右两端淡出（0 = 关闭）。"),
}

HEAD = {
    "en": (
        "# Parameter reference",
        "Everything you can adjust in `LiquidGlassTabBar`, generated from the source code.",
        ("Parameter", "Default", "What it does"),
        ("Parameter", "Light", "Dark", "What it does"),
        "Language: English · [繁體中文](PARAMETERS.zh-TW.md) · [简体中文](PARAMETERS.zh-CN.md)",
    ),
    "zh-TW": (
        "# 參數總表",
        "`LiquidGlassTabBar` 所有可以調整的東西，由程式碼自動產生。",
        ("參數", "預設值", "作用"),
        ("參數", "淺色", "深色", "作用"),
        "語言：[English](PARAMETERS.md) · 繁體中文 · [简体中文](PARAMETERS.zh-CN.md)",
    ),
    "zh-CN": (
        "# 参数总表",
        "`LiquidGlassTabBar` 所有可以调整的东西，由代码自动生成。",
        ("参数", "默认值", "作用"),
        ("参数", "浅色", "深色", "作用"),
        "语言：[English](PARAMETERS.md) · [繁體中文](PARAMETERS.zh-TW.md) · 简体中文",
    ),
}

LANGS = ("en", "zh-TW", "zh-CN")

# composable -> (file, [(parameter, default in the source or None, text shown for the default, (en, zh-TW, zh-CN))])
REQ = {"en": "required", "zh-TW": "必填", "zh-CN": "必填"}
COMPONENTS = [
    ("LiquidGlassTabBar", "LiquidGlassTabBar.kt", [
        ("selectedIndex", None, None, ("Index of the selected slot, counted from 0.", "目前選取的是第幾格，從 0 算起。", "当前选中的是第几格，从 0 算起。")),
        ("onTabSelected", None, None, ("Called with the new index when the selection changes.", "選取改變時呼叫，傳入新的格數。", "选中项改变时调用，传入新的格数。")),
        ("tabsCount", None, None, ("Number of slots in the bar, including ones that are not tabs.", "底欄的總格數，不是分頁的格子也要算。", "底栏的总格数，不是标签的格子也要算。")),
        ("modifier", "Modifier", "`Modifier`", ("Position and width of the bar. The bar fills the width it is given, so horizontal padding here makes it narrower.", "底欄的位置和寬度。底欄會填滿拿到的寬度，在這裡加水平 padding 就會變窄。", "底栏的位置和宽度。底栏会填满拿到的宽度，在这里加水平 padding 就会变窄。")),
        ("backdrop", "*", {"en": "from `LiquidGlassScaffold`", "zh-TW": "由 `LiquidGlassScaffold` 提供", "zh-CN": "由 `LiquidGlassScaffold` 提供"}, ("The content the glass bends. Pass it only if you do not use the scaffold.", "玻璃要彎折的內容。不用 Scaffold 時才需要自己傳。", "玻璃要弯折的内容。不用 Scaffold 时才需要自己传。")),
        ("darkTheme", "isSystemInDarkTheme()", "`isSystemInDarkTheme()`", ("Picks the default `style` and `accentColor`. Pass your app's own theme.", "決定 `style` 和 `accentColor` 的預設值。請傳 App 自己的主題。", "决定 `style` 和 `accentColor` 的默认值。请传应用自己的主题。")),
        ("style", "LiquidGlassDefaults.style(darkTheme)", "`LiquidGlassDefaults.style(darkTheme)`", ("Every value in the six groups below.", "下面六組的所有數值。", "下面六组的所有数值。")),
        ("accentColor", "if (darkTheme) Color.White else Color.Black", {"en": "black in light, white in dark", "zh-TW": "淺色為黑，深色為白", "zh-CN": "浅色为黑，深色为白"}, ("Color of the icons and labels seen inside the lens.", "透鏡裡看到的圖示和文字的顏色。", "透镜里看到的图标和文字的颜色。")),
        ("isSelectable", "{ true }", {"en": "every slot", "zh-TW": "每一格都可以", "zh-CN": "每一格都可以"}, ("Return `false` for a slot the pill should skip.", "藥丸要跳過的格子，回傳 `false`。", "胶囊要跳过的格子，返回 `false`。")),
        ("onTabReselected", "{}", {"en": "does nothing", "zh-TW": "不做事", "zh-CN": "不做事"}, ("Called when the tab that is already selected is tapped.", "點到已經選取的分頁時呼叫。", "点到已经选中的标签时调用。")),
        ("content", None, None, ("The slots, from first to last.", "每一格的內容，從第一格排到最後一格。", "每一格的内容，从第一格排到最后一格。")),
    ]),
    ("LiquidGlassTab", "LiquidGlassTabBar.kt", [
        ("onClick", None, None, ("What a click from an accessibility service does. Touches go through `onTabSelected`.", "無障礙服務觸發點擊時要做的事。一般觸控走 `onTabSelected`。", "无障碍服务触发点击时要做的事。一般触控走 `onTabSelected`。")),
        ("modifier", "Modifier", "`Modifier`", ("Applied to the slot.", "套用在這一格上。", "应用在这一格上。")),
        ("content", None, None, ("Icon, label or anything else, stacked in a column. Their size and resting color are yours to set here.", "圖示、文字或其他內容，直向排列。大小和靜止時的顏色在這裡自己設。", "图标、文字或其他内容，纵向排列。大小和静止时的颜色在这里自己设。")),
    ]),
    ("LiquidGlassScaffold", "LiquidGlassScaffold.kt", [
        ("modifier", "Modifier", "`Modifier`", ("Applied to the whole screen.", "套用在整個畫面上。", "应用在整个画面上。")),
        ("bar", None, None, ("Where the tab bar goes. It is a `BoxScope`, so `Modifier.align` works.", "放底欄的地方。這裡是 `BoxScope`，可以用 `Modifier.align`。", "放底栏的地方。这里是 `BoxScope`，可以用 `Modifier.align`。")),
        ("content", None, None, ("Your screen. It has to extend under the bar.", "你的畫面，要延伸到底欄後面。", "你的画面，要延伸到底栏后面。")),
    ]),
]

# Worked example: a five-slot bar that is 344 dp wide (a 384 dp wide phone with 20 dp of padding on each side).
EX_BAR, EX_SLOTS = 344, 5

TEXT = {
    "sizes": ("How big the lens is", "透鏡有多大", "透镜有多大"),
    "sizes_intro": (
        "The lens has no width or height of its own. It is the resting pill, scaled up. The last column is a bar {bar} dp wide with {n} slots and the default style.",
        "透鏡沒有自己的寬高欄位，它是靜止藥丸放大後的樣子。最後一欄以寬 {bar} dp、{n} 格的底欄和預設樣式為例。",
        "透镜没有自己的宽高字段，它是静止胶囊放大后的样子。最后一栏以宽 {bar} dp、{n} 格的底栏和默认样式为例。",
    ),
    "sizes_head": (("On screen", "How it is worked out", "Example"), ("畫面上的東西", "怎麼算", "例子"), ("画面上的东西", "怎么算", "例子")),
    "slot": ("One slot", "一格的寬度", "一格的宽度"),
    "slot_f": ("(bar width − 2 × `metrics.contentPadding`) ÷ `tabsCount`", "（底欄寬 − 2 × `metrics.contentPadding`）÷ `tabsCount`", "（底栏宽 − 2 × `metrics.contentPadding`）÷ `tabsCount`"),
    "pill": ("Pill at rest", "靜止的藥丸", "静止的胶囊"),
    "pill_f": ("(slot + `metrics.pillExtraWidth`) × `metrics.pillHeight`", "（一格寬 + `metrics.pillExtraWidth`）× `metrics.pillHeight`", "（一格宽 + `metrics.pillExtraWidth`）× `metrics.pillHeight`"),
    "lens": ("Lens while pressed", "按住時的透鏡", "按住时的透镜"),
    "lens_f": ("(pill width × `lens.liftScaleX`) × (pill height × `lens.liftScaleY`)", "（藥丸寬 × `lens.liftScaleX`）×（藥丸高 × `lens.liftScaleY`）", "（胶囊宽 × `lens.liftScaleX`）×（胶囊高 × `lens.liftScaleY`）"),
    "icon": ("Icons inside the lens", "透鏡裡的圖示", "透镜里的图标"),
    "icon_f": ("`lens.tabLiftScale` × `lens.contentScale`, relative to the icons outside", "`lens.tabLiftScale` × `lens.contentScale`，相對於透鏡外的圖示", "`lens.tabLiftScale` × `lens.contentScale`，相对于透镜外的图标"),
    "bar": ("Bar while pressed", "按住時的底欄", "按住时的底栏"),
    "bar_f": ("width + `metrics.panelPressGrow`; the height grows by the same ratio", "寬 + `metrics.panelPressGrow`，高度按同樣比例變大", "宽 + `metrics.panelPressGrow`，高度按同样比例变大"),
    "sizes_after": (
        "To get a lens of a certain size, divide it by the pill's size. In this example a 120 × 72 dp lens needs `liftScaleX = {x}f` and `liftScaleY = {y}f`. Moving the pill quickly changes its size a little on top of that; see `motion.jellyLimit`.",
        "想要指定大小的透鏡，就用目標大小除以藥丸的大小。以這個例子來說，要 120 × 72 dp 的透鏡，就設 `liftScaleX = {x}f`、`liftScaleY = {y}f`。快速移動時大小還會再變一點，見 `motion.jellyLimit`。",
        "想要指定大小的透镜，就用目标大小除以胶囊的大小。以这个例子来说，要 120 × 72 dp 的透镜，就设 `liftScaleX = {x}f`、`liftScaleY = {y}f`。快速移动时大小还会再变一点，见 `motion.jellyLimit`。",
    ),
    "components": ("Parameters of the composables", "元件的參數", "组件的参数"),
    "groups_intro": (
        "The six groups below make up `LiquidGlassStyle`, {n} fields in all. Lengths are dp on screen at full press.",
        "下面六組合起來就是 `LiquidGlassStyle`，共 {n} 個欄位。長度單位是 dp，指按到底時在螢幕上的大小。",
        "下面六组合起来就是 `LiquidGlassStyle`，共 {n} 个字段。长度单位是 dp，指按到底时在屏幕上的大小。",
    ),
    "clear": ("What `clearStyle` changes", "`clearStyle` 改了哪些值", "`clearStyle` 改了哪些值"),
    "clear_intro": (
        "`LiquidGlassDefaults.clearStyle(darkTheme)` differs from the default style in these fields only.",
        "`LiquidGlassDefaults.clearStyle(darkTheme)` 和預設樣式只差這幾個欄位。",
        "`LiquidGlassDefaults.clearStyle(darkTheme)` 和默认样式只差这几个字段。",
    ),
    "clear_head": (("Field", "Light", "Dark"), ("欄位", "淺色", "深色"), ("字段", "浅色", "深色")),
    "fixed": ("What cannot be changed", "不能調整的部分", "不能调整的部分"),
    "fixed_body": (
        "There is no field for these: the capsule shape of the bar and the lens, the soft drop shadow and the thin highlight around both, the faint color fringe on the bar's own rim, the 1 dp gap between items in a tab, and the equal width of the slots.",
        "這些沒有對應的欄位：底欄和透鏡的膠囊外形、兩者外圍的柔和陰影和細高光、底欄自己邊緣的淡淡彩邊、分頁內各項目之間 1 dp 的間距，以及每格等寬。",
        "这些没有对应的字段：底栏和透镜的胶囊外形、两者外围的柔和阴影和细高光、底栏自己边缘的淡淡彩边、标签内各项目之间 1 dp 的间距，以及每格等宽。",
    ),
}


def field_refs(doc):
    """[LiquidGlassLens.liftScaleX] -> `lens.liftScaleX`, the way the field is written in code."""
    for cname, key, _ in GROUPS:
        doc = doc.replace("[%s." % cname, "[%s." % key)
    return re.sub(r"\[([\w.]+)\]", r"`\1`", doc)


def parse():
    text = open(SRC, encoding="utf-8").read()
    classes = {}
    for cname, key, _ in GROUPS:
        m = re.search(r"data class %s\((.*?)\n\)" % cname, text, re.S)
        body = m.group(1)
        fields, doc, in_doc = [], [], False
        for line in body.split("\n"):
            s = line.strip()
            if s.startswith("/**"):
                doc = []
                in_doc = True
                s = s[3:].strip()
                if s.endswith("*/"):
                    doc.append(s[:-2].strip())
                    in_doc = False
                elif s:
                    doc.append(s)
                continue
            if in_doc:
                if s.endswith("*/"):
                    s = s[:-2].strip()
                    in_doc = False
                s = s.lstrip("*").strip()
                if s:
                    doc.append(s)
                continue
            m2 = re.match(r"val (\w+): ([\w.]+)(?: = (.+?))?,?$", s)
            if m2:
                fields.append((m2.group(1), m2.group(2), m2.group(3), field_refs(" ".join(doc))))
                doc = []
        classes[key] = fields
    # theme colours
    cm = re.search(r"fun colors\(darkTheme: Boolean\): LiquidGlassColors =\s*if \(darkTheme\) \{(.*?)\} else \{(.*?)\n        \}", text, re.S)
    def kv(block):
        out = {}
        for k, v in re.findall(r"(\w+) = (.+?),\n", block + "\n"):
            out[k] = v.strip().rstrip(",")
        return out
    dark, light = kv(cm.group(1)), kv(cm.group(2))
    return classes, light, dark, parse_clear(text, light, dark)


def parse_clear(text, light, dark):
    """[(group.field, light value, dark value)] for every field that clearStyle sets."""
    body = re.search(r"fun clearStyle\(darkTheme: Boolean\): LiquidGlassStyle =\n(.*?)\n        \)\n", text, re.S).group(1)
    rows = []
    panel = re.search(r"panel = LiquidGlassPanel\((.*?)\),", body).group(1)
    rows += [("panel." + k, v, v) for k, v in re.findall(r"(\w+) = ([\w.]+)", panel)]
    blocks = re.search(r"colors\(true\)\.copy\((.*?)\n                \)\n.*?colors\(false\)\.copy\((.*?)\n                \)\n", body, re.S)
    d, l = (dict(re.findall(r"(\w+) = (.+?),\n", b + "\n")) for b in blocks.groups())
    rows += [("colors." + k, l.get(k, light[k]), d.get(k, dark[k])) for k in light if k in d or k in l]
    edge = re.search(r"edge = LiquidGlassEdge\((.*?)\n            \)", body, re.S).group(1)
    pairs = re.findall(r"(\w+) = if \(darkTheme\) ([\w.]+) else ([\w.]+)", edge)
    assert len(pairs) == edge.count(" = "), "clearStyle's edge values are written in a form this script cannot read"
    rows += [("edge." + k, l, d) for k, d, l in pairs]
    return rows


def check_components():
    """Stops if COMPONENTS and the function signatures disagree."""
    for fn, fname, params in COMPONENTS:
        text = open(os.path.join(PKG, fname), encoding="utf-8").read()
        sig = re.search(r"\nfun (?:RowScope\.)?%s\((.*?)\n\) \{" % fn, text, re.S).group(1)
        found = re.findall(r"\n    (\w+): (.*?)(?=,\n    \w+: |,?$)", sig, re.S)
        assert [n for n, _ in found] == [p[0] for p in params], "%s: parameters changed: %s" % (fn, [n for n, _ in found])
        for (name, decl), (_, default, _, _) in zip(found, params):
            actual = decl.split(" = ", 1)[1].strip() if " = " in decl else None
            assert (default == "*" and actual) or actual == default, "%s.%s: default is now %s" % (fn, name, actual)


def clean(v):
    v = v.replace("Color(0x", "#").replace(".copy(alpha = ", " @ ").replace(")", "") if v.startswith("Color(") else v
    return v


def colour(v):
    # Color(0xFF0C0C0E).copy(alpha = 0.9f)  ->  #0C0C0E @ 0.9 ; Color.White.copy(alpha = 0.1f) -> white @ 0.1
    m = re.match(r"Color\(0xFF([0-9A-Fa-f]{6})\)\.copy\(alpha = ([\d.]+)f\)", v)
    if m:
        return "`#%s` @ %s" % (m.group(1).upper(), m.group(2))
    m = re.match(r"Color\.(\w+)\.copy\(alpha = ([\d.]+)f\)", v)
    if m:
        return "`%s` @ %s" % (m.group(1).lower(), m.group(2))
    return "`%s`" % v


def pretty(v):
    return "`%s`" % v.replace("SpringConfig(", "SpringConfig(")


def value(field, v):
    return colour(v) if field.endswith("Color") else pretty(v)


def table(head, rows):
    return ["| %s |" % " | ".join(head), "|" + "---|" * len(head)] + ["| %s |" % " | ".join(r) for r in rows] + [""]


def num(x, digits=1):
    return ("%.*f" % (digits, x)).rstrip("0").rstrip(".")


def sizes(i, classes):
    d = {"%s.%s" % (k, f[0]): f[2] for k, fields in classes.items() for f in fields}
    n = lambda key: float(re.match(r"[\d.]+?(?=\.dp|f|$)", d[key]).group(0))
    slot = (EX_BAR - 2 * n("metrics.contentPadding")) / EX_SLOTS
    pill_w, pill_h = slot + n("metrics.pillExtraWidth"), n("metrics.pillHeight")
    grow = 1 + n("metrics.panelPressGrow") / EX_BAR
    size = lambda w, h: "%s × %s dp" % (num(w), num(h))
    t = lambda key: TEXT[key][i]
    out = [t("sizes_intro").format(bar=EX_BAR, n=EX_SLOTS), ""]
    out += table(t("sizes_head"), [
        (t("slot"), t("slot_f"), num(slot) + " dp"),
        (t("pill"), t("pill_f"), size(pill_w, pill_h)),
        (t("lens"), t("lens_f"), size(pill_w * n("lens.liftScaleX"), pill_h * n("lens.liftScaleY"))),
        (t("icon"), t("icon_f"), "%s×" % num(n("lens.tabLiftScale") * n("lens.contentScale"), 2)),
        (t("bar"), t("bar_f"), size(EX_BAR * grow, n("metrics.barHeight") * grow)),
    ])
    return out + [t("sizes_after").format(x=num(120 / pill_w, 2), y=num(72 / pill_h, 2)), ""]


def body(lang, parsed, level):
    """The parameter section, shared by docs/PARAMETERS*.md (level 2) and the READMEs (level 3)."""
    classes, light, dark, clear = parsed
    i = LANGS.index(lang)
    h, sub = "#" * level + " ", "#" * (level + 1) + " "
    t = lambda key: TEXT[key][i]
    _, _, head3, head4, _ = HEAD[lang]
    out = [h + t("sizes"), ""] + sizes(i, classes)
    out += [h + t("components"), ""]
    for fn, _, params in COMPONENTS:
        rows = []
        for name, default, shown, texts in params:
            shown = REQ[lang] if default is None else shown[lang] if isinstance(shown, dict) else shown
            rows.append(("`%s`" % name, shown, texts[i]))
        out += ["%s`%s`" % (sub, fn), ""] + table(head3, rows)
    out += [h + "`LiquidGlassStyle`", "", t("groups_intro").format(n=sum(len(f) for f in classes.values())), ""]
    for cname, key, _ in GROUPS:
        out += ["%s%s (`%s`)" % (sub, TITLES[lang][key], key), "", GROUP_INTRO[key][i], ""]
        desc = lambda name, doc: doc if lang == "en" else ZH["%s.%s" % (key, name)][i - 1]
        if key == "colors":
            out += table(head4, [("`%s`" % n, value(n, light[n]), value(n, dark[n]), desc(n, doc)) for n, _, _, doc in classes[key]])
        else:
            out += table(head3, [("`%s`" % n, pretty(default), desc(n, doc)) for n, _, default, doc in classes[key]])
    out += [h + t("clear"), "", t("clear_intro"), ""]
    out += table(t("clear_head"), [("`%s`" % f, value(f, l), value(f, d)) for f, l, d in clear])
    out += [h + t("fixed"), "", t("fixed_body"), ""]
    return "\n".join(out)


BEGIN, END = "<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->", "<!-- end of parameters -->"


def main():
    parsed = parse()
    check_components()
    # every field must have a Chinese description, otherwise fail loudly
    for key, fields in parsed[0].items():
        for name, *_ in fields:
            assert ("%s.%s" % (key, name)) in ZH, "missing zh text for %s.%s" % (key, name)
    os.makedirs(OUT, exist_ok=True)
    for lang, suffix in (("en", ""), ("zh-TW", ".zh-TW"), ("zh-CN", ".zh-CN")):
        title, intro, _, _, langline = HEAD[lang]
        with open(os.path.join(OUT, "PARAMETERS%s.md" % suffix), "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join([title, "", langline, "", intro, "", body(lang, parsed, 2)]))
        readme = os.path.join(ROOT, "README%s.md" % suffix)
        text = open(readme, encoding="utf-8").read()
        assert text.count(BEGIN) == 1 and text.count(END) == 1, "markers missing in " + readme
        before, rest = text.split(BEGIN)
        with open(readme, "w", encoding="utf-8", newline="\n") as f:
            f.write(before + BEGIN + "\n\n" + body(lang, parsed, 3) + "\n" + END + rest.split(END)[1])
        print("wrote PARAMETERS%s.md and README%s.md" % (suffix, suffix))
    print({k: len(v) for k, v in parsed[0].items()}, "fields")


if __name__ == "__main__":
    main()
