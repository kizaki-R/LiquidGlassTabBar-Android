package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The slider has to show the app's value, report only what the user asks for and leave vertical scrolls alone.
 * The thumb is found by its test tag; a "fraction" below is a place on its travel, counted from the left.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SliderTest {

    @get:Rule
    val rule = createComposeRule()

    private var value by mutableFloatStateOf(0f)
    private val changes = mutableListOf<Float>()
    private var finished = 0
    private val scroll = ScrollState(0)
    private var inputModeManager: InputModeManager? = null
    /** Finger travel in px before a drag is one; a grabbed thumb does not count it. */
    private var slop = 0f

    private fun show(
        start: Float = 0f,
        enabled: Boolean = true,
        range: ClosedFloatingPointRange<Float> = 0f..1f,
        steps: Int = 0,
        direction: LayoutDirection = LayoutDirection.Ltr,
        onChange: (Float) -> Unit = { value = it },
    ) {
        value = start
        rule.setContent {
            inputModeManager = LocalInputModeManager.current
            slop = LocalViewConfiguration.current.touchSlop
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Column(Modifier.size(320.dp, 300.dp).verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(100.dp))
                    LiquidGlassSlider(
                        value = value,
                        onValueChange = { changes += it; onChange(it) },
                        modifier = Modifier.width(300.dp).testTag("slider"),
                        enabled = enabled,
                        valueRange = range,
                        steps = steps,
                        onValueChangeFinished = { finished++ },
                        darkTheme = false,
                    )
                    Box(Modifier.height(600.dp))
                }
            }
        }
        rule.waitForIdle()
    }

    private fun slider() = rule.onNodeWithTag("slider")

    private fun thumb() = rule.onNodeWithTag(SliderThumbTestTag, useUnmergedTree = true).fetchSemanticsNode()

    private fun px(dp: Float) = with(rule.density) { dp.dp.toPx() }

    /** Width of the thumb's travel: the track is inset 4 dp on each side and the thumb is 38 dp wide. */
    private val travel get() = px(300f - 2 * 4f - 38f)

    /** Touch position (slider coordinates) of the thumb's center at [fraction] of its travel. */
    private fun x(fraction: Float) = px(4f + 19f) + fraction * travel

    private val middle get() = px(24f)

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    /** Where the thumb really is, as a fraction of its travel from the left. */
    private fun thumbFraction(): Float {
        // Positions, not bounds: bounds are empty once the list has scrolled the slider away. The thumb is at rest.
        val left = slider().fetchSemanticsNode().positionInRoot.x
        val thumb = thumb()
        return (thumb.positionInRoot.x + thumb.size.width / 2f - left - x(0f)) / travel
    }

    private fun tap(fraction: Float) {
        slider().performTouchInput {
            down(androidx.compose.ui.geometry.Offset(x(fraction), middle))
            up()
        }
        settle()
    }

    /** Down at [from], then ten even moves to [to] (both touch positions in px), then up. */
    private fun dragPx(from: Float, to: Float, lift: Boolean = true) {
        slider().performTouchInput {
            down(androidx.compose.ui.geometry.Offset(from, middle))
            for (step in 1..10) {
                moveTo(androidx.compose.ui.geometry.Offset(from + (to - from) * step / 10f, middle), delayMillis = 16)
            }
            if (lift) up()
        }
        settle()
    }

    private fun drag(from: Float, to: Float) = dragPx(x(from), x(to))

    @Test
    fun tapMovesTheThumbThere() {
        show()
        tap(0.75f)
        assertEquals(0.75f, value, 0.005f)
        assertEquals(1, changes.size)
        assertEquals(1, finished)
        assertEquals(0.75f, thumbFraction(), 0.01f)
    }

    @Test
    fun dragOnTheThumbKeepsTheDistanceToTheFinger() {
        show(start = 0.5f)
        // Grab it 12 px off center and move 100 px: the thumb moves the same, less the touch slop.
        dragPx(x(0.5f) + 12f, x(0.5f) + 112f)
        assertEquals(0.5f + (100f - slop) / travel, value, 0.005f)
        assertEquals(1, finished)
        assertEquals(value, thumbFraction(), 0.01f)
    }

    @Test
    fun dragFromTheTrackBringsTheThumbUnderTheFinger() {
        show(start = 0.1f)
        drag(0.6f, 0.8f)
        assertEquals(0.8f, value, 0.005f)
        assertEquals(1, finished)
        assertEquals(0.8f, thumbFraction(), 0.01f)
    }

    @Test
    fun dragPastAnEndStopsAtIt() {
        show(start = 0.5f)
        dragPx(x(0.5f), x(1f) + 200f)
        assertEquals(1f, value, 0f)
        // The track has settled back, so the thumb is exactly at the end again.
        assertEquals(1f, thumbFraction(), 0.01f)
    }

    @Test
    fun theAppMayRefuse() {
        show(start = 0.3f, onChange = {})
        tap(0.8f)
        assertEquals(listOf(0.8f), changes.map { Math.round(it * 100) / 100f })
        assertEquals(0.3f, thumbFraction(), 0.01f)
        assertEquals(1, finished)
        drag(0.3f, 0.9f)
        assertEquals(0.3f, thumbFraction(), 0.01f)
        assertEquals(2, finished)
    }

    @Test
    fun theAppMayClamp() {
        show(onChange = { value = it.coerceAtMost(0.6f) })
        drag(0f, 1f)
        assertEquals(0.6f, thumbFraction(), 0.01f)
        tap(0.9f)
        assertEquals(0.6f, thumbFraction(), 0.01f)
    }

    @Test
    fun theThumbFollowsTheAppAtOnce() {
        show(start = 0.2f)
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread {
            value = 0.9f
            // Nothing else sends it while the clock is held.
            Snapshot.sendApplyNotifications()
        }
        // Time to recompose and lay out; a spring would still be on its way.
        rule.mainClock.advanceTimeBy(48)
        assertEquals("no glide, no spring", 0.9f, thumbFraction(), 0.01f)
        assertEquals(emptyList<Float>(), changes)
        assertEquals(0, finished)
    }

    @Test
    fun theAppsValueWinsOverAGlide() {
        show(onChange = {})
        rule.mainClock.autoAdvance = false
        slider().performTouchInput { down(androidx.compose.ui.geometry.Offset(x(0.9f), middle)); up() }
        rule.runOnUiThread { value = 0.4f }
        rule.mainClock.autoAdvance = true
        settle()
        assertEquals(0.4f, thumbFraction(), 0.01f)
    }

    @Test
    fun stepsSnap() {
        show(steps = 3)
        tap(0.6f)
        assertEquals(0.5f, value, 0f)
        drag(0.5f, 0.96f)
        assertEquals(1f, value, 0f)
        assertEquals("each new step is reported once", listOf(0.5f, 0.75f, 1f), changes)
        assertEquals(1f, thumbFraction(), 0.01f)
    }

    @Test
    fun otherRange() {
        show(start = -50f, range = -50f..50f)
        tap(0.75f)
        assertEquals(25f, value, 0.5f)
        assertEquals(0.75f, thumbFraction(), 0.01f)
    }

    @Test
    fun disabledDoesNothing() {
        show(start = 0.3f, enabled = false)
        tap(0.8f)
        drag(0.3f, 0.9f)
        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(0.7f) }
        rule.waitForIdle()
        slider().assertIsNotEnabled()
        assertEquals(emptyList<Float>(), changes)
        assertEquals(0, finished)
        assertEquals(0.3f, thumbFraction(), 0.01f)
    }

    @Test
    fun rightToLeft() {
        show(direction = LayoutDirection.Rtl)
        assertEquals("the low end is on the right", 1f, thumbFraction(), 0.01f)
        tap(0.25f)
        assertEquals(0.75f, value, 0.005f)
        assertEquals(0.25f, thumbFraction(), 0.01f)
        drag(0.25f, 0.6f)
        assertEquals(0.4f + slop / travel, value, 0.005f)
    }

    private fun swipeUpFrom(fraction: Float) {
        slider().performTouchInput {
            val from = androidx.compose.ui.geometry.Offset(x(fraction), middle)
            down(from)
            for (step in 1..10) moveTo(from.copy(x = from.x + step * 2f, y = from.y - step * 10f), delayMillis = 16)
            // Rest before lifting, so the list does not fling.
            advanceEventTime(300)
            up()
        }
        settle()
    }

    @Test
    fun verticalScrollFromTheThumbScrollsAndChangesNothing() {
        show(start = 0.5f)
        swipeUpFrom(0.5f)
        assertTrue("the list scrolled", scroll.value > 0)
        assertEquals(emptyList<Float>(), changes)
        assertEquals(0, finished)
        assertEquals(0.5f, thumbFraction(), 0.01f)
    }

    @Test
    fun verticalScrollFromTheTrackScrollsAndChangesNothing() {
        show(start = 0.1f)
        swipeUpFrom(0.8f)
        assertTrue("the list scrolled", scroll.value > 0)
        assertEquals(emptyList<Float>(), changes)
        assertEquals(0, finished)
        assertEquals(0.1f, thumbFraction(), 0.01f)
    }

    @Test
    fun horizontalDragDoesNotScrollTheList() {
        show()
        slider().performTouchInput {
            val from = androidx.compose.ui.geometry.Offset(x(0f), middle)
            down(from)
            moveTo(from.copy(x = x(0.3f)), delayMillis = 16)
            // Once it is a drag, moving up and down stays with the slider.
            moveTo(from.copy(x = x(0.5f), y = middle - 150f), delayMillis = 16)
            up()
        }
        settle()
        assertEquals(0, scroll.value)
        assertTrue(value > 0.3f)
        assertEquals(1, finished)
    }

    @Test
    fun cancelledDragThatChangedTheValueFinishesOnce() {
        show()
        dragPx(x(0f), x(0.5f), lift = false)
        slider().performTouchInput { cancel() }
        settle()
        assertTrue(changes.isNotEmpty())
        assertEquals(1, finished)
    }

    @Test
    fun cancelledPressThatChangedNothingDoesNotFinish() {
        show(start = 0.5f)
        slider().performTouchInput { down(androidx.compose.ui.geometry.Offset(x(0.5f), middle)) }
        settle()
        slider().performTouchInput { cancel() }
        settle()
        assertEquals(emptyList<Float>(), changes)
        assertEquals(0, finished)
    }

    @Test
    fun aPressOnTheThumbChangesNothing() {
        show(start = 0.5f)
        slider().performTouchInput {
            down(androidx.compose.ui.geometry.Offset(x(0.5f) + 15f, middle))
            up()
        }
        settle()
        assertEquals(emptyList<Float>(), changes)
        assertEquals(1, finished)
    }

    private fun assertLiftsAndSettles() {
        val resting = thumb().boundsInRoot.width
        slider().performTouchInput { down(androidx.compose.ui.geometry.Offset(x(0.5f), middle)) }
        settle()
        assertTrue("lifted", thumb().boundsInRoot.width > resting * 1.3f)
        slider().performTouchInput { up() }
        settle()
        assertEquals("settled", resting, thumb().boundsInRoot.width, 0.5f)
    }

    @Test
    fun thumbLiftsWhilePressedAndSettles() {
        show(start = 0.5f)
        assertLiftsAndSettles()
    }

    @Test
    fun thumbSettlesAfterATap() {
        show()
        val resting = thumb().boundsInRoot.width
        tap(0.7f)
        assertEquals(resting, thumb().boundsInRoot.width, 0.5f)
    }

    @Test
    @Config(sdk = [24])
    fun worksOnTheOldestSupportedAndroid() {
        show(start = 0.5f)
        assertLiftsAndSettles()
        drag(0.5f, 0.8f)
        assertEquals(0.8f - slop / travel, value, 0.005f)
    }

    @Test
    fun accessibilityReportsAndSetsProgress() {
        show(start = 20f, range = 0f..100f, steps = 9)
        slider().assertRangeInfoEquals(ProgressBarRangeInfo(20f, 0f..100f, 9))
        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(62f) }
        rule.waitForIdle()
        assertEquals("snapped to the step", listOf(60f), changes)
        assertEquals(1, finished)
        slider().assertRangeInfoEquals(ProgressBarRangeInfo(60f, 0f..100f, 9))
        // The same value again is not a change.
        slider().performSemanticsAction(SemanticsActions.SetProgress) { it(60f) }
        rule.waitForIdle()
        assertEquals(1, finished)
        assertEquals(0.6f, thumbFraction(), 0.01f)
    }

    @OptIn(ExperimentalTestApi::class)
    private fun press(key: Key) {
        slider().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun focus() {
        rule.runOnUiThread { inputModeManager!!.requestInputMode(InputMode.Keyboard) }
        slider().performSemanticsAction(SemanticsActions.RequestFocus)
        rule.waitForIdle()
    }

    @Test
    fun arrowKeysStep() {
        show(start = 0.5f, steps = 3)
        focus()
        press(Key.DirectionRight)
        assertEquals(0.75f, value, 0f)
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        assertEquals(0.25f, value, 0f)
        press(Key.MoveEnd)
        assertEquals(1f, value, 0f)
        assertEquals(4, finished)
        // Already at the end: nothing to report.
        press(Key.DirectionRight)
        assertEquals(4, finished)
    }

    @Test
    fun arrowKeysAreMirroredInRightToLeft() {
        show(start = 0.5f, direction = LayoutDirection.Rtl)
        focus()
        press(Key.DirectionLeft)
        assertEquals(0.51f, value, 0.001f)
    }
}
