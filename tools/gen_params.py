"""Generates docs/PARAMETERS*.md, docs/CONTROLS*.md and the parameter section of the READMEs, so the tables can never
drift from the code.

Names and default values are read from the source, and so are the worked sizes. English descriptions are the KDoc comments.

Tab bar: the Traditional and Simplified Chinese descriptions live in ZH below (keyed by "group.field"). The parameters of
its composables are described in COMPONENTS; the script stops if a name or a default there no longer matches the source.

Other components and system settings: names, types and defaults come from the signatures and the style classes. Their
Chinese descriptions live in PARAM_ZH, FIELD_ZH and SUMMARY_ZH. The script stops when a parameter, field, class or
component has no description or translation, and when a translation has nothing left to describe.

Run from the repository root:  python tools/gen_params.py
"""
import os
import re
import sys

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
    ("LiquidGlassLegibility", "legibility", "Legibility"),
]

TITLES = {
    "en": {"metrics": "Metrics", "panel": "Panel", "lens": "Lens", "colors": "Colors", "motion": "Motion", "edge": "Edge lines", "legibility": "Legibility"},
    "zh-TW": {"metrics": "尺寸與版面", "panel": "底欄玻璃", "lens": "透鏡", "colors": "顏色", "motion": "動畫", "edge": "邊緣線", "legibility": "可讀性"},
    "zh-CN": {"metrics": "尺寸与布局", "panel": "底栏玻璃", "lens": "透镜", "colors": "颜色", "motion": "动画", "edge": "边缘线", "legibility": "可读性"},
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
    "legibility": (
        "A minimum contrast between the tab labels and the glass behind them. Off by default. From Android 13 it is applied pixel by pixel after the blur; below that the panel is made more opaque.",
        "分頁文字和後方玻璃之間的最低對比度。預設關閉。Android 13 起在模糊之後逐像素套用；更舊的版本改成讓底欄面板更不透明。",
        "标签文字和后方玻璃之间的最低对比度。默认关闭。Android 13 起在模糊之后逐像素应用；更旧的版本改为让底栏面板更不透明。",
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
    "legibility.minContrast": ("分頁文字和後方玻璃之間的最低對比度（WCAG 比值，1 到 21）。1 = 關閉；4.5 是 AA 等級。選取中的分頁也算在內：藥丸底下的玻璃會依底欄 `accentColor` 的需要調整，所以藥丸可能比底欄其他部分亮或暗。", "标签文字和后方玻璃之间的最低对比度（WCAG 比值，1 到 21）。1 = 关闭；4.5 是 AA 级。选中的标签也算在内：胶囊底下的玻璃会按底栏 `accentColor` 的需要调整，所以胶囊可能比底栏其他部分亮或暗。"),
    "legibility.labelColor": ("未選取的分頁文字的顏色。Unspecified = 淺色主題為黑，深色主題為白。任何玻璃都達不到 `minContrast` 的顏色，後面會墊純白或純黑。", "未选中的标签文字的颜色。Unspecified = 浅色主题为黑，深色主题为白。任何玻璃都达不到 `minContrast` 的颜色，后面会垫纯白或纯黑。"),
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
        ("onTabSelected", None, None, ("Called with the new index when the user picks another tab, by touch or through an accessibility service. Not called when your app changes `selectedIndex` itself.", "使用者選了別的分頁時呼叫，傳入新的格數；觸控和無障礙服務都算。App 自己改 `selectedIndex` 時不會呼叫。", "用户选了别的标签时调用，传入新的格数；触控和无障碍服务都算。App 自己改 `selectedIndex` 时不会调用。")),
        ("tabsCount", None, None, ("Number of slots in the bar, including ones that are not tabs.", "底欄的總格數，不是分頁的格子也要算。", "底栏的总格数，不是标签的格子也要算。")),
        ("modifier", "Modifier", "`Modifier`", ("Position and width of the bar. The bar fills the width it is given, so horizontal padding here makes it narrower.", "底欄的位置和寬度。底欄會填滿拿到的寬度，在這裡加水平 padding 就會變窄。", "底栏的位置和宽度。底栏会填满拿到的宽度，在这里加水平 padding 就会变窄。")),
        ("backdrop", "*", {"en": "from `LiquidGlassScaffold`", "zh-TW": "由 `LiquidGlassScaffold` 提供", "zh-CN": "由 `LiquidGlassScaffold` 提供"}, ("The content the glass bends. Pass it only if you do not use the scaffold.", "玻璃要彎折的內容。不用 Scaffold 時才需要自己傳。", "玻璃要弯折的内容。不用 Scaffold 时才需要自己传。")),
        ("darkTheme", "isSystemInDarkTheme()", "`isSystemInDarkTheme()`", ("Picks the default `style` and `accentColor`. Pass your app's own theme.", "決定 `style` 和 `accentColor` 的預設值。請傳 App 自己的主題。", "决定 `style` 和 `accentColor` 的默认值。请传应用自己的主题。")),
        ("style", "LiquidGlassDefaults.style(darkTheme)", "`LiquidGlassDefaults.style(darkTheme)`", ("Every value in the {groups} groups below.", "下面{groups}組的所有數值。", "下面{groups}组的所有数值。")),
        ("accentColor", "if (darkTheme) Color.White else Color.Black", {"en": "black in light, white in dark", "zh-TW": "淺色為黑，深色為白", "zh-CN": "浅色为黑，深色为白"}, ("Color of the icons and labels seen inside the lens.", "透鏡裡看到的圖示和文字的顏色。", "透镜里看到的图标和文字的颜色。")),
        ("isSelectable", "{ true }", {"en": "every slot", "zh-TW": "每一格都可以", "zh-CN": "每一格都可以"}, ("Return `false` for a slot the pill should skip.", "藥丸要跳過的格子，回傳 `false`。", "胶囊要跳过的格子，返回 `false`。")),
        ("onTabReselected", "{}", {"en": "does nothing", "zh-TW": "不做事", "zh-CN": "不做事"}, ("Called when the tab that is already selected is tapped.", "點到已經選取的分頁時呼叫。", "点到已经选中的标签时调用。")),
        ("content", None, None, ("The slots, from first to last.", "每一格的內容，從第一格排到最後一格。", "每一格的内容，从第一格排到最后一格。")),
    ]),
    ("LiquidGlassTab", "LiquidGlassTabBar.kt", [
        ("modifier", "Modifier", "`Modifier`", ("Applied to the slot.", "套用在這一格上。", "应用在这一格上。")),
        ("content", None, None, ("Icon, label or anything else, stacked in a column. Their size and resting color are yours to set here.", "圖示、文字或其他內容，直向排列。大小和靜止時的顏色在這裡自己設。", "图标、文字或其他内容，纵向排列。大小和静止时的颜色在这里自己设。")),
    ]),
    ("LiquidGlassScaffold", "LiquidGlassScaffold.kt", [
        ("modifier", "Modifier", "`Modifier`", ("Applied to the whole screen.", "套用在整個畫面上。", "应用在整个画面上。")),
        ("bar", None, None, ("Where the tab bar goes. It is a `BoxScope`, so `Modifier.align` works.", "放底欄的地方。這裡是 `BoxScope`，可以用 `Modifier.align`。", "放底栏的地方。这里是 `BoxScope`，可以用 `Modifier.align`。")),
        ("backgroundColor", "Color.Unspecified", "`Color.Unspecified`", ("The color behind `content`, where `content` does not draw one itself. It is only used for what the glass shows, not drawn on the screen. `Color.Unspecified` = the theme's window background, if that is a plain color and is not a light one while the system is in dark mode.", "`content` 自己沒畫背景的地方，後面是什麼顏色。只用在玻璃裡看到的內容，不會畫到畫面上。`Color.Unspecified` = 主題的視窗背景（前提是它是純色，而且系統為深色模式時它不是淺色）。", "`content` 自己没画背景的地方，后面是什么颜色。只用于玻璃里看到的内容，不会画到屏幕上。`Color.Unspecified` = 主题的窗口背景（前提是它是纯色，而且系统为深色模式时它不是浅色）。")),
        ("content", None, None, ("Your screen. It has to extend under the bar.", "你的畫面，要延伸到底欄後面。", "你的画面，要延伸到底栏后面。")),
    ]),
]

GROUP_COUNT = {6: ("six", "六"), 7: ("seven", "七"), 8: ("eight", "八")}


def group_count(lang):
    return GROUP_COUNT[len(GROUPS)][0 if lang == "en" else 1]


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
        "The {groups} groups below make up `LiquidGlassStyle`, {n} fields in all. Lengths are dp on screen at full press.",
        "下面{groups}組合起來就是 `LiquidGlassStyle`，共 {n} 個欄位。長度單位是 dp，指按到底時在螢幕上的大小。",
        "下面{groups}组合起来就是 `LiquidGlassStyle`，共 {n} 个字段。长度单位是 dp，指按到底时在屏幕上的大小。",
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


# ---------------------------------------------------------------------------------------------------------------------
# The other components, documented in docs/CONTROLS*.md, and the system settings, at the end of docs/PARAMETERS*.md.
# Names, types, defaults and English descriptions are read from the source. What is written here is the Chinese, and
# English only where the KDoc has nothing for a parameter.

# (anchor functions, style class, defaults function, {function: which KDoc paragraphs introduce it})
CONTROLS = [
    (("LiquidGlassSlider",), "LiquidGlassSliderStyle", "sliderStyle", {"LiquidGlassSlider": (0,)}),
    (("LiquidGlassSwitch",), "LiquidGlassSwitchStyle", "switchStyle", {"LiquidGlassSwitch": (0,)}),
    (("LiquidGlassSegmentedControl",), "LiquidGlassSegmentedControlStyle", "segmentedControlStyle",
     {"LiquidGlassSegmentedControl": (0, 2)}),
    (("LiquidGlassButton", "LiquidGlassIconButton"), "LiquidGlassButtonStyle", "buttonStyle",
     {"LiquidGlassButton": (0, 1), "LiquidGlassIconButton": (0,)}),
    (("LiquidGlassSurface",), "LiquidGlassSurfaceStyle", "surfaceStyle", {"LiquidGlassSurface": (0, 1)}),
]

