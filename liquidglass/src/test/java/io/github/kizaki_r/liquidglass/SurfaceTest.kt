package io.github.kizaki_r.liquidglass

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SurfaceTest {

    @get:Rule
    val rule = createComposeRule()

    private var pageClicks = 0

    private fun show(rounded: Boolean, onSurface: (outer: Backdrop?, inner: Backdrop?) -> Unit = { _, _ -> }) =
        rule.setContent {
            LiquidGlassScaffold(
                modifier = Modifier.size(320.dp, 400.dp),
                bar = {
                    val outer = LocalLiquidGlassBackdrop.current
                    val style = LiquidGlassDefaults.surfaceStyle(false)
                    LiquidGlassSurface(
                        Modifier.align(Alignment.Center).testTag("surface"),
                        darkTheme = false,
                        style = if (rounded) {
                            style.copy(cornerRadius = 20.dp, edge = LiquidGlassEdge(outlineAlpha = 0.4f, lightAlpha = 0.7f))
                        } else {
                            style
                        },
                    ) {
                        onSurface(outer, LocalLiquidGlassBackdrop.current)
                        Box(Modifier.size(200.dp, 80.dp).testTag("content"))
                    }
                },
            ) { Box(Modifier.fillMaxSize().clickable { pageClicks++ }) }
        }

    @Test
    fun itWrapsItsContentAndIsNotAButton() {
        show(rounded = false)
        rule.onNodeWithTag("content").assertIsDisplayed()
        rule.onNodeWithTag("surface").assertHasNoClickAction()
        val bounds = rule.onNodeWithTag("surface").fetchSemanticsNode().boundsInRoot
        assertEquals(with(rule.density) { 200.dp.toPx() }, bounds.width, 0.5f)
    }

    @Test
    fun touchesDoNotReachThePageBehind() {
        show(rounded = true)
        rule.onNodeWithTag("surface").performTouchInput { down(center); up() }
        rule.waitForIdle()
        assertEquals(0, pageClicks)
        rule.onRoot().performTouchInput { down(topCenter.copy(y = 10f)); up() }
        rule.waitForIdle()
        assertEquals("beside it they do", 1, pageClicks)
    }

    @Test
    fun noGlassOnGlass() {
        var outer: Backdrop? = null
        var inner: Backdrop? = null
        show(rounded = false) { a, b -> outer = a; inner = b }
        rule.waitForIdle()
        assertNotNull(outer)
        assertNull("controls on the surface see no backdrop", inner)
    }

    @Test
    fun theGlassIsMoreOpaqueWhereItCannotBeBlurred() {
        val blurred = LiquidGlassDefaults.surfaceStyle(false).glassColor.alpha
        val sdk = Build.VERSION.SDK_INT
        ReflectionHelpers.setStaticField(Build.VERSION::class.java, "SDK_INT", 30)
        try {
            assertTrue(LiquidGlassDefaults.surfaceStyle(false).glassColor.alpha > blurred)
            assertTrue(LiquidGlassDefaults.buttonStyle(true).glassColor.alpha > 0.85f)
        } finally {
            ReflectionHelpers.setStaticField(Build.VERSION::class.java, "SDK_INT", sdk)
        }
    }

    @Test
    fun withoutABackdropItIsFlat() {
        rule.setContent {
            LiquidGlassSurface(darkTheme = true) { Box(Modifier.size(100.dp, 48.dp).testTag("content")) }
        }
        rule.onNodeWithTag("content").assertIsDisplayed()
    }
}
