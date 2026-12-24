package io.github.kizaki_r.liquidglass

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the switch looks like, over a plain background (top row) and a colorful one (bottom row). Left to right: off, on,
 * disabled off, disabled on. The pressed pictures hold the two enabled ones of both rows at once. See [Goldens] for how
 * to record.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// SDK 35: the host compiler of SDK 33 rejects AGSL's `content.eval`, so the lens cannot be drawn there.
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")
class SwitchGoldenTest(private val name: String, private val dark: Boolean) {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rest() = check("rest")

    @Test
    fun restRightToLeft() = check("rest-rtl", direction = LayoutDirection.Rtl)

    /** Six frames after the finger went down, while the lens is still growing. */
    @Test
    fun lifting() = check("lifting", held = true, millis = 96)

    @Test
    fun held() = check("held", held = true)

    /** Both thumbs dragged to the middle of the track. */
    @Test
    fun draggedToMiddle() = check("dragged", held = true, drag = true)

    /** The look without the lens shader (below Android 13), made with the style: the robot has no such system here. */
    @Test
    fun heldWithoutShader() = check("held-no-shader", held = true, shader = false)

    private fun check(
        state: String,
        held: Boolean = false,
        drag: Boolean = false,
        shader: Boolean = true,
        direction: LayoutDirection = LayoutDirection.Ltr,
        millis: Long = 1_500,
    ) {
        // Time only moves when told to, so every run stops the springs at the same frame.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) { Scene(shader) }
        }
        rule.mainClock.advanceTimeBy(500)
        if (held) {
            val origin = rule.onNodeWithTag("scene").fetchSemanticsNode().boundsInRoot.topLeft
            val centers = listOf("off-0", "on-0", "off-1", "on-1").map {
                rule.onNodeWithTag(it, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center - origin
            }
            rule.onNodeWithTag("scene").performTouchInput {
                centers.forEachIndexed { pointer, at -> down(pointer, at) }
            }
            if (drag) {
                rule.mainClock.advanceTimeBy(100)
                // Past any touch slop first, then back to half of the 20 dp the thumb travels.
                for (step in listOf(30.dp, -20.dp)) {
                    rule.onNodeWithTag("scene").performTouchInput {
                        centers.indices.forEach { pointer ->
                            val way = if (pointer % 2 == 0) 1f else -1f
                            updatePointerBy(pointer, Offset(way * step.toPx(), 0f))
                        }
                        move()
                    }
                }
            }
            rule.mainClock.advanceTimeBy(millis)
        }
        Goldens.check("switch-$name-$state", rule.capture("scene"))
    }

    @Composable
    private fun Scene(shader: Boolean) {
        var style = LiquidGlassDefaults.switchStyle(dark)
        if (!shader) {
            style = style.copy(
                lens = style.lens.copy(rimRefraction = 0.dp, dispersion = 0.dp, contentScale = 1f),
                liftedThumbAlpha = style.unrefractedThumbAlpha,
            )
        }
        Column(Modifier.testTag("scene")) {
            repeat(2) { row ->
                Box(
                    Modifier
                        .size(340.dp, 64.dp)
                        .drawBehind {
                            drawRect(if (dark) Color.Black else Color.White)
                            if (row == 0) return@drawBehind
                            val bands = listOf(0xFFE5484D, 0xFFF5A524, 0xFF30A46C, 0xFF0091FF, 0xFF8E4EC6)
                            val band = 40.dp.toPx()
                            var x = 0f
                            var i = 0
                            while (x < size.width) {
                                drawRect(Color(bands[i++ % bands.size]), Offset(x, 0f), Size(band * 0.6f, size.height))
                                x += band
                            }
                            val line = if (dark) Color.White else Color.Black
                            drawRect(line, Offset(0f, size.height / 2f), Size(size.width, 1.dp.toPx()))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for ((tag, checked, enabled) in Switches) {
                            LiquidGlassSwitch(
                                checked = checked,
                                onCheckedChange = {},
                                modifier = Modifier.testTag("$tag-$row"),
                                enabled = enabled,
                                darkTheme = dark,
                                style = style,
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        private val Switches = listOf(
            Triple("off", false, true),
            Triple("on", true, true),
            Triple("disabled-off", false, false),
            Triple("disabled-on", true, false),
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("light", false), arrayOf("dark", true))
    }
}