# (function, KDoc paragraph) -> Chinese
SUMMARY_ZH = {
    ("LiquidGlassSlider", 0): (
        "放在頁面裡使用的水平滑桿。靜止時是膠囊軌道和實心滑塊；觸碰時滑塊浮起成透明的透鏡，邊緣看得到彎折的軌道。不需要背景內容：透鏡折射的是滑桿自己軌道的複本。",
        "放在页面里使用的水平滑动条。静止时是胶囊轨道和实心滑块；触摸时滑块浮起成透明的透镜，边缘看得到弯折的轨道。不需要背景内容：透镜折射的是滑动条自己轨道的副本。",
    ),
    ("LiquidGlassSwitch", 0): (
        "開關。靜止時是平面軌道和實心滑塊；觸碰時滑塊浮起成透明的透鏡，在邊緣把軌道折彎。不使用頁面的背景內容，所以放在哪裡都能用，有沒有 `LiquidGlassScaffold` 都可以。",
        "开关。静止时是平面轨道和实心滑块；触摸时滑块浮起成透明的透镜，在边缘把轨道折弯。不使用页面的背景内容，所以放在哪里都能用，有没有 `LiquidGlassScaffold` 都可以。",
    ),
    ("LiquidGlassSegmentedControl", 0): (
        "分段控制項：一排等寬的分段，用在關係密切的幾個選項，例如篩選條件或檢視模式。",
        "分段控件：一排等宽的分段，用于关系密切的几个选项，例如筛选条件或视图模式。",
    ),
    ("LiquidGlassSegmentedControl", 2): (
        "放在頁面裡時不需要其他東西。放進 `LiquidGlassScaffold` 的 `bar` 插槽（或傳入代表後方內容的 `backdrop`）就會浮起：軌道是磨砂玻璃，透鏡裡也看得到頁面。",
        "放在页面里时不需要其他东西。放进 `LiquidGlassScaffold` 的 `bar` 插槽（或传入代表后方内容的 `backdrop`）就会浮起：轨道是磨砂玻璃，透镜里也看得到页面。",
    ),
    ("LiquidGlassButton", 0): (
        "浮起的玻璃按鈕：膠囊形，放文字，或圖示加文字。只放一個圖示時用 `LiquidGlassIconButton`。",
        "浮起的玻璃按钮：胶囊形，放文字，或图标加文字。只放一个图标时用 `LiquidGlassIconButton`。",
    ),
    ("LiquidGlassButton", 1): (
        "它是設計來浮在頁面上的，請放進 `LiquidGlassScaffold` 的 `bar` 插槽，這樣才會折射頁面。沒有背景內容時（放在頁面裡）是半透明的平面填色。不要自己把它放在底欄或 `LiquidGlassSurface` 的玻璃上；在 `LiquidGlassSurface` 裡面時它會自己變成平面。",
        "它是设计来浮在页面上的，请放进 `LiquidGlassScaffold` 的 `bar` 插槽，这样才会折射页面。没有背景内容时（放在页面里）是半透明的平面填充。不要自己把它放在底栏或 `LiquidGlassSurface` 的玻璃上；在 `LiquidGlassSurface` 里面时它会自己变成平面。",
    ),
    ("LiquidGlassIconButton", 0): (
        "`LiquidGlassButton` 的圓形版本，放單一圖示，直徑是 `LiquidGlassButtonStyle.height`。請替圖示提供內容說明（content description）。在 `modifier` 指定尺寸可以放大或縮小。",
        "`LiquidGlassButton` 的圆形版本，放单个图标，直径是 `LiquidGlassButtonStyle.height`。请为图标提供内容说明（content description）。在 `modifier` 指定尺寸可以放大或缩小。",
    ),
    ("LiquidGlassSurface", 0): (
        "固定不動的磨砂玻璃面板，給浮起的一小組內容用，例如播放列。觸碰它不會有反應，但觸控也不會傳到後面的頁面。",
        "固定不动的磨砂玻璃面板，给浮起的一小组内容用，例如播放栏。触摸它不会有反应，但触摸也不会传到后面的页面。",
    ),
    ("LiquidGlassSurface", 1): (
        "放進 `LiquidGlassScaffold` 的 `bar` 插槽才會折射頁面；沒有背景內容時是半透明的平面填色。玻璃上不疊玻璃：它裡面的 `LocalLiquidGlassBackdrop` 是 null，所以放在上面的 `LiquidGlassButton` 是平面的。",
        "放进 `LiquidGlassScaffold` 的 `bar` 插槽才会折射页面；没有背景内容时是半透明的平面填充。玻璃上不叠玻璃：它里面的 `LocalLiquidGlassBackdrop` 是 null，所以放在上面的 `LiquidGlassButton` 是平面的。",
    ),
}

# Parameters the KDoc has no @param for.
PARAM_EN = {
    "LiquidGlassSlider.modifier": "Position and width of the slider.",
    "LiquidGlassSwitch.modifier": "Applied to the switch.",
    "LiquidGlassSegmentedControl.modifier": "Position and width of the control. If the width is left open, it is the number of segments times the widest one.",
    "LiquidGlassButton.modifier": "Applied to the button.",
    "LiquidGlassButton.enabled": "false ignores clicks and dims the content; a tinted button shows `style.disabledTint`.",
    "LiquidGlassButton.style": "Every tunable value, see `LiquidGlassButtonStyle`.",
    "LiquidGlassButton.content": "A label, or an icon and a label, laid out in a row. It brings its own colors.",
    "LiquidGlassIconButton.content": "The icon. Give it a content description.",
    "LiquidGlassSurface.modifier": "Applied to the panel.",
    "LiquidGlassSurface.style": "Every tunable value, see `LiquidGlassSurfaceStyle`.",
    "LiquidGlassSurface.content": "What is on the panel. It brings its own padding and colors.",
    "sliderStyle.darkTheme": "Picks the light or the dark values.",
    "switchStyle.darkTheme": "Picks the light or the dark values.",
    "adaptedTo.settings": "What to adjust to, usually `rememberLiquidGlassSystemSettings()`.",
}

_DARK = ("決定 `style` 的預設值；請傳 App 自己的主題，不一定是系統的。", "决定 `style` 的默认值；请传应用自己的主题，不一定是系统的。")
_BACKDROP = ("要折射的內容；預設用 `LiquidGlassScaffold` 提供的，null = 平面填色。", "要折射的内容；默认用 `LiquidGlassScaffold` 提供的，null = 平面填充。")
_THEME = ("選淺色或深色的數值。", "选浅色或深色的数值。")

PARAM_ZH = {
    "LiquidGlassSlider.value": ("目前的值；滑塊一律顯示它，超出 `valueRange` 時限制在範圍內。", "当前的值；滑块总是显示它，超出 `valueRange` 时限制在范围内。"),
    "LiquidGlassSlider.onValueChange": ("傳入使用者要求的值時呼叫；請跟著更新 `value`。如果你維持原值或改成別的值，滑塊顯示你保留的值。", "用户要求某个值时调用；请相应更新 `value`。如果你保持原值或改成别的值，滑块显示你保留的值。"),
    "LiquidGlassSlider.modifier": ("滑桿的位置和寬度。", "滑动条的位置和宽度。"),
    "LiquidGlassSlider.enabled": ("false 時不接受觸控、按鍵和無障礙操作，滑桿變淡。", "false 时不接受触摸、按键和无障碍操作，滑动条变淡。"),
    "LiquidGlassSlider.valueRange": ("軌道兩端代表的值。", "轨道两端代表的值。"),
    "LiquidGlassSlider.steps": ("兩端之間的停靠點數量；0 = 連續。", "两端之间的停靠点数量；0 = 连续。"),
    "LiquidGlassSlider.onValueChangeFinished": ("一次觸控、按鍵或無障礙操作結束時呼叫一次，例如用來儲存數值。被取消的手勢只有在已經改過值時才會呼叫。", "一次触摸、按键或无障碍操作结束时调用一次，例如用来保存数值。被取消的手势只有在已经改过值时才会调用。"),
    "LiquidGlassSlider.neutralValue": ("填色部分的起點；數值可以往兩個方向調整時，把它設在 `valueRange` 裡面。", "填充部分的起点；数值可以往两个方向调整时，把它设在 `valueRange` 内部。"),
    "LiquidGlassSlider.darkTheme": _DARK,
    "LiquidGlassSlider.style": ("所有可調的數值，見 `LiquidGlassSliderStyle`。", "所有可调的数值，见 `LiquidGlassSliderStyle`。"),
    "LiquidGlassSwitch.checked": ("開關是否開啟。值一變，滑塊就跟著移動。", "开关是否打开。值一变，滑块就跟着移动。"),
    "LiquidGlassSwitch.onCheckedChange": ("使用者切換開關時呼叫；請跟著更新 `checked`。大約半秒後還沒變，滑塊會退回去。傳 null 時開關只顯示狀態，本身沒有觸控和語意資訊，用在整列自己是 `toggleable` 的情況。", "用户拨动开关时调用；请相应更新 `checked`。大约半秒后还没变，滑块会退回去。传 null 时开关只显示状态，本身没有触摸和语义信息，用于整行自身是 `toggleable` 的情况。"),
    "LiquidGlassSwitch.modifier": ("套用在開關上。", "应用在开关上。"),
    "LiquidGlassSwitch.enabled": ("false 時開關變淡，不接受觸控。", "false 时开关变淡，不接受触摸。"),
    "LiquidGlassSwitch.darkTheme": _DARK,
    "LiquidGlassSwitch.style": ("所有可調的數值，見 `LiquidGlassSwitchStyle`。", "所有可调的数值，见 `LiquidGlassSwitchStyle`。"),
    "LiquidGlassSegmentedControl.selectedIndex": ("選取中分段的索引，從 0 到 `count` - 1。值一變，膠囊就跟著移動。", "选中分段的索引，从 0 到 `count` - 1。值一变，胶囊就跟着移动。"),
    "LiquidGlassSegmentedControl.onSelectedIndexChange": ("使用者選了另一個分段時呼叫；請跟著更新 `selectedIndex`。大約半秒後還沒改成那一段，膠囊會退回去。App 自己改 `selectedIndex` 時不會呼叫，使用者選已經選取的分段時也不會。", "用户选了另一个分段时调用；请相应更新 `selectedIndex`。大约半秒后还没改成那一段，胶囊会退回去。App 自己改 `selectedIndex` 时不会调用，用户选已经选中的分段时也不会。"),
    "LiquidGlassSegmentedControl.count": ("分段數量，設計上用於 2 到約 5 段。", "分段数量，设计上用于 2 到约 5 段。"),
    "LiquidGlassSegmentedControl.labels": ("每個分段一個文字標籤。", "每个分段一个文字标签。"),
    "LiquidGlassSegmentedControl.modifier": ("控制項的位置和寬度。沒指定寬度時，是最寬分段的寬度乘上分段數。", "控件的位置和宽度。没指定宽度时，是最宽分段的宽度乘以分段数。"),
    "LiquidGlassSegmentedControl.enabled": ("停用的控制項會變淡，不接受觸控和無障礙點擊。", "禁用的控件会变淡，不接受触摸和无障碍点击。"),
    "LiquidGlassSegmentedControl.backdrop": ("浮起式控制項後方的內容；放在頁面裡的控制項傳 null。", "浮起式控件后方的内容；放在页面里的控件传 null。"),
    "LiquidGlassSegmentedControl.darkTheme": _DARK,
    "LiquidGlassSegmentedControl.style": ("所有可調的數值。", "所有可调的数值。"),
    "LiquidGlassSegmentedControl.accentColor": ("透鏡裡看到的標籤顏色（不想變色就傳平常的標籤顏色）。", "透镜里看到的标签颜色（不想变色就传平常的标签颜色）。"),
    "LiquidGlassSegmentedControl.content": ("畫出一個分段的文字或圖示。它本身收不到點擊。", "绘制一个分段的文字或图标。它本身收不到点击。"),
    "LiquidGlassButton.onClick": ("點擊、用鍵盤啟動或由無障礙服務啟動時呼叫。", "点击、用键盘激活或由无障碍服务激活时调用。"),
    "LiquidGlassButton.modifier": ("套用在按鈕上。", "应用在按钮上。"),
    "LiquidGlassButton.enabled": ("false 時不接受點擊，內容變淡；有色調的按鈕改用 `style.disabledTint`。", "false 时不接受点击，内容变淡；有色调的按钮改用 `style.disabledTint`。"),
    "LiquidGlassButton.backdrop": _BACKDROP,
    "LiquidGlassButton.darkTheme": _DARK,
    "LiquidGlassButton.style": ("所有可調的數值，見 `LiquidGlassButtonStyle`。", "所有可调的数值，见 `LiquidGlassButtonStyle`。"),
    "LiquidGlassButton.tint": ("替玻璃上色，用在唯一的主要動作；不指定就是透明玻璃。", "给玻璃上色，用于唯一的主要操作；不指定就是透明玻璃。"),
    "LiquidGlassButton.content": ("文字，或圖示加文字，橫向排列。顏色由內容自己決定。", "文字，或图标加文字，横向排列。颜色由内容自己决定。"),
    "LiquidGlassIconButton.content": ("圖示。請提供內容說明（content description）。", "图标。请提供内容说明（content description）。"),
    "LiquidGlassSurface.modifier": ("套用在面板上。", "应用在面板上。"),
    "LiquidGlassSurface.backdrop": _BACKDROP,
    "LiquidGlassSurface.darkTheme": _DARK,
    "LiquidGlassSurface.style": ("所有可調的數值，見 `LiquidGlassSurfaceStyle`。", "所有可调的数值，见 `LiquidGlassSurfaceStyle`。"),
    "LiquidGlassSurface.content": ("面板上的內容。內距和顏色由內容自己決定。", "面板上的内容。内边距和颜色由内容自己决定。"),
    "sliderStyle.darkTheme": _THEME,
    "sliderStyle.accentColor": ("軌道的填色部分和焦點環的顏色。", "轨道的填充部分和焦点环的颜色。"),
    "switchStyle.darkTheme": _THEME,
    "switchStyle.accentColor": ("開啟時的軌道和焦點環的顏色。預設值和關閉時的軌道一樣，與白色滑塊的對比至少 3:1。", "打开时的轨道和焦点环的颜色。默认值和关闭时的轨道一样，与白色滑块的对比至少 3:1。"),
    "adaptedTo.settings": ("要依據的設定，通常是 `rememberLiquidGlassSystemSettings()`。", "要依据的设置，通常是 `rememberLiquidGlassSystemSettings()`。"),
}

