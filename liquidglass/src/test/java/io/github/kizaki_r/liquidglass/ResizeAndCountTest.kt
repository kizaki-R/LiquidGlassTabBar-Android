package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A control resized under a finger that stays down (what rotating or unfolding does to an activity that is not
 * recreated), and a bar whose tabs have not arrived yet. The bar's own resize test is in [RobustnessTest].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w640dp-h480dp")
class ResizeAndCountTest {

    @get:Rule
    val rule = createComposeRule()

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    @Test
    fun aSegmentedControlWidenedUnderTheFingerPicksTheSegmentTheFingerIsOver() {
        var width by mutableStateOf(240.dp)
        var selected by mutableIntStateOf(0)
        rule.setContent {
            Box(Modifier.size(600.dp, 400.dp)) {
                LiquidGlassSegmentedControl(
                    selectedIndex = selected, onSelectedIndexChange = { selected = it }, count = 3,
                    modifier = Modifier.width(width).testTag("control"), darkTheme = false,
                ) { Box(Modifier.size(20.dp)) }
            }
        }
        // Middle of a segment: the track is inset by 3 dp, and 1 dp is 1 px here.
        fun slot(index: Int, total: Dp) = Offset(3f + (index + 0.5f) * (total.value - 6f) / 3, 24f)

        rule.onNodeWithTag("control").performTouchInput { down(slot(0, 240.dp)) }
        settle()
        width = 480.dp
        rule.waitForIdle()
        rule.onNodeWithTag("control").performTouchInput { moveTo(slot(1, 480.dp)); up() }
        settle()

        assertEquals(1, selected)
    }

    @Test
    fun aSliderWidenedUnderTheFingerPutsTheThumbUnderTheFinger() {
        var width by mutableStateOf(200.dp)
        var value by mutableFloatStateOf(0f)
        rule.setContent {
            Box(Modifier.size(600.dp, 400.dp)) {
                LiquidGlassSlider(value, { value = it }, Modifier.width(width).testTag("slider"), darkTheme = false)
            }
        }
        rule.onNodeWithTag("slider").performTouchInput { down(Offset(100f, 24f)) }
        settle()
        width = 500.dp
        rule.waitForIdle()
        // The middle of the wider slider's travel: 4 + 19 + 0.5 * (500 - 8 - 38) = 250.
        rule.onNodeWithTag("slider").performTouchInput { moveTo(Offset(250f, 24f)); up() }
        settle()

        assertEquals(0.5f, value, 0.01f)
    }

    @Test
    fun aBarWithoutTabsShowsNothingAndDoesNotCrash() {
        var count by mutableIntStateOf(0)
        var selected by mutableIntStateOf(0)
        rule.setContent {
            LiquidGlassScaffold(
                modifier = Modifier.size(320.dp, 400.dp),
                bar = {
                    LiquidGlassTabBar(
                        selectedIndex = selected, onTabSelected = { selected = it }, tabsCount = count,
                        darkTheme = false,
                        modifier = Modifier.align(Alignment.BottomCenter).width(316.dp),
                    ) { repeat(count) { i -> LiquidGlassTab(Modifier.testTag("tab$i")) { Box(Modifier.size(20.dp)) } } }
                },
            ) { Box(Modifier.fillMaxSize()) }
        }
        settle()
        // The tabs arrive.
        rule.runOnIdle { count = 3 }
        rule.onNodeWithTag("tab2").performTouchInput { down(center); up() }
        settle()
        assertEquals(2, selected)
    }
}
