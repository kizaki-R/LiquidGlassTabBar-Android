package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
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
 * The control has to agree with the app about which segment is chosen, and leave scrolling to the list around it.
 * The capsule is found by its test tag; "slot" below is counted from the left, from where the capsule really is.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SegmentedControlTest {

    @get:Rule
    val rule = createComposeRule()

    private var selected by mutableIntStateOf(0)
    private var count by mutableIntStateOf(3)
    private var enabled by mutableStateOf(true)
    private val selections = mutableListOf<Int>()
    private val scroll = ScrollState(0)

    private val isSegment = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    private var pressGlow = 0f

    @Composable
    private fun Control(modifier: Modifier, onSelected: (Int) -> Unit) {
        val style = LiquidGlassDefaults.segmentedControlStyle(darkTheme = false)
        LiquidGlassSegmentedControl(
            selectedIndex = selected,
            onSelectedIndexChange = { selections += it; onSelected(it) },
            count = count,
            modifier = modifier.width(306.dp).testTag("control"),
            enabled = enabled,
            darkTheme = false,
            style = style.copy(glassColors = style.glassColors.copy(pressGlow = pressGlow)),
        ) { Box(Modifier.size(20.dp)) }
    }

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        floating: Boolean = false,
        inList: Boolean = false,
        onSelected: (Int) -> Unit = { selected = it },
    ) = rule.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            when {
                floating -> LiquidGlassScaffold(
                    modifier = Modifier.size(320.dp, 400.dp),
                    bar = { Control(Modifier.align(Alignment.BottomCenter), onSelected) },
                ) { Box(Modifier.fillMaxSize()) }

                inList -> Column(Modifier.size(320.dp, 400.dp).verticalScroll(scroll)) {
                    Box(Modifier.height(200.dp))
                    Control(Modifier, onSelected)
                    // Little enough that a fling cannot take the control out of view.
                    Box(Modifier.height(250.dp))
                }

                else -> Box(Modifier.size(320.dp, 400.dp)) { Control(Modifier, onSelected) }
            }
        }
    }

    private fun controlBounds(): Rect = rule.onNodeWithTag("control").fetchSemanticsNode().boundsInRoot

    /** Middle of a slot, in the control's own coordinates. */
    private fun slotCenter(slot: Int): Offset {
        val control = controlBounds()
        val inset = with(rule.density) { 3.dp.toPx() }
        return Offset(inset + (slot + 0.5f) * (control.width - 2 * inset) / count, control.height / 2)
    }

    private fun tap(slot: Int) {
        val at = slotCenter(slot)
        rule.onNodeWithTag("control").performTouchInput { down(at); up() }
        rule.waitForIdle()
    }

    private fun drag(from: Int, to: Int) {
        val a = slotCenter(from)
        val b = slotCenter(to)
        rule.onNodeWithTag("control").performTouchInput {
            down(a)
            for (step in 1..10) moveTo(a + (b - a) * (step / 10f), delayMillis = 16)
            up()
        }
        rule.waitForIdle()
    }

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    /** The capsule, relative to the control. */
    private fun thumb(): Rect {
        val control = controlBounds()
        return rule.onNodeWithTag(SegmentThumbTestTag).fetchSemanticsNode().boundsInRoot
            .translate(-control.left, -control.top)
    }

    /** Which slot the capsule is resting on. */
    private fun thumbSlot(): Int {
        settle()
        return (thumb().center.x / controlBounds().width * count).toInt()
    }

    private fun segment(index: Int) = rule.onAllNodes(isSegment)[index]

    private fun activate(index: Int) {
        segment(index).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun assertRestingSize() {
        val inset = with(rule.density) { 3.dp.toPx() }
        assertEquals("width", (controlBounds().width - 2 * inset) / count, thumb().width, 1.5f)
        assertEquals("height", with(rule.density) { 34.dp.toPx() }, thumb().height, 1.5f)
    }

    @Test
    fun tapSelectsOnce() {
        show()
        tap(2)
        assertEquals(2, thumbSlot())
        assertEquals(listOf(2), selections)
        assertRestingSize()
        segment(2).assertIsSelected()
        segment(0).assertIsNotSelected()
    }

    @Test
    fun dragSelectsWhereItEnds() {
        show()
        drag(0, 2)
        assertEquals(2, thumbSlot())
        assertEquals(listOf(2), selections)
        assertRestingSize()
    }

    @Test
    fun choosingTheChosenSegmentReportsNothing() {
        show()
        tap(0)
        activate(0)
        assertEquals(0, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun dragBackToTheSameSegmentReportsNothing() {
        show()
        val a = slotCenter(0)
        val b = slotCenter(1)
        rule.onNodeWithTag("control").performTouchInput { down(a); moveTo(b); moveTo(a); up() }
        assertEquals(0, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun capsuleComesUnderAHeldFinger() {
        show()
        val at = slotCenter(2)
        rule.onNodeWithTag("control").performTouchInput { down(at) }
        settle()
        assertEquals("under the finger", at.x, thumb().center.x, 2f)
        assertTrue("lifted", thumb().height > with(rule.density) { 44.dp.toPx() })
        assertEquals("nothing is chosen before the release", emptyList<Int>(), selections)
        rule.onNodeWithTag("control").performTouchInput { up() }
        assertEquals(2, thumbSlot())
        assertEquals(listOf(2), selections)
        assertRestingSize()
    }

    @Test
    fun capsuleFollowsADraggingFinger() {
        show()
        val a = slotCenter(0)
        val b = slotCenter(1)
        val between = Offset(a.x + (b.x - a.x) * 1.3f, a.y)
        rule.onNodeWithTag("control").performTouchInput { down(a); moveTo(between, delayMillis = 16) }
        settle()
        assertEquals(between.x, thumb().center.x, 2f)
        rule.onNodeWithTag("control").performTouchInput { up() }
        assertEquals("settles on the nearest", 1, thumbSlot())
        assertEquals(listOf(1), selections)
    }

    @Test
    fun capsuleReturnsWhenTheAppRefuses() {
        show(onSelected = {})
        tap(2)
        assertEquals(0, thumbSlot())
        assertEquals(listOf(2), selections)
        tap(2)
        assertEquals("a refused segment can be asked for again", listOf(2, 2), selections)
        segment(0).assertIsSelected()
    }

    @Test
    fun changeMadeByTheAppIsFollowedNotReported() {
        show()
        rule.runOnIdle { selected = 2 }
        assertEquals(2, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
        assertRestingSize()
    }

    @Test
    fun appMayPickAnotherSegment() {
        show(onSelected = { selected = 1 })
        tap(2)
        assertEquals(1, thumbSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun appMayAnswerLate() {
        show(onSelected = {})
        tap(2)
        assertEquals("not answered in time", 0, thumbSlot())
        rule.runOnIdle { selected = 2 }
        assertEquals("answered after all", 2, thumbSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun appMayChangeTheSelectionUnderAHeldFinger() {
        show()
        val at = slotCenter(2)
        rule.onNodeWithTag("control").performTouchInput { down(at) }
        settle()
        rule.runOnIdle { selected = 1 }
        settle()
        assertEquals("stays under the finger", at.x, thumb().center.x, 2f)
        rule.onNodeWithTag("control").performTouchInput { cancel() }
        assertEquals("then goes to what the app chose", 1, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun cancelledGestureSettlesWhereItWas() {
        show()
        val a = slotCenter(0)
        val b = slotCenter(2)
        rule.onNodeWithTag("control").performTouchInput { down(a); moveTo(b, delayMillis = 16); cancel() }
        assertEquals(0, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
        assertRestingSize()
    }

    @Test
    fun disabledIgnoresTouchAndAccessibility() {
        enabled = false
        show()
        tap(2)
        drag(0, 2)
        assertEquals(0, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
        segment(2).assertIsNotEnabled().assertHasNoClickAction()
        segment(0).assertIsSelected()
    }

    @Test
    fun disablingDuringAGestureSettles() {
        show()
        val at = slotCenter(2)
        rule.onNodeWithTag("control").performTouchInput { down(at) }
        settle()
        rule.runOnIdle { enabled = false }
        assertEquals(0, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
        assertRestingSize()
    }

    private fun swipeUp(start: Offset) = rule.onNodeWithTag("control").performTouchInput {
        down(start)
        for (step in 1..10) moveTo(start - Offset(step.toFloat(), step * 12f), delayMillis = 8)
        up()
    }

    @Test
    fun verticalSwipeScrollsTheListAndChangesNothing() {
        show(inList = true)
        swipeUp(slotCenter(2))
        rule.waitForIdle()
        assertTrue("the list scrolled", scroll.value > 0)
        assertEquals(0, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
        assertRestingSize()
    }

    @Test
    fun swipeAfterAShortHoldIsStillAScroll() {
        show(inList = true)
        val at = slotCenter(2)
        rule.onNodeWithTag("control").performTouchInput { down(at) }
        settle()
        rule.onNodeWithTag("control").performTouchInput {
            for (step in 1..10) moveTo(at - Offset(0f, step * 12f), delayMillis = 8)
            up()
        }
        rule.waitForIdle()
        assertTrue("the list scrolled", scroll.value > 0)
        assertEquals(0, thumbSlot())
        assertEquals(emptyList<Int>(), selections)
        assertRestingSize()
    }

    @Test
    fun sidewaysDragInAListSelectsAndDoesNotScroll() {
        show(inList = true)
        val a = slotCenter(0)
        val b = slotCenter(2)
        rule.onNodeWithTag("control").performTouchInput {
            down(a)
            // Sideways first, then wandering up: the control has the gesture by then.
            for (step in 1..10) moveTo(a + (b - a) * (step / 10f) - Offset(0f, step * 9f), delayMillis = 16)
            up()
        }
        rule.waitForIdle()
        assertEquals(0, scroll.value)
        assertEquals(2, thumbSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun tapInAListSelects() {
        show(inList = true)
        tap(1)
        assertEquals(1, thumbSlot())
        assertEquals(listOf(1), selections)
    }

    @Test
    fun rightToLeft() {
        show(direction = LayoutDirection.Rtl)
        assertEquals("the first segment is on the right", 2, thumbSlot())
        tap(0)
        assertEquals(0, thumbSlot())
        assertEquals(listOf(2), selections)
        drag(0, 1)
        assertEquals(1, thumbSlot())
        assertEquals(listOf(2, 1), selections)
    }

    @Test
    fun segmentsAreRadioButtonsInAGroup() {
        show()
        rule.onAllNodes(isSegment).assertCountEquals(3)
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)).assertCountEquals(1)
        segment(0).assertIsSelected().assertIsEnabled().assertHasClickAction()
        segment(1).assertIsNotSelected().assert(isSegment)
    }

    @Test
    fun accessibilityClickSelects() {
        show()
        activate(2)
        assertEquals(2, thumbSlot())
        assertEquals(listOf(2), selections)
        segment(2).assertIsSelected()
        assertRestingSize()
    }

    @Test
    fun accessibilityClickInRightToLeft() {
        show(direction = LayoutDirection.Rtl)
        activate(2)
        assertEquals("the last segment is on the left", 0, thumbSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun accessibilityClickMayBeRefused() {
        show(onSelected = {})
        activate(2)
        assertEquals(0, thumbSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun segmentCountMayChange() {
        show()
        tap(2)
        count = 5
        rule.waitForIdle()
        assertEquals("the capsule stays on its segment", 2, thumbSlot())
        assertRestingSize()
        tap(4)
        assertEquals(4, thumbSlot())
        drag(4, 3)
        assertEquals(3, thumbSlot())
        rule.runOnIdle { count = 2; selected = 1 }
        assertEquals(1, thumbSlot())
        assertRestingSize()
        tap(0)
        assertEquals(0, thumbSlot())
        assertEquals(listOf(2, 4, 3, 0), selections)
    }

    @Test
    fun selectionOutsideTheCountIsKeptOnTheTrack() {
        selected = 4
        show()
        assertEquals(2, thumbSlot())
        rule.onAllNodes(isSegment).assertCountEquals(3)
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun oneSegmentOrNoneDoesNotBreak() {
        count = 1
        show()
        tap(0)
        rule.onNodeWithTag("control").performTouchInput { down(center); moveTo(centerRight); up() }
        assertEquals(0, thumbSlot())
        assertRestingSize()
        rule.runOnIdle { count = 0 }
        rule.waitForIdle()
        rule.onAllNodes(isSegment).assertCountEquals(0)
        rule.runOnIdle { count = 3 }
        tap(2)
        assertEquals(2, thumbSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun floatingControlSelects() {
        show(floating = true)
        tap(2)
        assertEquals(2, thumbSlot())
        drag(2, 1)
        assertEquals(1, thumbSlot())
        assertEquals(listOf(2, 1), selections)
        assertRestingSize()
    }

    @Test
    fun floatingControlWithPressGlowSelects() {
        pressGlow = 1f
        show(floating = true)
        drag(0, 2)
        assertEquals(2, thumbSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun touchAreaIsAtLeast48High() {
        show()
        val minimum = with(rule.density) { 48.dp.toPx() }
        assertEquals(minimum, controlBounds().height, 1f)
        assertEquals(minimum, segment(0).fetchSemanticsNode().boundsInRoot.height, 1f)
    }

    private fun showLabels() = rule.setContent {
        Box(Modifier.size(320.dp, 400.dp)) {
            LiquidGlassSegmentedControl(
                selectedIndex = selected,
                onSelectedIndexChange = { selections += it; selected = it },
                labels = listOf("A", "A much longer one"),
                modifier = Modifier.testTag("control"),
                darkTheme = false,
            )
        }
    }

    /** The merged tree is what accessibility services and tests look at unless asked otherwise. */
    @Test
    fun labelCopyForTheLensIsHidden() {
        showLabels()
        rule.onAllNodes(isSegment).assertCountEquals(2)
        rule.onAllNodesWithText("A").assertCountEquals(1)
        rule.onAllNodesWithText("A much longer one").assertCountEquals(1)
        activate(1)
        assertEquals(1, selected)
    }

    @Test
    fun openWidthGivesEverySegmentTheWidestContent() {
        rule.setContent {
            Box(Modifier.size(320.dp, 400.dp)) {
                LiquidGlassSegmentedControl(
                    selectedIndex = selected,
                    onSelectedIndexChange = { selections += it; selected = it },
                    count = count,
                    modifier = Modifier.testTag("control"),
                    darkTheme = false,
                ) { Box(Modifier.size(width = if (it == 1) 60.dp else 20.dp, height = 20.dp)) }
            }
        }
        val segmentWidth = with(rule.density) { (60.dp + 32.dp).toPx() }
        val inset = with(rule.density) { 3.dp.toPx() }
        assertEquals(count * segmentWidth + 2 * inset, controlBounds().width, 2f)
        for (index in 0 until count) {
            assertEquals(segmentWidth, segment(index).fetchSemanticsNode().boundsInRoot.width, 1f)
        }
        tap(2)
        assertEquals(2, thumbSlot())
        assertRestingSize()
    }

    /** A parent may ask how wide or high the control would like to be before it is measured. */
    @Test
    fun answersIntrinsicSizeQueries() {
        rule.setContent {
            Row(Modifier.width(IntrinsicSize.Max).height(IntrinsicSize.Min).testTag("row")) {
                Control(Modifier) { selected = it }
            }
        }
        assertEquals(with(rule.density) { 48.dp.toPx() }, controlBounds().height, 1f)
    }
}