# Fields of the classes that are not shared with the tab bar: "Class.field" -> Chinese.
FIELD_ZH = {
    "LiquidGlassSliderStyle.metrics": ("軌道、滑塊、刻度點和陰影的尺寸。", "轨道、滑块、刻度点和阴影的尺寸。"),
    "LiquidGlassSliderStyle.lens": ("浮起的滑塊。`contentScale` 是透鏡裡看到的軌道大小（大於 1 是放大），Android 13 以上才有作用；沒有用到 `tabLiftScale`。", "浮起的滑块。`contentScale` 是透镜里看到的轨道大小（大于 1 是放大），Android 13 以上才有作用；没有用到 `tabLiftScale`。"),
    "LiquidGlassSliderStyle.colors": ("依主題而定的顏色。", "按主题决定的颜色。"),
    "LiquidGlassSliderStyle.motion": ("動畫時間：`tapSlide` 是滑向點擊位置的移動，`rubberBand` 是軌道彈回原位；浮起、放手、速度和果凍相關的值和底欄的作用相同。", "动画时间：`tapSlide` 是滑向点击位置的移动，`rubberBand` 是轨道弹回原位；浮起、放手、速度和果冻相关的值和底栏的作用相同。"),
    "LiquidGlassSliderStyle.edge": ("浮起透鏡邊緣上的線；在素色背景上有助於看出透鏡。", "浮起透镜边缘上的线；在纯色背景上有助于看出透镜。"),
    "LiquidGlassSliderMetrics.trackHeight": ("膠囊軌道的高度。", "胶囊轨道的高度。"),
    "LiquidGlassSliderMetrics.thumbWidth": ("靜止時滑塊的寬度。浮起的透鏡是它乘上 `lens.liftScaleX`。", "静止时滑块的宽度。浮起的透镜是它乘以 `lens.liftScaleX`。"),
    "LiquidGlassSliderMetrics.thumbHeight": ("靜止時滑塊的高度。浮起的透鏡是它乘上 `lens.liftScaleY`。", "静止时滑块的高度。浮起的透镜是它乘以 `lens.liftScaleY`。"),
    "LiquidGlassSliderMetrics.tickSize": ("`steps` 大於 0 時畫出的刻度點直徑（0 = 不畫）。停靠點的間距小於直徑的兩倍時不畫。", "`steps` 大于 0 时画出的刻度点直径（0 = 不画）。停靠点的间距小于直径的两倍时不画。"),
    "LiquidGlassSliderMetrics.maxRubberBand": ("手指拖過端點時，軌道那一端最多被拉出多遠。軌道兩端內縮這麼多。", "手指拖过端点时，轨道那一端最多被拉出多远。轨道两端内缩这么多。"),
    "LiquidGlassSliderMetrics.focusRingWidth": ("滑桿有鍵盤焦點時，滑塊內側焦點環的寬度（0 = 不畫）。", "滑动条有键盘焦点时，滑块内侧焦点环的宽度（0 = 不画）。"),
    "LiquidGlassSliderMetrics.restingShadowRadius": ("靜止滑塊下方陰影的模糊半徑。", "静止滑块下方阴影的模糊半径。"),
    "LiquidGlassSliderMetrics.restingShadowOffsetY": ("靜止陰影往下的位移。", "静止阴影向下的偏移。"),
    "LiquidGlassSliderMetrics.liftedShadowRadius": ("浮起透鏡下方陰影的模糊半徑。", "浮起透镜下方阴影的模糊半径。"),
    "LiquidGlassSliderMetrics.liftedShadowOffsetY": ("浮起陰影往下的位移。", "浮起阴影向下的偏移。"),
    "LiquidGlassSliderColors.accentColor": ("軌道的填色部分和焦點環。", "轨道的填充部分和焦点环。"),
    "LiquidGlassSliderColors.trackColor": ("軌道沒填色的部分。", "轨道未填充的部分。"),
    "LiquidGlassSliderColors.thumbColor": ("靜止時的滑塊。", "静止时的滑块。"),
    "LiquidGlassSliderColors.tickColor": ("沒填色部分上的刻度點。", "未填充部分上的刻度点。"),
    "LiquidGlassSliderColors.accentTickColor": ("填色部分上的刻度點。", "填充部分上的刻度点。"),
    "LiquidGlassSliderColors.restingShadowColor": ("靜止滑塊下方的陰影；它的透明度就是強度。", "静止滑块下方的阴影；它的透明度就是强度。"),
    "LiquidGlassSliderColors.liftedShadowColor": ("浮起透鏡下方的陰影；它的透明度就是強度。", "浮起透镜下方的阴影；它的透明度就是强度。"),
    "LiquidGlassSliderColors.disabledThumbColor": ("滑桿停用時的滑塊。請用不透明的顏色：軌道在滑塊底下是連續的。", "滑动条禁用时的滑块。请用不透明的颜色：轨道在滑块下面是连续的。"),
    "LiquidGlassSliderColors.disabledAlpha": ("滑桿停用時軌道和陰影的不透明度。", "滑动条禁用时轨道和阴影的不透明度。"),
    "LiquidGlassSwitchStyle.uncheckedTrackColor": ("關閉時軌道的顏色。依滑塊位置和 `checkedTrackColor` 混合。", "关闭时轨道的颜色。按滑块位置和 `checkedTrackColor` 混合。"),
    "LiquidGlassSwitchStyle.checkedTrackColor": ("開啟時軌道的顏色，也就是你的強調色。", "打开时轨道的颜色，也就是你的强调色。"),
    "LiquidGlassSwitchStyle.focusRingColor": ("開關有鍵盤焦點時，軌道外圈焦點環的顏色。", "开关有键盘焦点时，轨道外圈焦点环的颜色。"),
    "LiquidGlassSwitchStyle.thumbColor": ("實心滑塊的顏色。", "实心滑块的颜色。"),
    "LiquidGlassSwitchStyle.trackWidth": ("軌道的寬度。", "轨道的宽度。"),
    "LiquidGlassSwitchStyle.trackHeight": ("軌道的高度。觸控範圍的高度不會低於 48 dp。", "轨道的高度。触摸范围的高度不会低于 48 dp。"),
    "LiquidGlassSwitchStyle.thumbWidth": ("靜止滑塊的寬度。移動距離是軌道寬度減掉它，再減掉兩側的間隙。", "静止滑块的宽度。移动距离是轨道宽度减去它，再减去两侧的间隙。"),
    "LiquidGlassSwitchStyle.thumbHeight": ("靜止滑塊的高度。軌道比它高出部分的一半，就是它周圍的間隙。", "静止滑块的高度。轨道比它高出部分的一半，就是它周围的间隙。"),
    "LiquidGlassSwitchStyle.shadowRadius": ("靜止滑塊下方陰影的模糊半徑。", "静止滑块下方阴影的模糊半径。"),
    "LiquidGlassSwitchStyle.shadowOffsetY": ("該陰影往下的位移。", "该阴影向下的偏移。"),
    "LiquidGlassSwitchStyle.shadowAlpha": ("該陰影的不透明度（0 = 關閉）。", "该阴影的不透明度（0 = 关闭）。"),
    "LiquidGlassSwitchStyle.liftedShadowRadius": ("浮起透鏡下方陰影的模糊半徑。", "浮起透镜下方阴影的模糊半径。"),
    "LiquidGlassSwitchStyle.liftedShadowOffsetY": ("浮起透鏡陰影往下的位移。", "浮起透镜阴影向下的偏移。"),
    "LiquidGlassSwitchStyle.liftedShadowAlpha": ("浮起透鏡陰影的不透明度（0 = 關閉）。", "浮起透镜阴影的不透明度（0 = 关闭）。"),
    "LiquidGlassSwitchStyle.liftedThumbAlpha": ("浮起的透鏡上保留多少 `thumbColor`（0 = 透明玻璃）。", "浮起的透镜上保留多少 `thumbColor`（0 = 透明玻璃）。"),
    "LiquidGlassSwitchStyle.unrefractedThumbAlpha": ("沒有透鏡著色器時（Android 13 之前）的同一個值：浮起的滑塊是半透明的，但不會折射。", "没有透镜着色器时（Android 13 之前）的同一个值：浮起的滑块是半透明的，但不会折射。"),
    "LiquidGlassSwitchStyle.disabledAlpha": ("停用時軌道和陰影的不透明度。", "禁用时轨道和阴影的不透明度。"),
    "LiquidGlassSwitchStyle.disabledThumbAlpha": ("停用時滑塊的不透明度。要比軌道高，在淺色軌道上才看得見。", "禁用时滑块的不透明度。要比轨道高，在浅色轨道上才看得见。"),
    "LiquidGlassSwitchStyle.focusRingWidth": ("鍵盤焦點環的寬度。", "键盘焦点环的宽度。"),
    "LiquidGlassSwitchStyle.lens": ("浮起的滑塊。透鏡比軌道高，所以邊緣要彎折得夠遠，才能把軌道的顏色帶到透鏡邊緣：`rimRefraction` 或 `contentScale` 太小時，軌道上下會露出頁面。這裡沒有用到 `tabLiftScale`。`contentScale` 決定透鏡裡看到的軌道大小，而且只有在透鏡著色器能遮住它和外面軌道的落差時才生效。", "浮起的滑块。透镜比轨道高，所以边缘要弯折得够远，才能把轨道的颜色带到透镜边缘：`rimRefraction` 或 `contentScale` 太小时，轨道上下会露出页面。这里没有用到 `tabLiftScale`。`contentScale` 决定透镜里看到的轨道大小，而且只有在透镜着色器能遮住它和外面轨道的落差时才生效。"),
    "LiquidGlassSwitchStyle.motion": ("時間和拉伸。點擊或 App 改值時用 `tapSlide` 移動滑塊；沒有用到 `rubberBand`。", "时间和拉伸。点击或 App 改值时用 `tapSlide` 移动滑块；没有用到 `rubberBand`。"),
    "LiquidGlassSwitchStyle.edge": ("浮起透鏡邊緣上的線，讓它在素色背景上也看得見。", "浮起透镜边缘上的线，让它在纯色背景上也看得见。"),
    "LiquidGlassSegmentedControlStyle.trackColor": ("控制項放在頁面裡時軌道的填色。", "控件放在页面里时轨道的填充色。"),
    "LiquidGlassSegmentedControlStyle.thumbColor": ("控制項放在頁面裡時，選取分段上的實心膠囊。", "控件放在页面里时，选中分段上的实心胶囊。"),
    "LiquidGlassSegmentedControlStyle.thumbShadowColor": ("該膠囊下方的陰影；設成透明就沒有陰影。", "该胶囊下方的阴影；设成透明就没有阴影。"),
    "LiquidGlassSegmentedControlStyle.labelColor": ("控制項 `labels` 版本的文字顏色。自訂的 `content` 自己決定顏色。", "控件 `labels` 版本的文字颜色。自定义的 `content` 自己决定颜色。"),
    "LiquidGlassSegmentedControlStyle.glassColors": ("浮起式控制項（有背景內容時）用的：玻璃表面、靜止膠囊、按住時的柔光和透鏡裡的畫面。", "浮起式控件（有背景内容时）用的：玻璃表面、静止胶囊、按住时的柔光和透镜里的画面。"),
    "LiquidGlassSegmentedControlStyle.trackHeight": ("畫出來的軌道高度。觸控範圍的高度不會低於 48 dp。", "画出来的轨道高度。触摸范围的高度不会低于 48 dp。"),
    "LiquidGlassSegmentedControlStyle.thumbInset": ("靜止膠囊和軌道邊緣之間的間隙。", "静止胶囊和轨道边缘之间的间隙。"),
    "LiquidGlassSegmentedControlStyle.labelPadding": ("每個標籤左右兩側的留白。沒指定寬度時，控制項的寬度由它決定。", "每个标签左右两侧的留白。没指定宽度时，控件的宽度由它决定。"),
    "LiquidGlassSegmentedControlStyle.labelSize": ("`labels` 版本的文字大小。", "`labels` 版本的文字大小。"),
    "LiquidGlassSegmentedControlStyle.thumbShadowRadius": ("靜止膠囊陰影的模糊半徑。比膠囊周圍的空間大很多時，超出的部分會被裁掉。", "静止胶囊阴影的模糊半径。比胶囊周围的空间大很多时，超出的部分会被裁掉。"),
    "LiquidGlassSegmentedControlStyle.thumbShadowOffsetY": ("該陰影往膠囊下方的位移。", "该阴影向胶囊下方的偏移。"),
    "LiquidGlassSegmentedControlStyle.maxLensOverhang": ("浮起的透鏡最多可以超出軌道端點多遠。", "浮起的透镜最多可以超出轨道端点多远。"),
    "LiquidGlassSegmentedControlStyle.disabledAlpha": ("停用時膠囊和標籤（以及頁面內軌道）的不透明度。", "禁用时胶囊和标签（以及页面内轨道）的不透明度。"),
    "LiquidGlassSegmentedControlStyle.panel": ("浮起式控制項的磨砂軌道。", "浮起式控件的磨砂轨道。"),
    "LiquidGlassSegmentedControlStyle.lens": ("浮起的膠囊。", "浮起的胶囊。"),
    "LiquidGlassSegmentedControlStyle.motion": ("膠囊的彈簧和果凍變形。這裡沒有用到 `rubberBand`。", "胶囊的弹簧和果冻变形。这里没有用到 `rubberBand`。"),
    "LiquidGlassSegmentedControlStyle.edge": ("透鏡和浮起式軌道邊緣上的線。", "透镜和浮起式轨道边缘上的线。"),
    "LiquidGlassButtonStyle.height": ("按鈕的高度，也是圓形按鈕的直徑。小於 48 dp 時，觸控範圍仍是 48 dp。", "按钮的高度，也是圆形按钮的直径。小于 48 dp 时，触摸范围仍是 48 dp。"),
    "LiquidGlassButtonStyle.horizontalPadding": ("膠囊按鈕兩端和內容之間的留白。", "胶囊按钮两端和内容之间的留白。"),
    "LiquidGlassButtonStyle.contentSpacing": ("內容各項目之間的間距，例如圖示和文字。", "内容各项目之间的间距，例如图标和文字。"),
    "LiquidGlassButtonStyle.panel": ("蓋在頁面上的磨砂玻璃。", "盖在页面上的磨砂玻璃。"),
    "LiquidGlassButtonStyle.edge": ("邊緣上的線。預設關閉。", "边缘上的线。默认关闭。"),
    "LiquidGlassButtonStyle.glassColor": ("玻璃表面的顏色（含透明度）；alpha 越低，透出越多頁面，上面的字也越難讀。", "玻璃表面的颜色（含透明度）；alpha 越低，透出越多页面，上面的字也越难读。"),
    "LiquidGlassButtonStyle.flatColor": ("沒有背景內容時（也就是放在頁面裡的按鈕）代替玻璃的填色。", "没有背景内容时（也就是放在页面里的按钮）代替玻璃的填充色。"),
    "LiquidGlassButtonStyle.tintAlpha": ("玻璃上色調的不透明度；越低越看得到後面的內容。", "玻璃上色调的不透明度；越低越看得到后面的内容。"),
    "LiquidGlassButtonStyle.glowColor": ("從手指位置散開的光的顏色（含透明度）。", "从手指位置散开的光的颜色（含透明度）。"),
    "LiquidGlassButtonStyle.tintGlowColor": ("有色調按鈕上的同一個值：比較淡，光在白色文字下方時文字仍讀得到。", "有色调按钮上的同一个值：比较淡，光在白色文字下方时文字仍读得到。"),
    "LiquidGlassButtonStyle.pressShade": ("按住時蓋在整個按鈕上的顏色（含透明度），讓光在淺色玻璃上也看得出來。", "按住时盖在整个按钮上的颜色（含透明度），让光在浅色玻璃上也看得出来。"),
    "LiquidGlassButtonStyle.glowRadius": ("光散開之後能到多遠。", "光散开之后能到多远。"),
    "LiquidGlassButtonStyle.pressGrow": ("按住時按鈕較長的那一邊變長多少；整個按鈕等比放大。", "按住时按钮较长的那一边变长多少；整个按钮等比放大。"),
    "LiquidGlassButtonStyle.maxLean": ("按鈕朝拖曳中的手指最多偏移多遠（0 = 不動）。", "按钮朝拖动中的手指最多偏移多远（0 = 不动）。"),
    "LiquidGlassButtonStyle.disabledAlpha": ("停用按鈕內容的不透明度。有色調的按鈕淡得比較少（這個值的 1.6 倍），以保持可讀。", "禁用按钮内容的不透明度。有色调的按钮淡得比较少（这个值的 1.6 倍），以保持可读。"),
    "LiquidGlassButtonStyle.disabledTint": ("停用的有色調按鈕改用這個顏色（含透明度），不用它原本的色調。", "禁用的有色调按钮改用这个颜色（含透明度），不用它原本的色调。"),
    "LiquidGlassButtonStyle.focusColor": ("按鈕有鍵盤焦點時焦點環的顏色。", "按钮有键盘焦点时焦点环的颜色。"),
    "LiquidGlassButtonStyle.motion": ("按鈕用到的彈簧：`liftX` 放大、`releaseScale` 縮回、`follow` 偏向手指、`rubberBand` 彈回原位。", "按钮用到的弹簧：`liftX` 放大、`releaseScale` 缩回、`follow` 偏向手指、`rubberBand` 弹回原位。"),
    "LiquidGlassSurfaceStyle.cornerRadius": ("圓角矩形的圓角半徑；`Dp.Unspecified` = 膠囊形。", "圆角矩形的圆角半径；`Dp.Unspecified` = 胶囊形。"),
    "LiquidGlassSurfaceStyle.panel": ("蓋在頁面上的磨砂玻璃。", "盖在页面上的磨砂玻璃。"),
    "LiquidGlassSurfaceStyle.edge": ("邊緣上的線。預設關閉。", "边缘上的线。默认关闭。"),
    "LiquidGlassSurfaceStyle.glassColor": ("玻璃表面的顏色（含透明度）；alpha 越低，透出越多頁面，上面的字也越難讀。", "玻璃表面的颜色（含透明度）；alpha 越低，透出越多页面，上面的字也越难读。"),
    "LiquidGlassSurfaceStyle.flatColor": ("沒有背景內容時代替玻璃的填色。", "没有背景内容时代替玻璃的填充色。"),
    "LiquidGlassSystemSettings.contrast": ("系統要求提高多少對比度，0 到 1：顏色對比度（Android 14 起）、高對比文字（Android 16 起）。", "系统要求提高多少对比度，0 到 1：颜色对比度（Android 14 起）、高对比度文字（Android 16 起）。"),
    "LiquidGlassSystemSettings.removeAnimations": ("系統已關閉動畫。", "系统已关闭动画。"),
}

