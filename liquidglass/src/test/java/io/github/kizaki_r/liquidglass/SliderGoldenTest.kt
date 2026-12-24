package io.github.kizaki_r.liquidglass

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the slider looks like. Top to bottom: over a plain background, with steps over a colorful one, filled from the
 * middle, disabled. The pressed pictures hold the first three at once. See [Goldens] for how to record.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class SliderGoldenTest(private val name: String, private val dark: Boolean) {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rest() = check("rest")

    @Test
    fun lifting() = check("lifting", heldMillis = 96)

    @Test
    fun held() = check("held", heldMillis = 1_500)

    private fun check(state: String, heldMillis: Long = 0) {
        // Time only moves when told to, so every run stops the springs at the same frame.
        rule.mainClock.autoAdvance = false
        rule.setContent { Scene() }
        rule.mainClock.advanceTimeBy(500)
        if (heldMillis > 0) {
            val origin = rule.onNodeWithTag("scene").fetchSemanticsNode().boundsInRoot.topLeft
            val thumbs = rule.onAllNodes(hasTestTag(SliderThumbTestTag), useUnmergedTree = true)
                .fetchSemanticsNodes().take(3).map { it.boundsInRoot.center - origin }
            rule.onNodeWithTag("scene").performTouchInput {
                thumbs.forEachIndexed { pointer, at -> down(pointer, at) }
            }
            rule.mainClock.advanceTimeBy(heldMillis)
        }
        Goldens.check("slider-$name-$state", rule.capture("scene"))
    }

    @Composable
    private fun Scene() {
        Column(Modifier.testTag("scene").width(320.dp)) {
            Row(colorful = false) { LiquidGlassSlider(0.4f, {}, it, darkTheme = dark) }
            Row(colorful = true) { LiquidGlassSlider(0.6f, {}, it, steps = 4, darkTheme = dark) }
            Row(colorful = false) { LiquidGlassSlider(0.2f, {}, it, neutralValue = 0.5f, darkTheme = dark) }
            Row(colorful = false) { LiquidGlassSlider(0.7f, {}, it, enabled = false, darkTheme = dark) }
        }
    }

    @Composable
    private fun Row(colorful: Boolean, slider: @Composable (Modifier) -> Unit) = Box(
        Modifier.size(320.dp, 64.dp).drawBehind {
            drawRect(if (dark) Color.Black else Color.White)
            if (!colorful) return@drawBehind
            val bands = listOf(0xFFE5484D, 0xFFF5A524, 0xFF30A46C, 0xFF0091FF, 0xFF8E4EC6)
            for (i in 0 until 8) {
                drawRect(Color(bands[i % bands.size]), Offset(i * 40.dp.toPx(), 0f), Size(24.dp.toPx(), size.height))
            }
        },
        contentAlignment = Alignment.Center,
    ) { slider(Modifier.padding(horizontal = 16.dp)) }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("light", false), arrayOf("dark", true))
    }
}
