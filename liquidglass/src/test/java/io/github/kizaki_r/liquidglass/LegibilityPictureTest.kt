package io.github.kizaki_r.liquidglass

import android.app.UiModeManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

private val results = File("build/goldens")

private const val Tabs = 3
private const val Level = 4.5f

/** The pages the glass has to cope with. */
@Composable
private fun Page(page: String) {
    when (page) {
        "white" -> Box(Modifier.fillMaxSize().background(Color.White))
        "black" -> Box(Modifier.fillMaxSize().background(Color.Black))
        "text" -> Column(Modifier.fillMaxSize().background(Color.White)) {
            repeat(10) {
                BasicText(
                    "THE QUICK BROWN FOX JUMPS OVER THE LAZY DOG AGAIN AND AGAIN",
                    style = TextStyle(color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Black),
                    maxLines = 1,
                )
            }
        }
        // Very dark, very bright and saturated parts next to each other.
        else -> Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color(0xFF031B34), Color(0xFF0E7490), Color(0xFFF59E0B), Color(0xFF7F1D1D))
                )
            )
            for (i in 0..11) {
                drawCircle(
                    listOf(Color.White, Color(0xFF0000FF), Color.Black, Color(0xFFFF00FF))[i % 4],
                    radius = (8 + i % 3 * 5).dp.toPx(),
                    center = Offset(i * size.width / 11, if (i % 2 == 0) size.height * 0.38f else size.height * 0.62f),
                )
            }
        }
    }
}

/** The accent colors of the Material 3 baseline schemes. The light one needs much lighter glass than a black label. */
private fun accent(dark: Boolean) = if (dark) Color(0xFFD0BCFF) else Color(0xFF6750A4)