# A few sentences of the shared KDoc are about the tab bar and are wrong elsewhere. Each entry names the words that
# make them so: once those are gone from the KDoc, the script stops and the entry has to go.
_TRACK = (
    "shrunk about",
    "Size of the track as seen inside the lens, relative to outside, scaled about the lens center (above 1 = magnified).",
    "透鏡裡看到的軌道相對於透鏡外的大小，以透鏡中心縮放（大於 1 = 放大）。",
    "透镜里看到的轨道相对于透镜外的大小，以透镜中心缩放（大于 1 = 放大）。",
)
_RIM = ("bar's own panel", "How far inward the outermost rim pixel samples.", "最外圈像素往內取樣多深。", "最外圈像素向内取样多深。")
REWORD = {
    ("LiquidGlassSliderStyle", "lens.contentScale"): _TRACK,
    ("LiquidGlassSwitchStyle", "lens.contentScale"): _TRACK,
    ("LiquidGlassSliderStyle", "lens.rimRefraction"): _RIM,
    ("LiquidGlassSwitchStyle", "lens.rimRefraction"): _RIM,
    ("LiquidGlassSegmentedControlStyle", "lens.rimRefraction"): _RIM,
    ("LiquidGlassSegmentedControlStyle", "lens.tabLiftScale"): (
        "about 1.15x",
        "Size of the segment labels as seen inside the lens, relative to outside. What you actually see is this times `contentScale`.",
        "透鏡裡的分段標籤相對於外面的倍率；實際看到的是這個值乘上 `contentScale`。",
        "透镜里的分段标签相对于外面的倍率；实际看到的是这个值乘以 `contentScale`。",
    ),
    ("LiquidGlassSliderStyle", "motion.follow"): (
        "following the finger",
        "The thumb is drawn at `value`, not moved by this spring. The spring measures its speed for the jelly stretch and times the release.",
        "滑塊直接畫在 `value` 的位置，不靠這個彈簧移動。這個彈簧用來量測滑塊速度（供果凍拉伸使用），並決定放手動畫何時開始。",
        "滑块直接画在 `value` 的位置，不靠这个弹簧移动。这个弹簧用来测量滑块速度（供果冻拉伸使用），并决定放手动画何时开始。",
    ),
    ("LiquidGlassButtonStyle", "motion.follow"): (
        "pill following", "The button leaning toward the dragged finger.", "按鈕偏向拖曳中手指的彈簧。", "按钮偏向拖动中手指的弹簧。",
    ),
    ("LiquidGlassButtonStyle", "motion.liftX"): (
        "lens growing", "The button growing when pressed.", "按下時按鈕放大的彈簧。", "按下时按钮放大的弹簧。",
    ),
    ("LiquidGlassButtonStyle", "motion.releaseScale"): (
        "resting pill", "The button shrinking back on release.", "放手時按鈕縮回的彈簧。", "放手时按钮缩回的弹簧。",
    ),
    ("LiquidGlassButtonStyle", "motion.rubberBand"): (
        "past an end", "The button springing back upright after leaning.", "偏移之後彈回原位的彈簧。", "偏移之后弹回原位的弹簧。",
    ),
}

