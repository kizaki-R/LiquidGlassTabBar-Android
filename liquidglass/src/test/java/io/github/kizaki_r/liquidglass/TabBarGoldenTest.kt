package io.github.kizaki_r.liquidglass

import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the tab bar looks like: at rest, on the way up, and pressed at each end and in the middle, over a background
 * with enough edges and colors to show the blur and the lens. See [Goldens] for how to record.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// SDK 35: the host compiler of SDK 33 rejects AGSL's `content.eval`, so the lens cannot be drawn there.
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class TabBarGoldenTest(private val name: String, private val dark: Boolean, private val clear: Boolean) {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rest() = check("rest")

    /** Six frames after the finger went down, while the lens is still growing. */
    @Test
    fun lifting() = check("lifting", press = 1, millis = 96)

    @Test
    fun pressedLeft() = check("pressed-left", press = 0)

    @Test
    fun pressedMiddle() = check("pressed-middle", press = 1)

    @Test
    fun pressedRight() = check("pressed-right", press = 2)

    private fun check(state: String, press: Int? = null, millis: Long = 1_500) {
        // Time only moves when told to, so every run stops the springs at the same frame.
        rule.mainClock.autoAdvance = false
        rule.setContent { Scene() }
        rule.mainClock.advanceTimeBy(500)
        if (press != null) {
            rule.onNodeWithTag("bar").performTouchInput {
                val padding = 8.dp.toPx()
                down(Offset(padding + (press + 0.5f) * (width - 2 * padding) / Tabs, height / 2f))
            }
            rule.mainClock.advanceTimeBy(millis)
        }
        Goldens.check("tabbar-$name-$state", rule.capture("scene"))
    }

    @Composable
    private fun Scene() {
        val ink = if (dark) Color.White else Color.Black
        LiquidGlassScaffold(
            modifier = Modifier.size(360.dp, 112.dp).testTag("scene"),
            bar = {
                LiquidGlassTabBar(
                    selectedIndex = 0,
                    onTabSelected = {},
                    tabsCount = Tabs,
                    darkTheme = dark,
                    style = if (clear) LiquidGlassDefaults.clearStyle(dark) else LiquidGlassDefaults.style(dark),
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp).testTag("bar"),
                ) {
                    listOf("Home", "Search", "Library").forEach { label ->
                        LiquidGlassTab {
                            Canvas(Modifier.size(18.dp)) { drawCircle(ink, style = Stroke(3.dp.toPx())) }
                            BasicText(label, style = TextStyle(color = ink, fontSize = 11.sp))
                        }
                    }
                }
            },
        ) { Background() }
    }

    /** Color bands, discs and hairlines: hard edges that blur, refraction and color fringes show up on. */
    @Composable
    private fun Background() {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(if (dark) Color(0xFF101418) else Color(0xFFF2F4F8))
            val bands = listOf(0xFFE5484D, 0xFFF5A524, 0xFF30A46C, 0xFF0091FF, 0xFF8E4EC6)
            val band = size.width / bands.size
            bands.forEachIndexed { i, color ->
                drawRect(Color(color), Offset(i * band, size.height * 0.34f), Size(band * 0.6f, size.height * 0.32f))
            }
            for (i in 0..8) {
                drawCircle(
                    if (i % 2 == 0) Color(0xFFFFD60A) else Color(0xFF00C7BE),
                    radius = 9.dp.toPx(),
                    center = Offset(i * size.width / 8, if (i % 2 == 0) size.height * 0.24f else size.height * 0.76f),
                )
            }
            val line = if (dark) Color.White else Color.Black
            var x = 0f
            while (x < size.width) {
                drawLine(line, Offset(x, 0f), Offset(x + 24.dp.toPx(), size.height), 1.dp.toPx())
                x += 36.dp.toPx()
            }
        }
    }

    companion object {
        private const val Tabs = 3

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun styles(): List<Array<Any>> = listOf(
            arrayOf("light", false, false),
            arrayOf("dark", true, false),
            arrayOf("light-clear", false, true),
            arrayOf("dark-clear", true, true),
        )
    }
}
