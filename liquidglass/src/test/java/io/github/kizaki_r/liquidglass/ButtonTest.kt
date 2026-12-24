package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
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
 * A button reports a click exactly when it should, and never stays grown or leaning afterwards. Its glass has its own
 * test tag: it is what grows and leans inside the touch area.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ButtonTest {

    @get:Rule
    val rule = createComposeRule()

    private var clicks = 0
    private var enabled by mutableStateOf(true)
    private var onClick by mutableStateOf<() -> Unit>({ clicks++ })

    private fun show(
        direction: LayoutDirection = LayoutDirection.Ltr,
        style: (LiquidGlassButtonStyle) -> LiquidGlassButtonStyle = { it },
    ) = rule.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            LiquidGlassScaffold(
                modifier = Modifier.size(320.dp, 400.dp),
                bar = {
                    LiquidGlassButton(
                        onClick = onClick,
                        enabled = enabled,
                        darkTheme = false,
                        style = style(LiquidGlassDefaults.buttonStyle(false)),
                        modifier = Modifier.align(Alignment.Center).testTag("button"),
                    ) {
                        Box(Modifier.size(20.dp).testTag("icon"))
                        Box(Modifier.size(60.dp, 20.dp).testTag("label"))
                    }
                },
            ) { Box(Modifier.fillMaxSize()) }
        }
    }

    private fun bounds(tag: String): Rect =
        rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun surface() = bounds(ButtonSurfaceTestTag)

    private fun settle() {
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
    }

    private fun touch(block: androidx.compose.ui.test.TouchInjectionScope.() -> Unit) {
        rule.onNodeWithTag("button").performTouchInput(block)
        settle()
    }

    private fun assertAtRest(rest: Rect) {
        val now = surface()
        assertEquals("left", rest.left, now.left, 0.5f)
        assertEquals("top", rest.top, now.top, 0.5f)
        assertEquals("right", rest.right, now.right, 0.5f)
        assertEquals("bottom", rest.bottom, now.bottom, 0.5f)
    }

    @Test
    fun tapClicksOnce() {
        show()
        val rest = surface()
        touch { down(center); up() }
        assertEquals(1, clicks)
        assertAtRest(rest)
    }

    @Test
    fun itGrowsWhileHeld() {
        show()
        val rest = surface()
        touch { down(center) }
        assertEquals("the longer side grows by pressGrow", rest.width + 6f, surface().width, 0.5f)
        assertTrue(surface().height > rest.height)
        assertEquals("not clicked before it is released", 0, clicks)
        touch { up() }
        assertEquals(1, clicks)
        assertAtRest(rest)
    }

    @Test
    fun aQuickTapIsStillSeen() {
        show()
        val rest = surface()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("button").performTouchInput { down(center); up() }
        var widest = rest.width
        repeat(20) {
            rule.mainClock.advanceTimeByFrame()
            widest = maxOf(widest, surface().width)
        }
        assertTrue("grew to $widest from ${rest.width}", widest > rest.width + 3f)
        rule.mainClock.autoAdvance = true
        settle()
        assertAtRest(rest)
    }

    @Test
    fun aDragThatStaysInsideStillClicks() {
        show()
        val rest = surface()
        touch { down(center); moveBy(Offset(30f, 0f)) }
        assertTrue("leans toward the finger", surface().center.x > rest.center.x + 1f)
        assertTrue("but only a little", surface().center.x < rest.center.x + 5.5f)
        assertEquals(rest.center.y, surface().center.y, 0.5f)
        touch { up() }
        assertEquals(1, clicks)
        assertAtRest(rest)
    }

    @Test
    fun releaseOutsideCancels() {
        show()
        val rest = surface()
        touch { down(center); moveTo(Offset(center.x, height + 60f)) }
        assertAtRest(rest)
        touch { up() }
        assertEquals(0, clicks)
        assertAtRest(rest)
    }

    @Test
    fun aCancelledGestureSettles() {
        show()
        val rest = surface()
        touch { down(center); moveBy(Offset(20f, 0f)) }
        touch { cancel() }
        assertEquals(0, clicks)
        assertAtRest(rest)
    }

    @Test
    fun anAppThatDoesNothingLeavesTheButtonAtRest() {
        onClick = { clicks++ }
        show()
        val rest = surface()
        touch { down(center); up() }
        touch { down(center); up() }
        assertEquals("it can be asked again", 2, clicks)
        assertAtRest(rest)
    }

    @Test
    fun aNewOnClickFromTheAppIsUsed() {
        show()
        var other = 0
        rule.runOnIdle { onClick = { other++ } }
        touch { down(center); up() }
        assertEquals(0, clicks)
        assertEquals(1, other)
    }

    @Test
    fun disabledDoesNothing() {
        enabled = false
        show()
        rule.onNodeWithTag("button").assertIsNotEnabled()
        val rest = surface()
        touch { down(center); moveBy(Offset(20f, 0f)) }
        assertAtRest(rest)
        touch { up() }
        assertEquals(0, clicks)
        rule.runOnIdle { enabled = true }
        rule.onNodeWithTag("button").assertIsEnabled()
        touch { down(center); up() }
        assertEquals(1, clicks)
    }

    @Test
    fun disabledWhileHeldSettlesAndDoesNotClick() {
        show()
        val rest = surface()
        touch { down(center) }
        rule.runOnIdle { enabled = false }
        settle()
        assertAtRest(rest)
        touch { up() }
        assertEquals(0, clicks)
    }

    @Test
    fun rightToLeft() {
        show(direction = LayoutDirection.Rtl)
        assertTrue("the icon leads from the right", bounds("icon").left > bounds("label").left)
        val rest = surface()
        touch { down(center); moveBy(Offset(30f, 0f)) }
        assertTrue("it leans where the finger is, not mirrored", surface().center.x > rest.center.x + 1f)
        touch { up() }
        assertEquals(1, clicks)
        assertAtRest(rest)
    }

    @Test
    fun aVerticalScrollDoesNotClick() {
        lateinit var scroll: ScrollState
        rule.setContent {
            scroll = rememberScrollState()
            Column(Modifier.size(320.dp, 300.dp).verticalScroll(scroll)) {
                Box(Modifier.height(100.dp))
                LiquidGlassButton(onClick = { clicks++ }, darkTheme = false, modifier = Modifier.testTag("button")) {
                    Box(Modifier.size(60.dp, 20.dp))
                }
                Box(Modifier.height(600.dp))
            }
        }
        val width = surface().width
        rule.onNodeWithTag("button").performTouchInput {
            down(center)
            for (step in 1..10) moveBy(Offset(0f, -12f), delayMillis = 16)
            up()
        }
        settle()
        assertTrue("the list scrolled", rule.runOnIdle { scroll.value } > 0)
        assertEquals(0, clicks)
        rule.onNodeWithTag("button").performScrollTo()
        settle()
        assertEquals("not left grown", width, surface().width, 0.5f)
    }

    @Test
    fun accessibilityClick() {
        show()
        rule.onNodeWithTag("button")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertEquals(1, clicks)
    }

    @OptIn(ExperimentalComposeUiApi::class, androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test
    fun keyboardActivates() {
        lateinit var inputMode: InputModeManager
        rule.setContent {
            inputMode = LocalInputModeManager.current
            LiquidGlassButton(onClick = { clicks++ }, darkTheme = false, modifier = Modifier.testTag("button")) {
                Box(Modifier.size(60.dp, 20.dp))
            }
        }
        rule.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        rule.onNodeWithTag("button").performSemanticsAction(SemanticsActions.RequestFocus)
        rule.onNodeWithTag("button").performKeyInput { pressKey(Key.Enter) }
        settle()
        assertEquals(1, clicks)
    }

    @Test
    fun withoutABackdropItStillWorks() {
        rule.setContent {
            LiquidGlassButton(onClick = { clicks++ }, darkTheme = true, modifier = Modifier.testTag("button")) {
                Box(Modifier.size(60.dp, 20.dp))
            }
        }
        val rest = surface()
        touch { down(center) }
        assertTrue(surface().width > rest.width)
        touch { up() }
        assertEquals(1, clicks)
        assertAtRest(rest)
    }

    @Test
    fun aSmallButtonKeepsItsTouchTarget() {
        show(style = { it.copy(height = 32.dp) })
        rule.onNodeWithTag("button").assertHeightIsEqualTo(48.dp)
        assertEquals(with(rule.density) { 32.dp.toPx() }, surface().height, 0.5f)
        touch { down(Offset(center.x, 2f)); up() }
        assertEquals("the margin around the drawn button is part of it", 1, clicks)
    }

    @Test
    fun aModifierSizeIsFilled() {
        rule.setContent {
            LiquidGlassButton(onClick = {}, darkTheme = false, modifier = Modifier.width(200.dp).height(56.dp)) {}
        }
        assertEquals(with(rule.density) { 200.dp.toPx() }, surface().width, 0.5f)
        assertEquals(with(rule.density) { 56.dp.toPx() }, surface().height, 0.5f)
    }

    @Test
    fun theIconButtonIsRound() {
        rule.setContent {
            Column {
                LiquidGlassIconButton(onClick = { clicks++ }, darkTheme = false, modifier = Modifier.testTag("button")) {
                    Box(Modifier.size(24.dp))
                }
            }
        }
        val size = with(rule.density) { 48.dp.toPx() }
        assertEquals(size, surface().width, 0.5f)
        assertEquals(size, surface().height, 0.5f)
        val rest = surface()
        touch { down(center) }
        assertEquals(rest.width + 6f, surface().width, 0.5f)
        assertEquals("still round", surface().width, surface().height, 0.5f)
        touch { up() }
        assertEquals(1, clicks)
        assertAtRest(rest)
    }

    @Test
    fun theIconButtonTakesASize() {
        rule.setContent {
            LiquidGlassIconButton(onClick = {}, darkTheme = false, modifier = Modifier.size(56.dp)) {
                Box(Modifier.size(24.dp))
            }
        }
        assertEquals(with(rule.density) { 56.dp.toPx() }, surface().width, 0.5f)
        assertEquals(with(rule.density) { 56.dp.toPx() }, surface().height, 0.5f)
    }
}