# The summary of adaptedTo is the KDoc with one phrase corrected: the dark theme's resting pill is white, so it gets
# lighter, not darker. Once the KDoc is fixed the replacement does nothing.
ADAPTED_FIX = ("the pill darker and the edge stronger", "the resting pill stronger and the edge lines stronger")
ADAPTED_ZH = (
    "依 `settings` 調整後的這個樣式；設定沒有任何要求時保持原樣：要求更高對比時玻璃更不透明、靜止藥丸更明顯、邊緣線更明顯；動畫關閉時沒有果凍拉伸，也沒有橡皮筋效果。這是給底欄用的；其他控制項的樣式目前沒有這個函式。",
    "按 `settings` 调整后的这个样式；设置没有任何要求时保持原样：要求更高对比度时玻璃更不透明、静止胶囊更明显、边缘线更明显；动画关闭时没有果冻拉伸，也没有橡皮筋效果。这是给底栏用的；其他控件的样式目前没有这个函数。",
)

SYSTEM_ZH = {
    "intro": (
        "系統的無障礙設定對玻璃的要求。Android 沒有公開的「降低透明度」設定；如果你的 App 自己有這個開關，把 `contrast` 設成 1。",
        "系统的无障碍设置对玻璃的要求。Android 没有公开的“降低透明度”设置；如果你的应用自己有这个开关，把 `contrast` 设为 1。",
    ),
    "remember": (
        "這台裝置的 `LiquidGlassSystemSettings`，設定改變時跟著更新。",
        "这台设备的 `LiquidGlassSystemSettings`，设置变化时随之更新。",
    ),
}

# Group of a style -> what it sets, for the overview in the READMEs. A style's own name stands for its plain fields.
GROUP_SHORT = {
    "metrics": ("sizes and spacing", "尺寸和間距", "尺寸和间距"),
    "panel": ("blur, rim refraction and saturation of the frosted glass", "磨砂玻璃的模糊、邊緣折射、飽和度", "磨砂玻璃的模糊、边缘折射、饱和度"),
    "lens": ("size of the lens, refraction, color fringe, inner shadow", "透鏡大小、折射、彩色邊、內陰影", "透镜大小、折射、彩色边、内阴影"),
    "colors": ("colors and opacity", "顏色和不透明度", "颜色和不透明度"),
    "glassColors": ("colors and opacity while floating", "浮起時的顏色和不透明度", "浮起时的颜色和不透明度"),
    "motion": ("speed and bounce, jelly stretch", "速度和回彈、果凍變形", "速度和回弹、果冻变形"),
    "motion without jelly": ("speed and bounce", "速度和回彈", "速度和回弹"),
    "edge": ("dark outline, light band", "深色外線、亮邊", "深色外线、亮边"),
    "legibility": ("contrast between the labels and the glass", "標籤和玻璃之間的對比", "标签和玻璃之间的对比"),
    "LiquidGlassSwitchStyle": ("size and color of the track and thumb, shadows, disabled look", "軌道和滑塊的大小與顏色、陰影、停用時的樣子", "轨道和滑块的大小与颜色、阴影、禁用时的样子"),
    "LiquidGlassSegmentedControlStyle": ("track, capsule and labels: size, color, shadow", "軌道、膠囊和標籤的大小、顏色、陰影", "轨道、胶囊和标签的大小、颜色、阴影"),
    "LiquidGlassButtonStyle": ("size, glass and tint, glow under the finger, disabled look", "大小、玻璃和著色、手指下的光、停用時的樣子", "大小、玻璃和着色、手指下的光、禁用时的样子"),
    "LiquidGlassSurfaceStyle": ("corner radius, color of the glass", "圓角、玻璃的顏色", "圆角、玻璃的颜色"),
}

# Page text of docs/CONTROLS*.md, of the system settings section and of the READMEs: key -> (en, zh-TW, zh-CN).
PAGE = {
    "title": ("# Parameter reference: other components", "# 參數總表：其他元件", "# 参数总表：其他组件"),
    "intro": (
        "Everything you can adjust in the slider, switch, segmented control, buttons and glass surface, generated from the source code. The tab bar is in [PARAMETERS.md](PARAMETERS.md).",
        "滑桿、開關、分段控制項、按鈕和玻璃面板所有可以調整的東西，由程式碼自動產生。底欄在 [PARAMETERS.zh-TW.md](PARAMETERS.zh-TW.md)。",
        "滑动条、开关、分段控件、按钮和玻璃面板所有可以调整的东西，由代码自动生成。底栏在 [PARAMETERS.zh-CN.md](PARAMETERS.zh-CN.md)。",
    ),
    "langline": (
        "Language: English · [繁體中文](CONTROLS.zh-TW.md) · [简体中文](CONTROLS.zh-CN.md)",
        "語言：[English](CONTROLS.md) · 繁體中文 · [简体中文](CONTROLS.zh-CN.md)",
        "语言：[English](CONTROLS.md) · [繁體中文](CONTROLS.zh-TW.md) · 简体中文",
    ),
    "reading": (
        "The tables show the values `LiquidGlassDefaults` gives each component. `lens`, `motion`, `panel`, `edge` and `glassColors` are the classes the tab bar uses too, so most of their descriptions are worded for it: read \"bar\" as the component's glass or track, \"pill\" as its thumb or capsule and \"tab\" as the choice it moves to. Change a group with `copy`, as in `style.lens.copy(...)`: a `lens`, `motion`, `panel` or `edge` built from scratch has the library's defaults, not the component's. Every spring is `SpringConfig(dampingRatio, stiffness)`: higher stiffness is faster, a damping ratio below 1 overshoots.",
        "表格裡是 `LiquidGlassDefaults` 給各元件的值。`lens`、`motion`、`panel`、`edge` 和 `glassColors` 用的類別底欄也在用，所以大部分說明是照底欄寫的：「底欄」讀成該元件的玻璃或軌道，「藥丸」讀成它的滑塊或膠囊，「分頁」讀成它移過去的選項。改某一組時請用 `copy`，例如 `style.lens.copy(...)`：自己從頭建的 `lens`、`motion`、`panel` 或 `edge`，拿到的是函式庫的預設值，不是這個元件的值。每個彈簧都是 `SpringConfig(dampingRatio, stiffness)`：剛性越高越快，阻尼比小於 1 會過衝。",
        "表格里是 `LiquidGlassDefaults` 给各组件的值。`lens`、`motion`、`panel`、`edge` 和 `glassColors` 用的类底栏也在用，所以大部分说明是按底栏写的：“底栏”读作该组件的玻璃或轨道，“胶囊”读作它的滑块或胶囊，“标签”读作它移过去的选项。改某一组时请用 `copy`，例如 `style.lens.copy(...)`：自己从头建的 `lens`、`motion`、`panel` 或 `edge`，拿到的是库的默认值，不是这个组件的值。每个弹簧都是 `SpringConfig(dampingRatio, stiffness)`：刚度越高越快，阻尼比小于 1 会过冲。",
    ),
    "params": ("Parameters", "參數", "参数"),
    "params_of": ("Parameters of `%s`", "`%s` 的參數", "`%s` 的参数"),
    "params_content": ("Parameters: your own content", "參數：自訂內容", "参数：自定义内容"),
    "params_labels": ("Parameters: text labels", "參數：文字標籤", "参数：文字标签"),
    "head_params": (("Parameter", "Type", "Default", "What it does"), ("參數", "型別", "預設值", "作用"), ("参数", "类型", "默认值", "作用")),
    "head_params_themed": (
        ("Parameter", "Type", "Light", "Dark", "What it does"),
        ("參數", "型別", "淺色", "深色", "作用"),
        ("参数", "类型", "浅色", "深色", "作用"),
    ),
    "default_style": (
        "`LiquidGlassDefaults.%s(darkTheme)` returns the default style.",
        "`LiquidGlassDefaults.%s(darkTheme)` 回傳預設樣式。",
        "`LiquidGlassDefaults.%s(darkTheme)` 返回默认样式。",
    ),
    "no_effect": ("No effect on this component: %s.", "對這個元件沒有作用：%s。", "对这个组件没有作用：%s。"),
    "opaque": (" (%(alpha)s below API %(api)s)", "（API %(api)s 以下為 %(alpha)s）", "（API %(api)s 以下为 %(alpha)s）"),
    "opaque_note": (
        "In the default colors (here and in `clearStyle`), `panelColor` gets %(alpha)s opacity below API %(api)s, where nothing can be blurred. A color you set yourself does not get this.",
        "API %(api)s 以下無法模糊，所以預設配色（這裡和 `clearStyle` 都一樣）的 `panelColor` 不透明度改為 %(alpha)s。自己設定的顏色不套用這一點。",
        "API %(api)s 以下无法模糊，所以默认配色（这里和 `clearStyle` 都一样）的 `panelColor` 不透明度改为 %(alpha)s。自己设置的颜色不套用这一点。",
    ),
    "class": ("Class: `%s`.", "類別是 `%s`。", "类是 `%s`。"),
    "colors_from": (
        "`LiquidGlassDefaults.%s(darkTheme)` returns these colors. `%s` itself has no defaults, so start from that function and use `copy`.",
        "`LiquidGlassDefaults.%s(darkTheme)` 回傳這組顏色。`%s` 本身沒有預設值，請從這個函式開始，用 `copy` 改。",
        "`LiquidGlassDefaults.%s(darkTheme)` 返回这组颜色。`%s` 本身没有默认值，请从这个函数开始，用 `copy` 改。",
    ),
    "others": (
        "The other components are in [CONTROLS.md](CONTROLS.md). [System settings](#system-settings) are at the end of this page.",
        "其他元件在 [CONTROLS.zh-TW.md](CONTROLS.zh-TW.md)。[系統設定](#系統設定)在本頁最後。",
        "其他组件在 [CONTROLS.zh-CN.md](CONTROLS.zh-CN.md)。[系统设置](#系统设置)在本页最后。",
    ),
    "overview": ("What you can adjust", "可以調整哪些", "可以调整哪些"),
    "overview_intro": (
        "Call parameters are what you pass to the composable. Style fields are the look and the motion: take the default style and change it with `copy`. Fields that have no effect on a component are not counted. The tables for the tab bar come first, then the other components, then the system settings.",
        "呼叫參數是寫在 composable 上的；樣式欄位管外觀和動畫，從預設樣式用 `copy` 改。對該元件沒有作用的欄位不計入。下面先是底欄的表格，接著是其他元件，最後是系統設定。",
        "调用参数是写在 composable 上的；样式字段管外观和动画，从默认样式用 `copy` 改。对该组件没有作用的字段不计入。下面先是底栏的表格，接着是其他组件，最后是系统设置。",
    ),
    "overview_head": (
        ("Component", "Settings", "What the style sets"),
        ("元件", "設定", "樣式管哪些"),
        ("组件", "设置", "样式管哪些"),
    ),
    "or": ("%d, or %d with `labels`", "%d 個；用 `labels` 時 %d 個", "%d 个；用 `labels` 时 %d 个"),
    "call": ("call: %s", "呼叫參數 %s", "调用参数 %s"),
    "fields": ("style: %d fields", "樣式欄位 %d 個", "样式字段 %d 个"),
    "count": ("%d", "%d 個", "%d 个"),
    "no_style": ("It has no style.", "沒有樣式。", "没有样式。"),
    "others_title": ("Tables for the other components", "其他元件的參數表", "其他组件的参数表"),
    "others_open": (
        "Click a name to open its tables.",
        "點元件名稱就會展開它的表格。",
        "点组件名称就会展开它的表格。",
    ),
    "others_summary": ("%s: %s call parameters, %d style fields", "%s：呼叫參數 %s，樣式欄位 %d 個", "%s：调用参数 %s，样式字段 %d 个"),
    "system": ("System settings", "系統設定", "系统设置"),
    "system_scope": (
        "Nothing changes until you pass the settings to `adaptedTo`.",
        "要把設定傳給 `adaptedTo` 才會有變化。",
        "要把设置传给 `adaptedTo` 才会有变化。",
    ),
}

