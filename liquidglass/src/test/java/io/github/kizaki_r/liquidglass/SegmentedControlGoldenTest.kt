package io.github.kizaki_r.liquidglass

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The hold before the lens comes to a finger that stays put. */
private const val Hold = 100L

/** Presses the control with [tag] in the middle of one of its [count] segments, counted from the left. */
private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>.press(
    tag: String,
    segment: Int,
    count: Int,
    millis: Long = 1_500
) {
    onNodeWithTag(tag).performTouchInput {
        val inset = 3.dp.toPx()
        down(Offset(inset + (segment + 0.5f) * (width - 2 * inset) / count, height / 2f))
    }
    mainClock.advanceTimeBy(millis)
}

private fun Bitmap.differentPixels(other: Bitmap): Int {
    val a = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    val b = IntArray(width * height).also { other.getPixels(it, 0, width, 0, 0, width, height) }
    return a.indices.count { a[it] != b[it] }
}

private fun Bitmap.save(name: String) =
    File("build/goldens/segmented-$name.png").outputStream().use { compress(Bitmap.CompressFormat.PNG, 100, it) }

/** Color bands, discs and hairlines: hard edges that blur, refraction and color fringes show up on. */
@Composable
private fun Busy(dark: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(if (dark) Color(0xFF101418) else Color(0xFFF2F4F8))
        val bands = if (dark) listOf(0xFF7A2E35, 0xFF7A5A14, 0xFF1D5C40, 0xFF0B4F8A, 0xFF4F2D73)
        else listOf(0xFFFFB3B5, 0xFFFFD68A, 0xFF9BE3BE, 0xFF9DD3FF, 0xFFD5B5EC)
        val band = size.width / bands.size
        bands.forEachIndexed { i, color ->
            drawRect(Color(color), Offset(i * band, 0f), Size(band * 0.7f, size.height))
        }
        for (i in 0..8) {
            drawCircle(
                if (i % 2 == 0) Color(0xFFFFD60A) else Color(0xFF00C7BE),
                radius = 9.dp.toPx(),
                center = Offset(i * size.width / 8, if (i % 2 == 0) size.height * 0.26f else size.height * 0.74f),
                alpha = 0.7f
            )
        }
        val line = if (dark) Color.White else Color.Black
        var x = 0f
        while (x < size.width) {
            drawLine(line, Offset(x, 0f), Offset(x + 24.dp.toPx(), size.height), 1.dp.toPx(), alpha = 0.5f)
            x += 36.dp.toPx()
        }
    }
}

private fun page(dark: Boolean) = if (dark) Color(0xFF101418) else Color(0xFFF2F4F8)

private fun accent(dark: Boolean) = if (dark) Color(0xFF9DC1FF) else Color(0xFF0A5BD3)

