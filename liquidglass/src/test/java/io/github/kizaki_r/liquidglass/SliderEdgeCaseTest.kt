package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Values and ranges an app can hand over by accident (0f / 0f while a track has no length yet, a range given
 * backwards), and the keyboard used while the thumb is still on its way to a tapped spot.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SliderEdgeCaseTest {

    @get:Rule
    val rule = createComposeRule()

    private var value by mutableFloatStateOf(0f)
    private val changes = mutableListOf<Float>()
    private var inputModeManager: InputModeManager? = null

    private fun show(start: Float = 0f, range: ClosedFloatingPointRange<Float> = 0f..1f) {
        value = start
        rule.setContent {
            inputModeManager = LocalInputModeManager.current
            Box(Modifier.size(320.dp, 300.dp)) {
                LiquidGlassSlider(
                    value = value,
                    onValueChange = { changes += it; value = it },
                    modifier = Modifier.width(300.dp).testTag("slider"),
                    valueRange = range,
                    darkTheme = false,
                )
            }
        }
        rule.waitForIdle()
    }

    private fun slider() = rule.onNodeWithTag("slider")

    private fun thumb() = rule.onNodeWithTag(SliderThumbTestTag, useUnmergedTree = true).fetchSemanticsNode()

    private fun px(dp: Float) = with(rule.density) { dp.dp.toPx() }

    private val travel get() = px(300f - 2 * 4f - 38f)

    private fun x(fraction: Float) = px(4f + 19f) + fraction * travel

    private fun thumbFraction(): Float {
        val left = slider().fetchSemanticsNode().positionInRoot.x
        val thumb = thumb()
        return (thumb.positionInRoot.x + thumb.size.width / 2f - left - x(0f)) / travel
    }

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    @Test
    fun aValueThatIsNotANumberIsShownAtTheStart() {
        // 0f / 0f, e.g. position / duration of a player that has nothing loaded yet.
        show(start = Float.NaN)
        assertEquals(0f, thumbFraction(), 0.01f)
        val info = slider().fetchSemanticsNode().config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
        assertEquals(0f, info!!.current, 0f)
    }

    @Test
    fun aRangeGivenBackwardsDoesNotCrashWhenAccessibilityReadsIt() {
        show(start = 0.5f, range = 1f..0f)
        // Reading the semantics is what a screen reader or content capture does.
        slider().fetchSemanticsNode().config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
        thumb()
    }

    @Test
    fun aRangeWithoutLengthShowsTheStartAndReportsNothing() {
        show(start = 5f, range = 5f..5f)
        assertEquals(0f, thumbFraction(), 0.01f)
        slider().performTouchInput {
            down(Offset(x(0f), px(24f)))
            moveTo(Offset(x(0.6f), px(24f)))
            up()
        }
        settle()
        assertEquals(emptyList<Float>(), changes)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun aKeyPressedWhileTheThumbGlidesToATapLetsTheLensSettle() {
        show()
        rule.runOnUiThread { inputModeManager!!.requestInputMode(InputMode.Keyboard) }
        slider().performSemanticsAction(SemanticsActions.RequestFocus)
        rule.waitForIdle()
        val resting = thumb().boundsInRoot.width

        rule.mainClock.autoAdvance = false
        slider().performTouchInput {
            down(Offset(x(0.75f), px(24f)))
            up()
        }
        // The thumb is on its way as a lens.
        rule.mainClock.advanceTimeBy(64)
        assertTrue("gliding as a lens", thumb().boundsInRoot.width > resting * 1.05f)
        slider().performKeyInput { keyDown(Key.DirectionRight) }
        rule.mainClock.advanceTimeBy(32)
        slider().performKeyInput { keyUp(Key.DirectionRight) }
        rule.mainClock.autoAdvance = true
        settle()

        assertEquals("the key took the value on", 0.76f, value, 0.005f)
        assertEquals("settled", resting, thumb().boundsInRoot.width, 0.5f)
    }
}