def field_refs(doc):
    """[LiquidGlassLens.liftScaleX] -> `lens.liftScaleX`, the way the field is written in code."""
    for cname, key, _ in GROUPS:
        doc = doc.replace("[%s." % cname, "[%s." % key)
    return re.sub(r"\[([\w.]+)\]", r"`\1`", doc)


# ---------------------------------------------------------------------------------------------------------------------
# Reading the Kotlin sources. This covers the small subset of Kotlin that declarations and style defaults are written
# in; anything else stops the script instead of being guessed at.


def fail(message):
    sys.exit("gen_params: " + message)


def need(condition, message):
    if not condition:
        fail(message)


SOURCES = {n: open(os.path.join(PKG, n), encoding="utf-8").read() for n in sorted(os.listdir(PKG)) if n.endswith(".kt")}

# Comments and strings are matched whole, so that brackets and commas inside them do not count.
TOKEN = re.compile(
    r'(?P<skip>\s+|//[^\n]*|/\*.*?\*/)|(?P<tok>"(?:\\.|[^"\\])*"|0x[0-9A-Fa-f]+|\d+(?:\.\d+)?f?|\w+|->|\.\.|.)', re.S
)


def code_only(text):
    """The text without comments, on one line."""
    return " ".join("".join(m.group(0) if m.group("tok") else " " for m in TOKEN.finditer(text)).split())


def split_list(text, open_at):
    """The top-level items between the bracket at open_at and its partner, each with the comments before it."""
    depth, start, items = 0, open_at + 1, []
    for m in TOKEN.finditer(text, open_at):
        tok = m.group("tok")
        if tok in ("(", "[", "{", "<"):
            depth += 1
        elif tok in (")", "]", "}", ">"):
            depth -= 1
            if depth == 0:
                return [s for s in items + [text[start:m.start()]] if s.strip()]
        elif tok == "," and depth == 1:
            items.append(text[start:m.start()])
            start = m.end()
    fail("unbalanced brackets after: " + text[open_at:open_at + 60])


def kdoc(text):
    """([paragraphs], {parameter: description}) of the last KDoc comment in text."""
    found = re.findall(r"/\*\*.*?\*/", text, re.S)
    if not found:
        return [], {}
    paragraphs, params, lines, current, tagged = [], {}, [], None, False
    for line in found[-1][3:-2].split("\n") + [""]:
        line = re.sub(r"^\s*\*? ?", "", line).strip()
        tag = re.match(r"@(\w+)\s*(\w*)\s*(.*)", line)
        if tag or not line:
            if lines:
                paragraphs.append(field_refs(" ".join(lines)))
                lines = []
            tagged = tagged or bool(tag)
            current = tag.group(2) if tag and tag.group(1) == "param" else None
            if current:
                params[current] = [tag.group(3)]
        elif current:
            params[current].append(line)
        elif not tagged:
            lines.append(line)
    return paragraphs, {k: field_refs(" ".join(v).strip()) for k, v in params.items()}


def preceding(text, at):
    """The KDoc and annotations in front of the declaration that starts at `at`."""
    before = text[:at]
    return before[before.rfind("\n\n") + 1:]


def declarations(text, open_at):
    """[(name, type, default or None, KDoc text)] of a parameter list."""
    out = []
    for item in split_list(text, open_at):
        code = code_only(item)
        if not code:
            continue
        m = re.match(r"(?:(?:@[\w.]+|private|internal|override|vararg|val|var) )*(\w+) ?: ?(.+)$", code)
        need(m, "cannot read the declaration: " + code)
        kind, _, default = m.group(2).partition(" = ")
        out.append((m.group(1), kind.strip(), default.strip() or None, " ".join(kdoc(item)[0])))
    return out


def data_classes():
    """{name: [fields]} and {name: [KDoc paragraphs]} of every public data class."""
    fields, docs = {}, {}
    for text in SOURCES.values():
        for m in re.finditer(r"^data class (\w+)\(", text, re.M):
            fields[m.group(1)] = declarations(text, m.end() - 1)
            docs[m.group(1)] = kdoc(preceding(text, m.start()))[0]
    return fields, docs


class Function:
    def __init__(self, fname, text, m):
        self.file = fname
        self.receiver = (m.group("receiver") or "").rstrip(".")
        self.name = m.group("name")
        self.head = preceding(text, m.start())
        self.deprecated = "@Deprecated" in self.head
        self.paragraphs, self.doc = kdoc(self.head)
        self.params = declarations(text, m.end() - 1)
        self.text, self.end = text, m.end()


def functions():
    """Every function that is not marked private or internal, at the top level or one level in."""
    out = []
    pattern = re.compile(
        r"^(?: {4})?(?:public )?(?:suspend )?(?:inline )?fun (?:<[^>]*> )?(?P<receiver>\w+\.)?(?P<name>\w+)\(", re.M
    )
    for fname, text in SOURCES.items():
        for m in pattern.finditer(text):
            out.append(Function(fname, text, m))
    return out


CLASSES, CLASS_DOCS = data_classes()
FUNCTIONS = [f for f in functions() if not f.deprecated]
CONSTANTS = {
    m.group(1): (text, m.end())
    for text in SOURCES.values()
    for m in re.finditer(r"^(?:private |internal )?val (\w+) = ", text, re.M)
}
STYLE_FUNCTIONS = {f.name: f for f in FUNCTIONS if f.name.endswith(("Colors", "Style", "colors", "style"))}


# Style defaults are expressions such as `if (darkTheme) A else B`, constructor calls and `copy`. A value is either a
# string (the source text of a leaf) or a Struct (a data class with the values of its fields).


class Struct:
    def __init__(self, cls, values):
        self.cls, self.values = cls, values


class Expression:
    def __init__(self, text, start=0):
        self.tokens = (m.group("tok") for m in TOKEN.finditer(text, start) if m.group("tok"))
        self.peeked = []
        self.context = " ".join(text[start:start + 80].split())

    def peek(self, ahead=0):
        while len(self.peeked) <= ahead:
            self.peeked.append(next(self.tokens, ""))
        return self.peeked[ahead]

    def take(self, expected=None):
        self.peek()
        token = self.peeked.pop(0)
        need(expected in (None, token), "cannot read the expression '%s...': expected %s" % (self.context, expected))
        return token

    def expression(self):
        if self.peek() == "if":
            self.take()
            self.take("(")
            condition = self.expression()
            self.take(")")
            yes = self.branch()
            self.take("else")
            return ("if", condition, yes, self.branch())
        token = self.take()
        node = ("call", None, token, self.arguments()) if self.peek() == "(" else ("name", token)
        while self.peek() == ".":
            self.take()
            name = self.take()
            if self.peek() == "(":
                node = ("call", node, name, self.arguments())
            elif self.peek() == "{":
                need(name == "let", "cannot read the expression '%s...'" % self.context)
                node = ("let", node, self.branch())
            else:
                node = ("attr", node, name)
        return node

    def branch(self):
        if self.peek() != "{":
            return self.expression()
        self.take("{")
        node = self.expression()
        self.take("}")
        return node

    def arguments(self):
        self.take("(")
        out = []
        while self.peek() != ")":
            name = None
            if self.peek(1) == "=":
                name = self.take()
                self.take("=")
            out.append((name, self.expression()))
            if self.peek() != ")":
                self.take(",")
        self.take(")")
        return out


def parse_expression(text, start=0):
    return Expression(text, start).expression()


def leaf(value):
    need(not isinstance(value, Struct), "a whole %s where one value was expected" % getattr(value, "cls", ""))
    return value


def evaluate(node, env):
    kind = node[0]
    if kind == "if":
        need(node[1] == ("name", "darkTheme"), "only `if (darkTheme)` can be read in a style")
        return evaluate(node[2] if env["darkTheme"] else node[3], env)
    if kind == "name":
        token = node[1]
        if token == "darkTheme":
            return "true" if env["darkTheme"] else "false"
        if token in env:
            return env[token]
        if token in CONSTANTS:
            return evaluate(parse_expression(*CONSTANTS[token]), env)
        return token
    if kind == "attr":
        base = evaluate(node[1], env)
        if isinstance(base, Struct):
            need(node[2] in base.values, "%s has no field %s" % (base.cls, node[2]))
            return base.values[node[2]]
        return "%s.%s" % (base, node[2])
    if kind == "let":
        return evaluate(node[2], dict(env, it=evaluate(node[1], env)))
    _, target, name, arguments = node
    if target is None:
        if name in CLASSES and name != "SpringConfig":
            return construct(name, arguments, env)
        if name in STYLE_FUNCTIONS:
            need(len(arguments) == 1, "cannot read the arguments of %s" % name)
            return call_style(STYLE_FUNCTIONS[name], evaluate(arguments[0][1], env) == "true")
    values = [(n, evaluate(a, env)) for n, a in arguments]
    text = ", ".join(leaf(v) if n is None else "%s = %s" % (n, leaf(v)) for n, v in values)
    if target is None:
        return "%s(%s)" % (name, text)
    base = evaluate(target, env)
    if isinstance(base, Struct):
        need(name == "copy" and all(n in base.values for n, _ in values), "cannot read %s.%s(...)" % (base.cls, name))
        return Struct(base.cls, dict(base.values, **dict(values)))
    return "%s.%s(%s)" % (base, name, text)