/** A bar over [page], with labels drawn in [ink] (transparent for a picture of the bare glass). */
@Composable
private fun Scene(page: String, dark: Boolean, style: LiquidGlassStyle, ink: Color) {
    LiquidGlassScaffold(
        modifier = Modifier.size(360.dp, 112.dp).testTag("scene"),
        bar = {
            LiquidGlassTabBar(
                selectedIndex = 0,
                onTabSelected = {},
                tabsCount = Tabs,
                darkTheme = dark,
                style = style,
                // The glass depends on the accent color, so the picture of the bare glass needs it too, only unseen.
                accentColor = accent(dark).copy(alpha = if (ink == Color.Transparent) 0f else 1f),
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp).testTag("bar"),
            ) {
                listOf("Home", "Search", "Library").forEach { label ->
                    LiquidGlassTab {
                        Canvas(Modifier.size(18.dp)) { drawCircle(ink, style = Stroke(3.dp.toPx())) }
                        BasicText(label, style = TextStyle(color = ink, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        },
    ) { Page(page) }
}

private fun look(name: String, dark: Boolean): LiquidGlassStyle = when (name) {
    "default" -> LiquidGlassDefaults.style(dark)
    "clear" -> LiquidGlassDefaults.clearStyle(dark)
    // Far more see-through than any preset: what the option makes usable.
    else -> LiquidGlassDefaults.clearStyle(dark).let {
        it.copy(colors = it.colors.copy(panelColor = it.colors.panelColor.copy(alpha = 0.2f)))
    }
}

private fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

private fun Bitmap.save(name: String) {
    results.mkdirs()
    File(results, "$name.png").outputStream().use { compress(Bitmap.CompressFormat.PNG, 100, it) }
}

/** Lowest, 5th percentile and median contrast of [ink] against the glass under the label pixels. */
private class Contrast(val min: Float, val p5: Float, val median: Float) {
    override fun toString() = String.format(Locale.ROOT, "%.2f %.2f %.2f", min, p5, median)
}

/**
 * Where [drawn] and [bare] differ there is a label, and [bare] shows the glass under it. [columns] picks the part of
 * the picture to look at.
 */
private fun contrast(drawn: Bitmap, bare: Bitmap, ink: Color, columns: IntRange): Contrast {
    val a = drawn.pixels()
    val b = bare.pixels()
    val label = ink.luminance()
    val values = ArrayList<Float>()
    for (i in a.indices) {
        if (i % drawn.width !in columns) continue
        val x = a[i]
        val y = b[i]
        val delta = abs((x shr 16 and 255) - (y shr 16 and 255)) + abs((x shr 8 and 255) - (y shr 8 and 255)) +
            abs((x and 255) - (y and 255))
        if (delta <= 40) continue
        val glass = Color(y).luminance()
        values += (maxOf(label, glass) + 0.05f) / (minOf(label, glass) + 0.05f)
    }
    assertTrue("no label pixels found", values.size > 50)
    values.sort()
    return Contrast(values.first(), values[values.size / 20], values[values.size / 2])
}

private fun largestDifference(a: Bitmap, b: Bitmap, columns: IntRange): Int {
    val x = a.pixels()
    val y = b.pixels()
    var largest = 0
    for (i in x.indices) {
        if (i % a.width !in columns) continue
        for (shift in intArrayOf(0, 8, 16)) {
            largest = max(largest, abs((x[i] shr shift and 255) - (y[i] shr shift and 255)))
        }
    }
    return largest
}

/**
 * Every page under a light and a dark bar, without and with the legibility option: the pictures go to build/goldens
 * (legibility-*.png) with the measured contrast next to them, and the contrast asked for is checked.
 *
 * Drawn by the renderer of the computer at SDK 35, not by a phone.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class LegibilityPictureTest(
    private val name: String,
    private val dark: Boolean,
    private val glass: String,
    private val page: String,
    private val gray: Boolean,
) {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun beforeAndAfter() {
        // The label colors of the Material 3 baseline schemes: onSurface, and onSurfaceVariant for gray labels.
        val ink = when {
            dark -> if (gray) Color(0xFFCAC4D0) else Color(0xFFE6E0E9)
            else -> if (gray) Color(0xFF49454F) else Color(0xFF1D1B20)
        }
        var on by mutableStateOf(false)
        var labels by mutableStateOf(true)
        // The clock runs by itself: with it stopped, a state changed here is not on the screen at the next capture.
        rule.setContent {
            val style = look(glass, dark).let {
                if (on) it.copy(legibility = LiquidGlassLegibility(minContrast = Level, labelColor = ink)) else it
            }
            Scene(page, dark, style, if (labels) ink else Color.Transparent)
        }

        fun picture(legible: Boolean, withLabels: Boolean): Bitmap {
            on = legible
            labels = withLabels
            return rule.capture("scene")
        }

        val off = picture(legible = false, withLabels = true)
        val offBare = picture(legible = false, withLabels = false)
        val adapted = picture(legible = true, withLabels = true)
        val adaptedBare = picture(legible = true, withLabels = false)
        off.save("legibility-$name-off")
        adapted.save("legibility-$name-on")

        val scale = rule.density.density
        val barStart = 24 * scale
        val padding = 8 * scale
        val slot = (off.width - 2 * barStart - 2 * padding) / Tabs
        val firstSlotEnd = (barStart + padding + slot).toInt()
        val selected = 0 until firstSlotEnd
        val others = firstSlotEnd until off.width
        val accent = accent(dark)

        val lines = listOf(
            "off" to (contrast(off, offBare, ink, others) to contrast(off, offBare, accent, selected)),
            "on" to (contrast(adapted, adaptedBare, ink, others) to contrast(adapted, adaptedBare, accent, selected)),
        )
        // Without the pill, which reaches over its slot: the accent color can need more than the default glass gives.
        val changed = largestDifference(off, adapted, (firstSlotEnd + slot / 4).toInt() until off.width)
        File(results, "legibility-$name.txt").writeText(
            lines.joinToString("") { (state, c) -> "$name $state others ${c.first} selected ${c.second} changed $changed\n" }
        )

        val (others2, selected2) = lines[1].second
        assertTrue("$name labels: $others2", others2.min >= Level - 0.15f)
        assertTrue("$name selected label: $selected2", selected2.min >= Level - 0.15f)
        // The default glass is opaque enough on its own, so the option must leave it as it is (give or take rounding).
        if (glass == "default" && !gray) assertTrue("$name changed by $changed levels", changed <= 2)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> {
            val cases = ArrayList<Array<Any>>()
            for (dark in listOf(false, true)) for (glass in listOf("default", "clear", "glassy")) {
                for (page in listOf("white", "black", "text", "color")) {
                    val theme = if (dark) "dark" else "light"
                    cases += arrayOf<Any>("$theme-$glass-$page", dark, glass, page, false)
                    if (glass == "clear") cases += arrayOf<Any>("$theme-$glass-gray-$page", dark, glass, page, true)
                }
            }
            return cases
        }
    }
}

/** The lifted lens with the option on, and the system settings applied to the style. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class LegibilitySystemPictureTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun pressedLens() {
        var dark by mutableStateOf(false)
        var on by mutableStateOf(false)
        var page by mutableStateOf("black")
        rule.setContent {
            val style = LiquidGlassDefaults.clearStyle(dark).let {
                if (on) it.copy(legibility = LiquidGlassLegibility(minContrast = Level)) else it
            }
            Scene(page, dark, style, if (dark) Color.White else Color.Black)
        }
        for ((theme, under) in listOf("light" to "black", "dark" to "white", "light" to "color")) {
            for (legible in listOf(false, true)) {
                dark = theme == "dark"
                on = legible
                page = under
                rule.waitForIdle()
                rule.onNodeWithTag("bar").performTouchInput { down(Offset(width / 2f, height / 2f)) }
                rule.capture("scene").save("legibility-pressed-$theme-$under-${if (legible) "on" else "off"}")
                rule.onNodeWithTag("bar").performTouchInput { up() }
                rule.waitForIdle()
            }
        }
    }

    /** Color contrast is read from the system and followed, and the style gets more opaque with it. */
    @Test
    fun systemContrast() {
        val manager = shadowOf(rule.activity.getSystemService(UiModeManager::class.java))
        manager.setContrast(0f)
        var dark by mutableStateOf(false)
        var page by mutableStateOf("black")
        var seen = LiquidGlassSystemSettings()
        rule.setContent {
            seen = rememberLiquidGlassSystemSettings()
            val ink = if (dark) Color(0xFFE6E0E9) else Color(0xFF1D1B20)
            Scene(page, dark, LiquidGlassDefaults.clearStyle(dark).adaptedTo(seen), ink)
        }
        for (contrast in listOf(0f, 0.5f, 1f)) {
            manager.setContrast(contrast)
            shadowOf(android.os.Looper.getMainLooper()).idle()
            for ((theme, under) in listOf("light" to "black", "light" to "color", "dark" to "white", "dark" to "color")) {
                dark = theme == "dark"
                page = under
                rule.waitForIdle()
                assertEquals(contrast, seen.contrast, 0.001f)
                rule.capture("scene").save("system-contrast${(contrast * 100).toInt()}-$theme-$under")
            }
        }
    }
}

/** Below Android 13 there is no shader: the panel gets opaque enough instead, with blur (12) or without it (11). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30, 32], qualifiers = "w360dp-h640dp-xhdpi")
class LegibilityOldAndroidTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theOpaquerPanelHoldsTheContrast() {
        var dark by mutableStateOf(false)
        var on by mutableStateOf(false)
        var page by mutableStateOf("black")
        var labels by mutableStateOf(true)
        rule.setContent {
            val ink = if (dark) Color(0xFFE6E0E9) else Color(0xFF1D1B20)
            val style = look("glassy", dark).let {
                if (on) it.copy(legibility = LiquidGlassLegibility(minContrast = Level, labelColor = ink)) else it
            }
            Scene(page, dark, style, if (labels) ink else Color.Transparent)
        }
        for ((theme, under) in listOf("light" to "black", "dark" to "white", "light" to "color", "dark" to "color")) {
            for (legible in listOf(false, true)) {
                dark = theme == "dark"
                on = legible
                page = under
                labels = true
                val drawn = rule.capture("scene")
                labels = false
                val bare = rule.capture("scene")
                val name = "api${Build.VERSION.SDK_INT}-$theme-$under-${if (legible) "on" else "off"}"
                drawn.save(name)
                if (!legible) continue
                val ink = if (dark) Color(0xFFE6E0E9) else Color(0xFF1D1B20)
                val others = drawn.width * 2 / 5 until drawn.width
                val measured = contrast(drawn, bare, ink, others)
                File(results, "$name.txt").writeText("$name $measured\n")
                assertTrue("$name: $measured", measured.min >= Level - 0.15f)
            }
        }
    }
}
