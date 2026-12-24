package io.github.kizaki_r.liquidglass

import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.math.pow

/** The limits behind the legibility option and the mapping of the system settings. The shader needs a device. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LegibilityTest {

    @get:Rule
    val rule = createComposeRule()

    private val noPill = Color.Transparent
    private val lightPanel = Color(0xFFFAFAFA)
    private val darkPanel = Color(0xFF121214)
    private val labels = listOf(
        Color.Black, Color(0xFF1D1B20), Color(0xFF49454F), Color.White, Color(0xFFE6E0E9), Color(0xFFCAC4D0)
    )

    private fun contrast(a: Float, b: Float) = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)

    private fun legibility(ratio: Float, label: Color = Color.Unspecified) =
        LiquidGlassLegibility(minContrast = ratio, labelColor = label)

    @Test
    fun offByDefault() {
        assertNull(glassTone(LiquidGlassDefaults.style(false).legibility, false, lightPanel, noPill))
        assertNull(glassTone(LiquidGlassDefaults.clearStyle(true).legibility, true, darkPanel, noPill))
    }

    @Test
    fun limitsReachTheAskedContrast() {
        for (label in labels) for (ratio in listOf(3f, 4.5f)) {
            val panel = if (label.luminance() < 0.2f) lightPanel else darkPanel
            val tone = glassTone(legibility(ratio, label), false, panel, noPill)!!
            val limit = if (tone.floor > 0f) tone.floor else tone.ceiling
            assertTrue("$label $ratio -> $limit", contrast(label.luminance(), limit) >= ratio - 0.01f)
        }
    }

    @Test
    fun thePanelDecidesTheSide() {
        val dark = glassTone(legibility(4.5f, Color.Black), false, lightPanel, noPill)!!
        assertTrue(dark.floor > 0f && dark.ceiling == 1f)
        val light = glassTone(legibility(4.5f, Color.White), false, darkPanel, noPill)!!
        assertTrue(light.floor == 0f && light.ceiling < 1f)
    }

    @Test
    fun aMidToneLabelKeepsALightBarLight() {
        // This blue stands out more against black than against white, which must not turn a light bar dark.
        val blue = legibility(4.5f, Color(0xFF007AFF))
        val onLight = glassTone(blue, false, lightPanel, noPill)!!
        assertEquals(GlassTone(floor = 1f), onLight)
        val onDark = glassTone(blue, true, darkPanel, noPill)!!
        assertTrue(onDark.floor == 0f && onDark.ceiling < 0.05f)
    }

    @Test
    fun unspecifiedLabelFollowsTheTheme() {
        assertEquals(
            glassTone(legibility(4.5f, Color.Black), false, lightPanel, noPill),
            glassTone(legibility(4.5f), false, lightPanel, noPill)
        )
        assertEquals(
            glassTone(legibility(4.5f, Color.White), true, darkPanel, noPill),
            glassTone(legibility(4.5f), true, darkPanel, noPill)
        )
    }

    @Test
    fun limitsHoldUnderTheRestingPillToo() {
        for (dark in listOf(false, true)) {
            val pill = LiquidGlassDefaults.colors(dark).restingPillColor
            val label = if (dark) Color.White else Color.Black
            val tone = glassTone(legibility(4.5f), dark, if (dark) darkPanel else lightPanel, pill)!!
            val limit = if (dark) tone.ceiling else tone.floor
            // The pill over gray glass at the limit, blended the way the screen does it.
            val encoded = pill.red * pill.alpha + limit.pow(1f / 2.2f) * (1f - pill.alpha)
            val underPill = encoded.pow(2.2f)
            assertTrue("dark=$dark $underPill", contrast(label.luminance(), underPill) >= 4.45f)
        }
    }

    @Test
    fun aContrastNobodyCanReachStaysInRange() {
        val pill = Color.Black.copy(alpha = 0.5f)
        val tone = glassTone(legibility(21f, Color(0xFF777777)), false, lightPanel, pill)!!
        assertTrue(tone.floor in 0f..1f && tone.ceiling in 0f..1f)
    }

    @Test
    fun withoutShaderThePanelGetsOpaqueEnoughForTheWorstContent() {
        for (dark in listOf(false, true)) {
            val colors = LiquidGlassDefaults.clearStyle(dark).colors
            val label = if (dark) Color.White else Color.Black
            val tone = glassTone(legibility(7f), dark, colors.panelColor, noPill)!!
            val alpha = tone.surfaceAlpha(colors.panelColor)
            assertTrue(alpha >= colors.panelColor.alpha)
            val worst = if (dark) 1f else 0f
            val result = (colors.panelColor.red * alpha + worst * (1f - alpha)).pow(2.2f)
            assertTrue("dark=$dark alpha=$alpha", contrast(label.luminance(), result) >= 6.8f)
        }
    }

    @Test
    fun aPanelThatIsOpaqueEnoughIsLeftAlone() {
        val colors = LiquidGlassDefaults.colors(false)
        val tone = glassTone(legibility(4.5f), false, colors.panelColor, colors.restingPillColor)!!
        assertEquals(colors.panelColor.alpha, tone.surfaceAlpha(colors.panelColor), 0.0001f)
    }

    @Test
    fun nothingAskedMeansNothingChanged() {
        val style = LiquidGlassDefaults.style(false)
        assertEquals(style, style.adaptedTo(LiquidGlassSystemSettings()))
    }

    @Test
    fun moreContrastMeansMoreOpaqueGlassAndAStrongerEdge() {
        val style = LiquidGlassDefaults.style(false)
        val half = style.adaptedTo(LiquidGlassSystemSettings(contrast = 0.5f))
        val full = style.adaptedTo(LiquidGlassSystemSettings(contrast = 1f))
        assertEquals(0.9f, half.colors.panelColor.alpha, 0.01f)
        assertEquals(1f, full.colors.panelColor.alpha, 0.01f)
        assertTrue(full.edge.outlineAlpha > half.edge.outlineAlpha && half.edge.outlineAlpha > 0f)
        assertEquals(style.motion, full.motion)
    }

    @Test
    fun removedAnimationsMeanNoStretchAndNoRubberBand() {
        val style = LiquidGlassDefaults.style(true)
        val still = style.adaptedTo(LiquidGlassSystemSettings(removeAnimations = true))
        assertEquals(0f, still.motion.jellyStretchX, 0f)
        assertEquals(0f, still.motion.jellyStretchY, 0f)
        assertEquals(0.dp, still.metrics.maxRubberBand)
        assertEquals(style.colors, still.colors)
    }

    @Test
    fun systemSettingsFollowTheAnimatorScale() {
        val resolver = ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver
        var settings = LiquidGlassSystemSettings()
        rule.setContent { settings = rememberLiquidGlassSystemSettings() }
        rule.waitForIdle()
        assertEquals(false, settings.removeAnimations)

        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        resolver.notifyChange(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), null)
        // The observer is called through the main looper.
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
        assertEquals(true, settings.removeAnimations)
    }

    @Test
    fun theBarWorksWithLegibilityOn() {
        var selected by mutableIntStateOf(0)
        val style = LiquidGlassDefaults.clearStyle(false)
            .copy(legibility = LiquidGlassLegibility(minContrast = 4.5f))
        rule.setContent {
            LiquidGlassScaffold(
                modifier = Modifier.size(320.dp, 400.dp),
                bar = {
                    LiquidGlassTabBar(
                        selectedIndex = selected,
                        onTabSelected = { selected = it },
                        tabsCount = 3,
                        darkTheme = false,
                        style = style,
                        modifier = Modifier.align(Alignment.BottomCenter).width(316.dp),
                    ) {
                        repeat(3) { i -> LiquidGlassTab(Modifier.testTag("tab$i")) { Box(Modifier.size(20.dp)) } }
                    }
                },
            ) { Box(Modifier.fillMaxSize()) }
        }
        rule.onNodeWithTag("tab2").performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(2, selected)
        rule.onNodeWithTag("tab2").assertIsSelected()
    }
}