def construct(cls, arguments, env):
    values = {}
    for name, _, default, _ in CLASSES[cls]:
        values[name] = None if default is None else evaluate(parse_expression(default), {"darkTheme": env["darkTheme"]})
    for name, node in arguments:
        need(name in values, "%s(...): every argument has to be named after a field, got %s" % (cls, name))
        values[name] = evaluate(node, env)
    return Struct(cls, values)


def call_style(fn, dark):
    """What a defaults function such as sliderStyle(darkTheme) returns, with its other parameters left alone."""
    env = {"darkTheme": dark}
    for name, _, default, _ in fn.params:
        if default is not None:
            env[name] = evaluate(parse_expression(default), env)
    depth = 0
    for m in TOKEN.finditer(fn.text, fn.end - 1):
        tok = m.group("tok")
        if tok == "(":
            depth += 1
        elif tok == ")":
            depth -= 1
        elif tok == "=" and depth == 0:
            return evaluate(parse_expression(fn.text, m.end()), env)
    fail("%s has no expression body" % fn.name)


def parse():
    text = open(SRC, encoding="utf-8").read()
    classes = {}
    for cname, key, _ in GROUPS:
        need(cname in CLASSES, "data class %s is gone" % cname)
        classes[key] = CLASSES[cname]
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
        sig = re.search(r"\nfun (?:RowScope\.)?%s\((.*?)\n\) [{=]" % fn, text, re.S)
        need(sig, "%s: signature not found in %s" % (fn, fname))
        sig = sig.group(1)
        found = re.findall(r"\n    (\w+): (.*?)(?=,\n    \w+: |,?$)", sig, re.S)
        need([n for n, _ in found] == [p[0] for p in params], "%s: parameters changed: %s" % (fn, [n for n, _ in found]))
        for (name, decl), (_, default, _, _) in zip(found, params):
            actual = decl.split(" = ", 1)[1].strip() if " = " in decl else None
            need((default == "*" and actual) or actual == default, "%s.%s: default is now %s" % (fn, name, actual))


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
    m = re.match(r"Color\(0xFF([0-9A-Fa-f]{6})\)$", v)
    if m:
        return "`#%s`" % m.group(1).upper()
    if v in ("Color.White", "Color.Black"):
        return "`%s`" % v.split(".")[1].lower()
    return "`%s`" % v


def pretty(v):
    return "`%s`" % v.replace("SpringConfig(", "SpringConfig(")


def value(field, v):
    v = re.sub(GLASS_ALPHA, r"\1", v)  # the lower opacity is in a note under the table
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
            rows.append(("`%s`" % name, shown, texts[i].replace("{groups}", group_count(lang))))
        out += ["%s`%s`" % (sub, fn), ""] + table(head3, rows)
    out += [h + "`LiquidGlassStyle`", "", t("groups_intro").format(groups=group_count(lang), n=sum(len(f) for f in classes.values())), ""]
    for cname, key, _ in GROUPS:
        intro = "%s%s%s" % (GROUP_INTRO[key][i], " " if lang == "en" else "", PAGE["class"][i] % cname)
        out += ["%s%s (`%s`)" % (sub, TITLES[lang][key], key), "", intro, ""]
        desc = lambda name, doc: doc if lang == "en" else ZH["%s.%s" % (key, name)][i - 1]
        if key == "colors":
            out += table(head4, [("`%s`" % n, value(n, light[n]), value(n, dark[n]), desc(n, doc)) for n, _, _, doc in classes[key]])
            out += [PAGE["opaque_note"][i] % opaque(), "", PAGE["colors_from"][i] % ("colors", cname), ""]
        else:
            out += table(head3, [("`%s`" % n, pretty(default), desc(n, doc)) for n, _, default, doc in classes[key]])
    out += [h + t("clear"), "", t("clear_intro"), ""]
    out += table(t("clear_head"), [("`%s`" % f, value(f, l), value(f, d)) for f, l, d in clear])
    out += [h + t("fixed"), "", t("fixed_body"), ""]
    return "\n".join(out)


# Below API 31 `glassAlpha(x)` gives this instead of x.
def opaque():
    m = re.search(
        r"fun glassAlpha\(blurred: Float\): Float = if \(Build\.VERSION\.SDK_INT >= (\d+)\) blurred else ([\d.]+)f",
        SOURCES["GlassSurfaces.kt"],
    )
    need(m, "cannot read glassAlpha in GlassSurfaces.kt")
    return {"api": m.group(1), "alpha": m.group(2)}


GLASS_ALPHA = r"glassAlpha\(([\d.]+f)\)"


def shown_value(lang, v):
    """A default of a control's style, as written in a table cell."""
    plain = re.sub(GLASS_ALPHA, r"\1", v)
    text = colour(plain) if plain.startswith("Color") else pretty(plain)
    return text + PAGE["opaque"][LANGS.index(lang)] % opaque() if plain != v else text


def used_fields(fname, field, cls):
    """The fields of a shared group that a component reads, here or in the shared code it hands the group to."""
    key = next(k for c, k, _ in GROUPS if c == cls)
    text = code_only(SOURCES[fname])
    used = set(re.findall(r"\b(?:%s|%sStyle) ?\. ?(\w+)" % (field, field), text))
    engine = {
        "motion": (("DampedDragAnimation(",), "DampedDragAnimation.kt"),
        "lens": (("glassThumb(",), "GlassSurfaces.kt"),
        "panel": (("glassPanel(",), "GlassSurfaces.kt"),
        "edge": (("glassEdge(", "glassPanel(", "glassThumb("), "GlassEdge.kt"),
    }
    if key in engine and any(call in text for call in engine[key][0]):
        used |= set(re.findall(r"\b%s ?\. ?(\w+)" % key, code_only(SOURCES[engine[key][1]])))
    used &= {n for n, *_ in CLASSES[cls]}
    need(used, "cannot tell which fields of %s %s reads" % (cls, fname))
    return used


def overloads(name):
    found = [f for f in FUNCTIONS if f.name == name]
    need(found, "public function %s is gone" % name)
    return found


class Texts:
    """Looks descriptions up and remembers which were used, so that leftovers stop the script."""

    def __init__(self):
        self.used = set()

    def get(self, name, key, missing):
        table = globals()[name]
        need(key in table, "%s: %s (add it to %s)" % (key if isinstance(key, str) else " ".join(map(str, key)), missing, name))
        self.used.add((name, key))
        return table[key]

    def check_all_used(self):
        for name in ("PARAM_EN", "PARAM_ZH", "FIELD_ZH", "SUMMARY_ZH", "REWORD"):
            for key in globals()[name]:
                need((name, key) in self.used, "%s[%r] matches nothing in the source any more" % (name, key))


def param_rows(lang, texts, key, fn, fallback, themed):
    """Table rows for the parameters of fn. fallback = (name, function) whose @param also describes these."""
    i = LANGS.index(lang)
    rows = []
    for name, kind, default, _ in fn.params:
        own = "%s.%s" % (key, name)
        source = key
        english = fn.doc.get(name)
        if english is None and own not in PARAM_EN and fallback:
            source = fallback[0]
            english = fallback[1].doc.get(name) or PARAM_EN.get("%s.%s" % (source, name))
        if english is None:
            source = key
            english = texts.get("PARAM_EN", own, "no description: no @param in the KDoc")
        elif "%s.%s" % (source, name) in PARAM_EN and not fn.doc.get(name):
            english = texts.get("PARAM_EN", "%s.%s" % (source, name), "no description")
        chinese = texts.get("PARAM_ZH", "%s.%s" % (source, name), "no zh translation")
        if lang == "en" and not english.startswith(("false", "true", "null")):
            english = english[0].upper() + english[1:]
        desc = english if lang == "en" else chinese[i - 1]
        if themed:
            if default is None:
                values = [REQ[lang], REQ[lang]]
            else:
                values = [
                    shown_value(lang, evaluate(parse_expression(default), {"darkTheme": dark})) for dark in (False, True)
                ]
        else:
            values = [REQ[lang] if default is None else "`%s`" % default]
        rows.append(["`%s`" % name, "`%s`" % kind] + values + [desc])
    return rows


def field_rows(lang, texts, owner, field, cls, values, names):
    """(table head, rows) for the fields `names` of cls, with their light and dark values."""
    i = LANGS.index(lang)
    shared = next((k for c, k, _ in GROUPS if c == cls), None)
    themed = any(values[False][n] != values[True][n] for n in names)
    rows = []
    for name, _, _, doc in CLASSES[cls]:
        if name not in names:
            continue
        need(doc, "%s.%s: no description: no KDoc in the source" % (cls, name))
        if shared is None:
            chinese = texts.get("FIELD_ZH", "%s.%s" % (cls, name), "no zh translation")
            desc = doc if lang == "en" else chinese[i - 1]
        else:
            path = "%s.%s" % (shared, name)
            need(path in ZH, "missing zh text for " + path)
            desc = doc if lang == "en" else ZH[path][i - 1]
            if (owner, path) in REWORD:
                words, *reworded = texts.get("REWORD", (owner, path), "")
                need(words in doc, "REWORD[%r]: the KDoc no longer says %r; remove or update the entry" % ((owner, path), words))
                desc = reworded[i]
        light, dark = (shown_value(lang, leaf(values[t][name])) for t in (False, True))
        rows.append(["`%s`" % name] + ([light, dark] if themed else [light]) + [desc])
    _, _, head3, head4, _ = HEAD[lang]
    return head4 if themed else head3, rows


def component_section(lang, texts, names, style, defaults, paragraphs):
    i = LANGS.index(lang)
    page = lambda key: PAGE[key][i]
    out = ["## " + ", ".join("`%s`" % n for n in names), ""]
    for name in names:
        fn = overloads(name)[0]
        for number in paragraphs[name]:
            need(number < len(fn.paragraphs), "%s: the KDoc has fewer paragraphs than before" % name)
            chinese = texts.get("SUMMARY_ZH", (name, number), "no zh translation")
            out += [fn.paragraphs[number] if lang == "en" else chinese[i - 1], ""]

    first = overloads(names[0])[0]
    for name in names:
        found = overloads(name)
        for fn in found:
            if len(names) > 1:
                title = page("params_of") % name
            elif len(found) > 1:
                title = page("params_labels" if "labels" in [p[0] for p in fn.params] else "params_content")
            else:
                title = page("params")
            fallback = None if fn is first else (names[0], first)
            head = page("head_params")
            out += ["### " + title, ""] + table(head, param_rows(lang, texts, name, fn, fallback, False))

    fn = overloads(defaults)[0]
    if len(fn.params) > 1:
        out += ["### `LiquidGlassDefaults.%s`" % defaults, ""]
        out += table(page("head_params_themed"), param_rows(lang, texts, defaults, fn, None, True))
    else:
        need([p[0] for p in fn.params] == ["darkTheme"], "%s: parameters changed" % defaults)
        out += [page("default_style") % defaults, ""]

    values = {dark: call_style(fn, dark).values for dark in (False, True)}
    fields = CLASSES[style]
    plain = [n for n, kind, _, _ in fields if kind not in CLASSES]
    out += ["### `%s`" % style, ""]
    if plain:
        out += table(*field_rows(lang, texts, style, None, style, values, plain))
    for name, kind, _, doc in fields:
        if kind not in CLASSES:
            continue
        need(doc, "%s.%s: no description: no KDoc in the source" % (style, name))
        chinese = texts.get("FIELD_ZH", "%s.%s" % (style, name), "no zh translation")
        out += ["#### `%s.%s` (`%s`)" % (style, name, kind), "", doc if lang == "en" else chinese[i - 1], ""]
        group = {dark: values[dark][name].values for dark in (False, True)}
        every = [n for n, *_ in CLASSES[kind]]
        used = set(every)
        if any(c == kind for c, _, _ in GROUPS):
            used = used_fields(first.file, name, kind)
        out += table(*field_rows(lang, texts, style, name, kind, group, used))
        unused = [n for n in every if n not in used]
        maker = {"LiquidGlassSliderColors": "sliderColors"}.get(kind)
        if maker:
            need(overloads(maker), "LiquidGlassDefaults.%s is gone" % maker)
            out += [page("colors_from") % (maker, kind), ""]
        if unused:
            joined = (", " if lang == "en" else "、").join("`%s`" % n for n in unused)
            out += [page("no_effect") % joined, ""]
    return out


