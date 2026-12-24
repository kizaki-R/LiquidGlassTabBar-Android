package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The bar has to agree with the app about which tab is selected and how many there are.
 * The pill is found by its test tag; "slot" below is worked out from where the pill really is.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TabBarStateTest {

    @get:Rule
    val rule = createComposeRule()

    private var selected by mutableIntStateOf(0)
    private var count by mutableIntStateOf(3)
    private var style by mutableStateOf(LiquidGlassDefaults.style(darkTheme = false))
    private val selections = mutableListOf<Int>()
    private val reselections = mutableListOf<Int>()

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        isSelectable: (Int) -> Boolean = { true },
        onSelected: (Int) -> Unit = { selected = it },
    ) = rule.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            LiquidGlassScaffold(
                modifier = Modifier.size(320.dp, 400.dp),
                bar = {
                    LiquidGlassTabBar(
                        selectedIndex = selected,
                        onTabSelected = { selections += it; onSelected(it) },
                        tabsCount = count,
                        darkTheme = false,
                        style = style,
                        isSelectable = isSelectable,
                        onTabReselected = { reselections += it },
                        modifier = Modifier.align(Alignment.BottomCenter).width(316.dp).testTag("bar"),
                    ) {
                        repeat(count) { i -> LiquidGlassTab(Modifier.testTag("tab$i")) { Box(Modifier.size(20.dp)) } }
                    }
                },
            ) { Box(Modifier.fillMaxSize()) }
        }
    }

    private fun slotCenter(slot: Int): Offset {
        val bar = rule.onNodeWithTag("bar").fetchSemanticsNode().boundsInRoot
        val padding = with(rule.density) { 8.dp.toPx() }
        return Offset(padding + (slot + 0.5f) * (bar.width - 2 * padding) / count, bar.height / 2)
    }

    private fun tap(slot: Int) {
        val at = slotCenter(slot)
        rule.onNodeWithTag("bar").performTouchInput { down(at); up() }
        rule.waitForIdle()
    }

    private fun drag(from: Int, to: Int) {
        val a = slotCenter(from)
        val b = slotCenter(to)
        rule.onNodeWithTag("bar").performTouchInput {
            down(a)
            for (step in 1..10) moveTo(a + (b - a) * (step / 10f), delayMillis = 16)
            up()
        }
        rule.waitForIdle()
    }

    /** Which slot (counted from the left) the pill is resting on. */
    private fun pillSlot(): Int {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val bar = rule.onNodeWithTag("bar").fetchSemanticsNode().boundsInRoot
        val pill = rule.onNodeWithTag(PillTestTag).fetchSemanticsNode().boundsInRoot
        return ((pill.center.x - bar.left) / bar.width * count).toInt()
    }

    @Test
    fun tapSelectsOnce() {
        show()
        tap(2)
        assertEquals(2, pillSlot())
        assertEquals(listOf(2), selections)
        assertEquals(emptyList<Int>(), reselections)
        rule.onNodeWithTag("tab2").assertIsSelected()
        rule.onNodeWithTag("tab0").assertIsNotSelected()
    }

    @Test
    fun dragSelectsWhereItEnds() {
        show()
        drag(0, 2)
        assertEquals(2, pillSlot())
        assertEquals(listOf(2), selections)
    }

    /** The first tap's release waits for the pill to arrive. It must not take the glass away from a finger that is down again. */
    @Test
    fun pressDuringTheGlideKeepsTheGlass() {
        show()
        fun pillWidth() = rule.onNodeWithTag(PillTestTag).fetchSemanticsNode().boundsInRoot.width
        // In small steps: the release also waits for a frame of the view system, which only comes while idle.
        fun pass(millis: Int) = repeat(millis / 50) {
            rule.mainClock.advanceTimeBy(50)
            rule.waitForIdle()
        }
        val resting = pillWidth()
        val first = slotCenter(2)
        val second = slotCenter(1)
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("bar").performTouchInput { down(first); up() }
        pass(100)
        rule.onNodeWithTag("bar").performTouchInput { down(second) }
        pass(1500)
        assertEquals(resting * 1.42f, pillWidth(), resting * 0.05f)
        rule.onNodeWithTag("bar").performTouchInput { up() }
        pass(1500)
        assertEquals(resting, pillWidth(), resting * 0.02f)
    }

    /** The finger has to move the pill that is on screen, not the one from before the change. */
    @Test
    fun aLiftChangedAtRuntimeIsTheOneAFingerGets() {
        show()
        fun pillWidth() = rule.onNodeWithTag(PillTestTag).fetchSemanticsNode().boundsInRoot.width
        // The gesture only starts with the first touch, so there has to be one before the change.
        tap(1)
        tap(0)
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val resting = pillWidth()
        style = style.copy(lens = style.lens.copy(liftScaleX = 1.2f))
        rule.waitForIdle()
        val at = slotCenter(0)
        rule.onNodeWithTag("bar").performTouchInput { down(at) }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        assertEquals(resting * 1.2f, pillWidth(), resting * 0.03f)
        rule.onNodeWithTag("bar").performTouchInput { up() }
        rule.waitForIdle()
        drag(0, 2)
        assertEquals(2, pillSlot())
    }

    @Test
    fun tapOnSelectedTabIsAReselection() {
        show()
        tap(0)
        assertEquals(listOf(0), reselections)
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun dragBackToTheSameTabReportsNothing() {
        show()
        val a = slotCenter(0)
        val b = slotCenter(1)
        rule.onNodeWithTag("bar").performTouchInput { down(a); moveTo(b); moveTo(a); up() }
        assertEquals(0, pillSlot())
        assertEquals(emptyList<Int>(), selections + reselections)
    }

    @Test
    fun pillReachesTabsAddedLater() {
        show()
        tap(2)
        count = 5
        rule.waitForIdle()
        assertEquals("the pill stays on its tab", 2, pillSlot())
        tap(4)
        assertEquals(4, pillSlot())
        assertEquals(listOf(2, 4), selections)
    }

    @Test
    fun pillFollowsWhenTabsAreRemoved() {
        count = 5
        selected = 4
        show()
        rule.runOnIdle { count = 3; selected = 1 }
        assertEquals(1, pillSlot())
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun changeMadeByTheAppIsNotReportedBack() {
        show()
        rule.runOnIdle { selected = 2 }
        assertEquals(2, pillSlot())
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun pillReturnsWhenTheAppRefuses() {
        show(onSelected = {})
        tap(2)
        assertEquals(0, pillSlot())
        assertEquals(listOf(2), selections)
        tap(2)
        assertEquals("a refused tab can be asked for again", listOf(2, 2), selections)
        assertEquals(emptyList<Int>(), reselections)
    }

    @Test
    fun tabsAndSelectionChangeTogether() {
        show()
        rule.runOnIdle { count = 5; selected = 4 }
        assertEquals(4, pillSlot())
        rule.runOnIdle { count = 3; selected = 0 }
        assertEquals(0, pillSlot())
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun appMayAnswerLate() {
        show(onSelected = {})
        tap(2)
        assertEquals("not answered in time", 0, pillSlot())
        rule.runOnIdle { selected = 2 }
        assertEquals("answered after all", 2, pillSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun appMayPickAnotherTab() {
        show(onSelected = { selected = 1 })
        tap(2)
        assertEquals(1, pillSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun skippedSlotIsNotSelected() {
        show(isSelectable = { it != 1 })
        tap(1)
        assertEquals(0, pillSlot())
        assertEquals(emptyList<Int>(), selections + reselections)
        drag(0, 1)
        assertEquals("a drag that ends on it goes on to the next tab", 2, pillSlot())
        assertEquals(listOf(2), selections)
    }

    private fun activate(slot: Int) {
        rule.onNodeWithTag("tab$slot").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    @Test
    fun accessibilityClickSelects() {
        show()
        activate(2)
        assertEquals(2, pillSlot())
        assertEquals(listOf(2), selections)
        activate(2)
        assertEquals(listOf(2), reselections)
        assertEquals(listOf(2), selections)
    }

    @Test
    fun accessibilityClickInRightToLeft() {
        show(direction = LayoutDirection.Rtl)
        activate(2)
        assertEquals("last tab is on the left", 0, pillSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun accessibilityClickMayBeRefused() {
        show(onSelected = {})
        activate(2)
        assertEquals(0, pillSlot())
        assertEquals(listOf(2), selections)
    }

    @Test
    fun skippedSlotHasNoClickAction() {
        show(isSelectable = { it != 1 })
        rule.onNodeWithTag("tab1").assertHasNoClickAction()
        rule.onNodeWithTag("tab2").assertHasClickAction()
    }

    @Suppress("DEPRECATION")
    @Test
    fun oldTabFormStillRunsItsOwnClick() {
        val clicks = mutableListOf<Int>()
        rule.setContent {
            LiquidGlassScaffold(modifier = Modifier.size(320.dp, 400.dp), bar = {
                LiquidGlassTabBar(selected, { selections += it }, tabsCount = 2, darkTheme = false) {
                    repeat(2) { i -> LiquidGlassTab(onClick = { clicks += i }, modifier = Modifier.testTag("tab$i")) {} }
                }
            }) { Box(Modifier.fillMaxSize()) }
        }
        activate(1)
        assertEquals(listOf(1), clicks)
        assertEquals(emptyList<Int>(), selections)
    }

    @Test
    fun rightToLeft() {
        show(direction = LayoutDirection.Rtl)
        assertEquals("first tab is on the right", 2, pillSlot())
        tap(0)
        assertEquals(0, pillSlot())
        assertEquals(listOf(2), selections)
    }
}