/**
 * The segmented control at rest, on the way up, and pressed on each segment: in the page on a plain and on a busy
 * background, and floating over the busy one. See [Goldens] for how to record.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// SDK 35: the host compiler of SDK 33 rejects AGSL's `content.eval`, so the lens cannot be drawn there.
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class SegmentedControlGoldenTest(private val name: String, private val dark: Boolean, private val kind: String) {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rest() = check("rest")

    /** Six frames after the lens set out, while it is still growing. */
    @Test
    fun lifting() = check("lifting", press = 1, millis = Hold + 96)

    @Test
    fun pressedLeft() = check("pressed-left", press = 0)

    @Test
    fun pressedMiddle() = check("pressed-middle", press = 1)

    @Test
    fun pressedRight() = check("pressed-right", press = 2)

    /** Nothing of the glass is left behind: rest after a press is, pixel for pixel, rest before it. */
    @Test
    fun restAfterAPressIsRest() {
        show()
        val before = rule.capture("scene")
        rule.press("control", segment = 0, count = 3)
        rule.onNodeWithTag("control").performTouchInput { up() }
        // The release waits for a frame of the platform, which a stopped clock never brings.
        rule.mainClock.autoAdvance = true
        rule.mainClock.advanceTimeBy(3_000)
        // The first picture after a change can lag behind in this test setup, so it is the second one that counts.
        rule.capture("scene")
        val after = rule.capture("scene")
        val different = before.differentPixels(after)
        if (different != 0) {
            before.save("$name-rest-before")
            after.save("$name-rest-after")
        }
        assertEquals("pixels that differ from before the press", 0, different)
    }

    private fun show() {
        // Time only moves when told to, so every run stops the springs at the same frame.
        rule.mainClock.autoAdvance = false
        rule.setContent { Scene() }
        rule.mainClock.advanceTimeBy(500)
    }

    private fun check(state: String, press: Int? = null, millis: Long = 1_500) {
        show()
        if (press != null) rule.press("control", press, count = 3, millis = millis)
        Goldens.check("segmented-$name-$state", rule.capture("scene"))
    }

    @Composable
    private fun Scene() {
        val control: @Composable (Modifier) -> Unit = { modifier ->
            LiquidGlassSegmentedControl(
                selectedIndex = 0,
                onSelectedIndexChange = {},
                labels = listOf("List", "Grid", "Map"),
                darkTheme = dark,
                accentColor = accent(dark),
                modifier = modifier.padding(horizontal = 24.dp).fillMaxWidth().testTag("control"),
            )
        }
        val scene = Modifier.size(360.dp, 96.dp).testTag("scene")
        if (kind == "floating") {
            LiquidGlassScaffold(modifier = scene, bar = { control(Modifier.align(Alignment.Center)) }) { Busy(dark) }
        } else {
            Box(scene.background(page(dark)), contentAlignment = Alignment.Center) {
                if (kind == "busy") Busy(dark)
                control(Modifier)
            }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun scenes(): List<Array<Any>> = listOf(
            arrayOf("light", false, "plain"),
            arrayOf("dark", true, "plain"),
            arrayOf("light-busy", false, "busy"),
            arrayOf("dark-busy", true, "busy"),
            arrayOf("light-floating", false, "floating"),
            arrayOf("dark-floating", true, "floating"),
        )
    }
}

/** Two and five segments, icons, disabled and right to left, together. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class SegmentedControlVariantsGoldenTest(private val name: String, private val dark: Boolean) {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rest() = check("rest")

    /** The last of five segments: a narrow lens at an end of the track. */
    @Test
    fun pressedFiveAtTheEnd() = check("pressed-five", tag = "five", segment = 4, count = 5)

    /** Between the two halves of a wide capsule's track. */
    @Test
    fun pressedIcons() = check("pressed-icons", tag = "icons", segment = 2, count = 4)

    @Test
    fun pressedRightToLeft() = check("pressed-rtl", tag = "rtl", segment = 0, count = 3)

    private fun check(state: String, tag: String? = null, segment: Int = 0, count: Int = 1) {
        rule.mainClock.autoAdvance = false
        rule.setContent { Scene() }
        rule.mainClock.advanceTimeBy(500)
        if (tag != null) rule.press(tag, segment, count)
        Goldens.check("segmented-$name-variants-$state", rule.capture("scene"))
    }

    @Composable
    private fun Scene() {
        val ink = if (dark) Color.White else Color.Black
        val width = Modifier.padding(horizontal = 16.dp).fillMaxWidth()
        Column(
            Modifier.size(360.dp, 300.dp).background(page(dark)).testTag("scene"),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LiquidGlassSegmentedControl(1, {}, listOf("Day", "Week"), darkTheme = dark)
                LiquidGlassSegmentedControl(0, {}, listOf("Off", "On"), enabled = false, darkTheme = dark)
            }
            LiquidGlassSegmentedControl(
                1, {}, listOf("All", "New", "Hot", "Top", "Mine"),
                modifier = width.testTag("five"), darkTheme = dark, accentColor = accent(dark),
            )
            LiquidGlassSegmentedControl(
                1, {}, count = 4,
                modifier = width.testTag("icons"), darkTheme = dark, accentColor = accent(dark),
            ) { index ->
                Canvas(Modifier.size(20.dp)) {
                    val line = Stroke(2.5.dp.toPx())
                    when (index) {
                        0 -> drawCircle(ink, radius = size.minDimension / 2.4f, style = line)
                        1 -> drawRect(ink, Offset(size.width * 0.12f, size.height * 0.12f), size * 0.76f, style = line)
                        2 -> drawCircle(ink, radius = size.minDimension / 2.4f)
                        else -> drawRect(ink, Offset(size.width * 0.12f, size.height * 0.12f), size * 0.76f)
                    }
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LiquidGlassSegmentedControl(
                    0, {}, listOf("First", "Second", "Third"),
                    modifier = width.testTag("rtl"), darkTheme = dark, accentColor = accent(dark),
                )
            }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("light", false), arrayOf("dark", true))
    }
}