def style_groups(names, style):
    """[(group or None for the style's own fields, the fields that have an effect)]"""
    first = overloads(names[0])[0]
    out = []
    plain = [n for n, kind, _, _ in CLASSES[style] if kind not in CLASSES]
    if plain:
        out.append((None, plain))
    for name, kind, _, _ in CLASSES[style]:
        if kind in CLASSES:
            shared = any(c == kind for c, _, _ in GROUPS)
            used = used_fields(first.file, name, kind) if shared else [n for n, *_ in CLASSES[kind]]
            out.append((name, used))
    return out


def call_counts(lang, names):
    """How many parameters the composables take, e.g. "8", or "10, or 9 with `labels`"."""
    i = LANGS.index(lang)
    counts = sorted({(any(p[0] == "labels" for p in fn.params), len(fn.params)) for name in names for fn in overloads(name)})
    if len(counts) == 1:
        return PAGE["count"][i] % counts[0][1]
    need([c[0] for c in counts] == [False, True], "%s: overloads the overview has no words for" % names[0])
    return PAGE["or"][i] % (counts[0][1], counts[1][1])


def overview(lang, parsed):
    """The READMEs' summary: every component, how much there is to set and in which group."""
    i = LANGS.index(lang)
    page = lambda key: PAGE[key][i]

    def groups(style, found):
        lines = []
        for name, fields in found:
            key = name or style
            if key == "motion" and "jellyStretchX" not in fields:
                key = "motion without jelly"
            text = GROUP_SHORT[key][i]
            colon = ": " if lang == "en" else "："
            lines.append(("`%s` (%d)%s%s" if lang == "en" else "`%s`（%d）%s%s") % (name, len(fields), colon, text) if name
                         else "%s (%d)" % (text, len(fields)) if lang == "en" else "%s（%d）" % (text, len(fields)))
        return "<br>".join(lines)

    rows = []
    for fn, _, params in COMPONENTS:
        if fn == "LiquidGlassTabBar":
            found = [(key, [f[0] for f in parsed[0][key]]) for _, key, _ in GROUPS]
            amount = "<br>" + page("fields") % sum(len(f) for _, f in found)
            sets = groups("LiquidGlassStyle", found)
        else:
            amount, sets = "", page("no_style")
        rows.append(["`%s`" % fn, page("call") % (page("count") % len(params)) + amount, sets])
    for names, style, _, _ in CONTROLS:
        found = style_groups(names, style)
        amount = page("call") % call_counts(lang, names) + "<br>" + page("fields") % sum(len(f) for _, f in found)
        rows.append(["<br>".join("`%s`" % n for n in names), amount, groups(style, found)])
    return ["### " + page("overview"), "", page("overview_intro"), ""] + table(page("overview_head"), rows)


def readme_controls(lang, texts):
    """The tables of docs/CONTROLS*.md for the READMEs, folded up, one block for each component."""
    i = LANGS.index(lang)
    page = lambda key: PAGE[key][i]
    out = ["### " + page("others_title"), "", page("others_open"), "", page("reading"), ""]
    for component in CONTROLS:
        names, style = component[:2]
        fields = sum(len(f) for _, f in style_groups(names, style))
        title = ", ".join("<code>%s</code>" % n for n in names)
        counts = re.sub(r"`(\w+)`", r"<code>\1</code>", call_counts(lang, names))
        out += ["<details>", "<summary>%s</summary>" % (page("others_summary") % (title, counts, fields)), ""]
        lines = component_section(lang, texts, *component)
        need(lines[0].startswith("## "), "component_section: no title")
        out += ["#" + line if line.startswith("#") else line for line in lines[2:]]
        out += ["</details>", ""]
    return out


def anchor(names):
    return "-".join(n.lower() for n in names)


def controls_page(lang, texts):
    i = LANGS.index(lang)
    out = [PAGE["title"][i], "", PAGE["langline"][i], "", PAGE["intro"][i], "", PAGE["reading"][i], ""]
    out += ["- [%s](#%s)" % (", ".join("`%s`" % n for n in names), anchor(names)) for names, *_ in CONTROLS]
    out += [""]
    for component in CONTROLS:
        out += component_section(lang, texts, *component)
    return "\n".join(out).rstrip("\n") + "\n"


def system_section(lang, texts):
    i = LANGS.index(lang)
    page = lambda key: PAGE[key][i]
    cls = "LiquidGlassSystemSettings"
    remember = overloads("rememberLiquidGlassSystemSettings")[0]
    adapted = overloads("adaptedTo")[0]
    need(not remember.params, "rememberLiquidGlassSystemSettings: parameters changed")
    need(adapted.receiver == "LiquidGlassStyle", "adaptedTo: receiver changed")
    need(CLASS_DOCS[cls] and remember.paragraphs and adapted.paragraphs, "system settings: no KDoc")
    example = re.search(r"```\n(.*?)```", re.sub(r"\n *\* ?", "\n", adapted.head), re.S)
    need(example, "adaptedTo: the KDoc has no code example")

    out = ["## " + page("system"), ""]
    out += [CLASS_DOCS[cls][0] if lang == "en" else SYSTEM_ZH["intro"][i - 1], ""]
    out += [page("system_scope"), "", "```kotlin", example.group(1).rstrip(), "```", ""]

    out += ["### `%s`" % cls, ""]
    rows = []
    for name, _, default, doc in CLASSES[cls]:
        need(doc and default is not None, "%s.%s: no description or default" % (cls, name))
        chinese = texts.get("FIELD_ZH", "%s.%s" % (cls, name), "no zh translation")
        rows.append(["`%s`" % name, "`%s`" % default, doc if lang == "en" else chinese[i - 1]])
    out += table(HEAD[lang][2], rows)

    out += ["### `rememberLiquidGlassSystemSettings()`", ""]
    out += [remember.paragraphs[0] if lang == "en" else SYSTEM_ZH["remember"][i - 1], ""]

    summary = adapted.paragraphs[0].replace(*ADAPTED_FIX) if lang == "en" else ADAPTED_ZH[i - 1]
    out += ["### `LiquidGlassStyle.adaptedTo`", "", summary, ""]
    out += table(page("head_params"), param_rows(lang, texts, "adaptedTo", adapted, None, False))
    return "\n".join(out).rstrip("\n") + "\n"


def check_coverage():
    """Stops on a public class, style field or function that no page documents."""
    style_fields = [n for n, *_ in CLASSES["LiquidGlassStyle"]]
    need(style_fields == [k for _, k, _ in GROUPS], "LiquidGlassStyle: fields changed: %s" % style_fields)
    classes = {c for c, _, _ in GROUPS} | {"LiquidGlassStyle", "SpringConfig", "LiquidGlassSystemSettings"}
    functions = {fn for fn, _, _ in COMPONENTS} | {"rememberLiquidGlassSystemSettings", "adaptedTo"}
    functions |= {"colors", "style", "clearStyle", "sliderColors"}
    for names, style, defaults, _ in CONTROLS:
        classes |= {style} | {kind for _, kind, _, _ in CLASSES[style] if kind in CLASSES}
        functions |= set(names) | {defaults}
    for name in CLASSES:
        need(name in classes, "public data class %s is not documented" % name)
    for fn in FUNCTIONS:
        public = fn.name.startswith(("LiquidGlass", "rememberLiquidGlass")) or fn.receiver.startswith("LiquidGlass")
        need(not public or fn.name in functions, "public function %s is not documented" % fn.name)
    defaults_object = re.search(r"^object LiquidGlassDefaults \{\n(.*?)\n\}", SOURCES["LiquidGlassStyle.kt"], re.S | re.M)
    for name in re.findall(r"^    fun (\w+)\(", defaults_object.group(1), re.M):
        need(name in functions, "LiquidGlassDefaults.%s is not documented" % name)


BEGIN, END = "<!-- parameters: generated by tools/gen_params.py, do not edit by hand -->", "<!-- end of parameters -->"


def write(path, content):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(content)


def main():
    parsed = parse()
    check_components()
    check_coverage()
    # every field must have a description in the source and in Chinese, otherwise fail loudly
    for key, fields in parsed[0].items():
        for name, _, _, doc in fields:
            need(doc, "%s.%s: no description: no KDoc in the source" % (key, name))
            need("%s.%s" % (key, name) in ZH, "missing zh text for %s.%s" % (key, name))
    for path in ZH:
        key, name = path.split(".")
        need(any(f[0] == name for f in parsed[0].get(key, [])), "ZH[%r] matches nothing in the source any more" % path)

    # Everything is put together before the first file is written, so that a stop leaves the files as they were.
    texts, files = Texts(), {}
    for lang, suffix in (("en", ""), ("zh-TW", ".zh-TW"), ("zh-CN", ".zh-CN")):
        i = LANGS.index(lang)
        title, intro, _, _, langline = HEAD[lang]
        files[os.path.join(OUT, "PARAMETERS%s.md" % suffix)] = "\n".join(
            [title, "", langline, "", intro, "", PAGE["others"][i], "", body(lang, parsed, 2), system_section(lang, texts)]
        )
        files[os.path.join(OUT, "CONTROLS%s.md" % suffix)] = controls_page(lang, texts)
        readme = os.path.join(ROOT, "README%s.md" % suffix)
        text = open(readme, encoding="utf-8").read()
        need(text.count(BEGIN) == 1 and text.count(END) == 1, "markers missing in " + readme)
        before, rest = text.split(BEGIN)
        system = re.sub(r"^#", "##", system_section(lang, texts), flags=re.M)
        section = "\n".join(overview(lang, parsed) + [body(lang, parsed, 3)] + readme_controls(lang, texts) + [system])
        files[readme] = "".join([before, BEGIN, "\n\n", section, "\n", END, rest.split(END)[1]])
    texts.check_all_used()

    os.makedirs(OUT, exist_ok=True)
    for path, content in files.items():
        write(path, content)
        print("wrote " + os.path.basename(path))
    print({k: len(v) for k, v in parsed[0].items()}, "fields")


if __name__ == "__main__":
    main()
