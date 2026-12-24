package io.github.kizaki_r.liquidglass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.TypedValue
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Ways of using the bar that used to fail, and the versions without blur or lens. The tests that draw the bar with
 * native graphics stay below API 33: Robolectric's copy of Skia cannot compile the glow shader used from there on.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RobustnessTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var selected by mutableIntStateOf(0)

    /** Runs the draw pass, as a screen would. */
    private fun draw(window: () -> Window = { rule.activity.window }) {
        rule.waitForIdle()
        rule.runOnUiThread {
            val view = window().decorView
            view.draw(Canvas(Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)))
        }
    }

    private fun showScaffold() = rule.setContent {
        LiquidGlassScaffold(
            modifier = Modifier.size(320.dp, 400.dp),
            bar = {
                LiquidGlassTabBar(
                    selectedIndex = selected,
                    onTabSelected = { selected = it },
                    tabsCount = 3,
                    darkTheme = false,
                    modifier = Modifier.align(Alignment.BottomCenter).width(316.dp),
                ) { repeat(3) { i -> LiquidGlassTab(Modifier.testTag("tab$i")) { Box(Modifier.size(20.dp)) } } }
            },
        ) { Box(Modifier.fillMaxSize()) }
    }

    private fun drawsAndSelects() {
        showScaffold()
        draw()
        rule.onNodeWithTag("tab2").performTouchInput { click() }
        draw()
        rule.runOnIdle { assertEquals(2, selected) }
    }

    @Test
    @Config(qualifiers = "w640dp-h480dp")
    fun `a bar widened under the finger still picks the slot the finger is over`() {
        var width by mutableStateOf(240.dp)
        rule.setContent {
            LiquidGlassScaffold(
                modifier = Modifier.size(600.dp, 400.dp),
                bar = {
                    LiquidGlassTabBar(
                        selectedIndex = selected,
                        onTabSelected = { selected = it },
                        tabsCount = 4,
                        darkTheme = false,
                        modifier = Modifier.align(Alignment.BottomStart).width(width).testTag("bar"),
                    ) { repeat(4) { LiquidGlassTab { Box(Modifier.size(20.dp)) } } }
                },
            ) { Box(Modifier.fillMaxSize()) }
        }
        fun TouchInjectionScope.slot(index: Int): Offset {
            val padding = 8.dp.toPx()
            return Offset(padding + (index + 0.5f) * (this.width - 2 * padding) / 4, height / 2f)
        }

        rule.onNodeWithTag("bar").performTouchInput { down(slot(0)) }
        width = 480.dp // what rotating or unfolding does to an activity that is not recreated
        rule.waitForIdle()
        rule.onNodeWithTag("bar").performTouchInput {
            moveTo(slot(2))
            up()
        }

        rule.runOnIdle { assertEquals(2, selected) }
    }

    // These run the code paths of each version; Robolectric says nothing about how the picture looks there.
    // Native graphics needs Android 8 or later.
    @Test
    @Config(sdk = [24])
    @GraphicsMode(GraphicsMode.Mode.LEGACY)
    fun `draws and selects on Android 7`() = drawsAndSelects()

    @Test
    @Config(sdk = [28])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `draws and selects on Android 9`() = drawsAndSelects()

    @Test
    @Config(sdk = [30])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `draws and selects on Android 11`() = drawsAndSelects()

    @Test
    @Config(sdk = [32])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `draws and selects on Android 12`() = drawsAndSelects()

    @Test
    @Config(sdk = [32])
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a bar in a dialog opened from the recorded content draws`() {
        rule.setContent {
            val backdrop = rememberLayerBackdrop()
            Box(Modifier.layerBackdrop(backdrop).size(320.dp, 400.dp)) {
                Dialog(onDismissRequest = {}) {
                    LiquidGlassTabBar(
                        selectedIndex = 0,
                        onTabSelected = {},
                        tabsCount = 3,
                        backdrop = backdrop,
                        darkTheme = false,
                        modifier = Modifier.width(280.dp).testTag("bar"),
                    ) { repeat(3) { LiquidGlassTab { Box(Modifier.size(20.dp)) } } }
                }
            }
        }
        draw { checkNotNull(ShadowDialog.getLatestDialog().window) }
        rule.onNodeWithTag("bar").assertExists()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `what the scaffold records has the window background where content draws none`() {
        lateinit var recorded: LayerBackdrop
        rule.activity.setTheme(android.R.style.Theme_Material_Light_NoActionBar)
        rule.setContent {
            LiquidGlassScaffold(
                modifier = Modifier.size(100.dp),
                bar = { recorded = LocalLiquidGlassBackdrop.current as LayerBackdrop },
            ) { Box(Modifier.size(20.dp).background(Color.Red)) }
        }
        draw()
        val pixels = runBlocking { recorded.graphicsLayer.toImageBitmap() }.toPixelMap()
        val value = TypedValue()
        rule.activity.theme.resolveAttribute(android.R.attr.windowBackground, value, true)

        assertEquals(Color.Red, pixels[5, 5])
        assertEquals(Color(value.data), pixels[pixels.width - 5, pixels.height - 5])
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a background color given to the scaffold is recorded instead`() {
        lateinit var recorded: LayerBackdrop
        rule.setContent {
            LiquidGlassScaffold(
                modifier = Modifier.size(100.dp),
                bar = { recorded = LocalLiquidGlassBackdrop.current as LayerBackdrop },
                backgroundColor = Color.Blue,
            ) { Box(Modifier.size(20.dp).background(Color.Red)) }
        }
        draw()
        val pixels = runBlocking { recorded.graphicsLayer.toImageBitmap() }.toPixelMap()

        assertEquals(Color.Red, pixels[5, 5])
        assertEquals(Color.Blue, pixels[pixels.width - 5, pixels.height - 5])
    }

    @Test
    @Config(qualifiers = "night")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a light window background is not recorded in dark mode`() {
        lateinit var recorded: LayerBackdrop
        rule.activity.setTheme(android.R.style.Theme_Material_Light_NoActionBar)
        rule.setContent {
            LiquidGlassScaffold(
                modifier = Modifier.size(100.dp),
                bar = { recorded = LocalLiquidGlassBackdrop.current as LayerBackdrop },
            ) { Box(Modifier.size(20.dp).background(Color.Red)) }
        }
        draw()
        val pixels = runBlocking { recorded.graphicsLayer.toImageBitmap() }.toPixelMap()

        assertEquals(Color.Red, pixels[5, 5])
        assertEquals(0f, pixels[pixels.width - 5, pixels.height - 5].alpha)
    }
}
