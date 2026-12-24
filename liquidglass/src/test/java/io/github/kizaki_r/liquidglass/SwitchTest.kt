package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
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
 * The switch has to agree with the app about being on or off. Which side the thumb is on, and whether it is lifted,
 * are read from where the thumb really is.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SwitchTest {

    @get:Rule
    val rule = createComposeRule()

    private var checked by mutableStateOf(false)
    private var enabled by mutableStateOf(true)
    private val calls = mutableListOf<Boolean>()

    /**
     * The touch slop of a real phone, 8 dp. The one of the test runtime is twice that, close to the switch's whole
     * travel, and would turn the short drags below into taps.
     */
    @Composable
    private fun PhoneSlop(content: @Composable () -> Unit) {
        val slop = with(rule.density) { 8.dp.toPx() }
        val base = LocalViewConfiguration.current
        val phone = object : ViewConfiguration by base {
            override val touchSlop: Float get() = slop
        }
        CompositionLocalProvider(LocalViewConfiguration provides phone, content = content)
    }

    private fun setPhoneContent(content: @Composable () -> Unit) = rule.setContent { PhoneSlop(content) }

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        onChange: (Boolean) -> Unit = { checked = it },
    ) = setPhoneContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Box(Modifier.size(300.dp, 400.dp), contentAlignment = Alignment.Center) {
                LiquidGlassSwitch(
                    checked = checked,
                    onCheckedChange = { calls += it; onChange(it) },
                    modifier = Modifier.testTag("switch"),
                    enabled = enabled,
                    darkTheme = false,
                )
            }
        }
    }

    // Unmerged, so that it is also found inside a row that merges its children.
    private val switch get() = rule.onNodeWithTag("switch", useUnmergedTree = true)

    private fun px(dp: Float) = with(rule.density) { dp.dp.toPx() }

    /** How far the thumb travels from off to on with the default sizes. */
    private val travel get() = px(20f)

    private fun thumb(): Rect =
        rule.onNodeWithTag(SwitchThumbTestTag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    /** Whether the resting thumb is on the right half of the track; fails if it has not come to rest at an end. */
    private fun thumbIsRight(): Boolean {
        settle()
        val track = switch.fetchSemanticsNode().boundsInRoot
        val thumb = thumb()
        assertEquals("the thumb is lifted", px(36f), thumb.width, 1f)
        val gap = minOf(thumb.left - track.left, track.right - thumb.right)
        assertEquals("the thumb is between the ends", px(2f), gap, 1f)
        return thumb.center.x > track.center.x
    }

    private fun isLifted() = thumb().width > px(36f) * 1.2f

    /** Touch down on the thumb's side, move through the points (dx from there) and, unless told not to, lift. */
    private fun drag(vararg dx: Float, stepMillis: Long = 100, lift: Boolean = true, from: Float = 0.3f) {
        switch.performTouchInput {
            val start = Offset(width * from, height / 2f)
            down(start)
            var x = 0f
            for (target in dx) {
                val first = x
                for (step in 1..5) {
                    x = first + (target - first) * step / 5f
                    moveTo(start + Offset(x, 0f), delayMillis = stepMillis)
                }
            }
            if (lift) up()
        }
        rule.waitForIdle()
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        switch.performTouchInput(block)
        rule.waitForIdle()
    }

    @Test
    fun tapTogglesOnAndOff() {
        show()
        assertEquals(false, thumbIsRight())
        switch.performClick()
        assertEquals(true, thumbIsRight())
        switch.assertIsOn()
        assertEquals(listOf(true), calls)
        switch.performClick()
        assertEquals(false, thumbIsRight())
        switch.assertIsOff()
        assertEquals(listOf(true, false), calls)
    }

    @Test
    fun tapAnywhereOnTheSwitchToggles() {
        show()
        val bounds = switch.fetchSemanticsNode().boundsInRoot
        assertTrue("touch target is at least 48 dp high", bounds.height >= px(48f) - 0.5f)
        for (at in listOf<TouchInjectionScope.() -> Offset>(
            { Offset(1f, 1f) },
            { Offset(width - 1f, height - 1f) },
            { Offset(width / 2f, height / 2f) },
        )) {
            touch { down(at()); up() }
            settle()
        }
        assertEquals(listOf(true, false, true), calls)
    }

    @Test
    fun aWobbleWithinTheSlopIsStillATap() {
        show()
        drag(px(5f))
        assertEquals(true, thumbIsRight())
        assertEquals(listOf(true), calls)
    }

    @Test
    fun heldThumbLiftsAndSettlesAgain() {
        show()
        touch { down(center) }
        rule.mainClock.advanceTimeBy(500)
        assertTrue("lifted while touched", isLifted())
        assertEquals(emptyList<Boolean>(), calls)
        touch { up() }
        assertEquals(true, thumbIsRight())
        assertEquals(listOf(true), calls)
    }

    @Test
    fun thumbFollowsTheFinger() {
        show()
        val resting = thumb().center.x
        drag(travel * 0.5f, lift = false)
        rule.mainClock.advanceTimeBy(500)
        assertEquals(resting + travel * 0.5f, thumb().center.x, 1f)
        assertTrue(isLifted())
        touch { up() }
    }

    @Test
    fun dragToTheOtherEndTurnsOn() {
        show()
        drag(travel * 1.5f)
        assertEquals(true, thumbIsRight())
        assertEquals(listOf(true), calls)
    }

    @Test
    fun slowDragDecidesByWhereItEnds() {
        show()
        drag(travel * 0.45f)
        assertEquals("short of the middle", false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
        drag(travel * 0.6f)
        assertEquals("past the middle", true, thumbIsRight())
        assertEquals(listOf(true), calls)
    }

    @Test
    fun flickDecidesByDirection() {
        show()
        // 9 dp in 20 ms: faster than a flick needs, and not as far as the middle.
        drag(travel * 0.45f, stepMillis = 4)
        assertEquals(true, thumbIsRight())
        drag(-travel * 0.45f, stepMillis = 4, from = 0.7f)
        assertEquals(false, thumbIsRight())
        assertEquals(listOf(true, false), calls)
    }

    @Test
    fun dragAcrossAndBackReportsNothing() {
        show()
        drag(travel * 1.5f, 0f)
        assertEquals(false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
    }

    @Test
    fun onlyTheFinalSideOfADragIsReported() {
        show()
        drag(travel, 0f, travel)
        assertEquals(true, thumbIsRight())
        assertEquals(listOf(true), calls)
    }

    @Test
    fun thumbGoesBackWhenTheAppRefusesATap() {
        show(onChange = {})
        switch.performClick()
        assertEquals(false, thumbIsRight())
        switch.assertIsOff()
        assertEquals(listOf(true), calls)
        switch.performClick()
        settle()
        assertEquals("a refused change can be asked for again", listOf(true, true), calls)
    }

    @Test
    fun thumbGoesBackWhenTheAppRefusesADrag() {
        show(onChange = {})
        drag(travel * 1.5f)
        assertEquals(false, thumbIsRight())
        assertEquals(listOf(true), calls)
    }

    @Test
    fun secondTapTakesAnUnansweredChangeBack() {
        show(onChange = {})
        rule.mainClock.autoAdvance = false
        switch.performClick()
        rule.mainClock.advanceTimeBy(200)
        switch.performClick()
        rule.mainClock.autoAdvance = true
        assertEquals(false, thumbIsRight())
        assertEquals(listOf(true, false), calls)
    }

    @Test
    fun appMayAnswerLate() {
        show(onChange = {})
        switch.performClick()
        assertEquals("not answered in time", false, thumbIsRight())
        rule.runOnIdle { checked = true }
        assertEquals("answered after all", true, thumbIsRight())
        assertEquals(listOf(true), calls)
    }

    @Test
    fun changeMadeByTheAppMovesTheSolidThumb() {
        show()
        rule.mainClock.autoAdvance = false
        checked = true
        repeat(20) {
            rule.mainClock.advanceTimeByFrame()
            assertEquals("the thumb stays solid", px(36f), thumb().width, 1f)
        }
        rule.mainClock.autoAdvance = true
        assertEquals(true, thumbIsRight())
        rule.runOnIdle { checked = false }
        assertEquals(false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
    }

    @Test
    fun disabledIgnoresTouch() {
        enabled = false
        show()
        switch.assertIsNotEnabled()
        switch.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        switch.performClick()
        drag(travel * 1.5f)
        assertEquals(false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
        rule.runOnIdle { enabled = true }
        switch.assertIsEnabled()
        switch.performClick()
        assertEquals(listOf(true), calls)
    }

    @Test
    fun disablingDuringADragPutsTheThumbBack() {
        show()
        drag(travel * 1.5f, lift = false)
        rule.runOnIdle { enabled = false }
        assertEquals(false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
    }

    @Test
    fun cancelledDragSettlesWithoutReporting() {
        show()
        drag(travel * 1.5f, lift = false)
        touch { cancel() }
        assertEquals(false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
    }

    @Test
    fun cancelledTouchSettlesWithoutReporting() {
        show()
        touch { down(center) }
        rule.mainClock.advanceTimeBy(500)
        touch { cancel() }
        assertEquals(false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
    }

    @Test
    fun rightToLeftIsMirrored() {
        show(direction = LayoutDirection.Rtl)
        assertEquals("off is on the right", true, thumbIsRight())
        drag(-travel * 1.5f, from = 0.7f)
        assertEquals("on is on the left", false, thumbIsRight())
        drag(travel * 1.5f)
        assertEquals(true, thumbIsRight())
        switch.performClick()
        assertEquals(false, thumbIsRight())
        assertEquals(listOf(true, false, true), calls)
    }

    @Test
    fun verticalScrollFromTheSwitchScrollsAndChangesNothing() {
        lateinit var scroll: ScrollState
        setPhoneContent {
            scroll = rememberScrollState()
            Column(Modifier.size(300.dp, 400.dp).verticalScroll(scroll)) {
                Box(Modifier.height(200.dp))
                LiquidGlassSwitch(checked, { calls += it; checked = it }, Modifier.testTag("switch"), darkTheme = false)
                Box(Modifier.height(800.dp))
            }
        }
        // Slightly diagonal, as a real scroll is.
        touch {
            down(center)
            for (step in 1..10) moveBy(Offset(1f, -px(12f)), delayMillis = 16)
            up()
        }
        rule.runOnIdle { assertTrue("the list scrolled", scroll.value > 0) }
        assertEquals(false, thumbIsRight())
        assertEquals(emptyList<Boolean>(), calls)
    }

    @Test
    fun accessibilityClickToggles() {
        show()
        switch.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        switch.assertIsOff()
        switch.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(true, thumbIsRight())
        switch.assertIsOn()
        assertEquals(listOf(true), calls)
    }

    @Test
    fun withoutACallbackTheRowAroundItDoesTheToggling() {
        setPhoneContent {
            Row(
                Modifier
                    .width(300.dp)
                    .testTag("row")
                    .toggleable(value = checked, role = Role.Switch) { calls += it; checked = it }
            ) {
                LiquidGlassSwitch(checked, onCheckedChange = null, Modifier.testTag("switch"), darkTheme = false)
            }
        }
        // A tap on the switch itself reaches the row.
        rule.onNodeWithTag("row").performTouchInput { down(Offset(px(30f), height / 2f)); up() }
        rule.onNodeWithTag("row").assertIsOn()
        assertEquals(true, thumbIsRight())
        assertEquals(listOf(true), calls)
        // The switch adds no action or state of its own.
        rule.onNodeWithTag("switch", useUnmergedTree = true)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState))
    }
}
