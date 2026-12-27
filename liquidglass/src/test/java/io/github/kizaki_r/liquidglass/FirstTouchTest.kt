package io.github.kizaki_r.liquidglass

import android.graphics.Bitmap
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/**
 * A control builds its lens in the frame in which it first lifts. That must not show: the first touch looks like the
 * second one, for which the lens is already there, in every frame.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")
class FirstTouchTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun switch() = check(at = 0.75f) { LiquidGlassSwitch(true, {}, darkTheme = false) }

    @Test
    fun slider() = check(at = 0.5f) { LiquidGlassSlider(0.5f, {}, Modifier.fillMaxWidth(), darkTheme = false) }

    @Test
    fun segmentedControl() = check(at = 0.17f) {
        LiquidGlassSegmentedControl(
            0, {}, labels = listOf("Day", "Week", "Month"), modifier = Modifier.fillMaxWidth(), darkTheme = false
        )
    }

    /** [at]: where along the control the finger goes down, on the resting thumb. */
    private fun check(at: Float, control: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.testTag("scene").background(Color.White).padding(24.dp)) {
                Box(Modifier.testTag("control")) { control() }
            }
        }
        rule.mainClock.advanceTimeBy(500)
        val rest = rule.capture("scene")
        val first = touch(at)
        val again = rule.capture("scene")
        val second = touch(at)

        assertTrue("does not return to rest", rest.sameAs(again))
        assertFalse("never lifts", first.last().sameAs(rest))
        val different = first.indices.filterNot { first[it].sameAs(second[it]) }
        assertTrue("the first touch looks different in frames $different", different.isEmpty())
    }

    /** The first frames of a touch that is taken back, so that the control is left as it was. */
    private fun touch(at: Float): List<Bitmap> {
        rule.onNodeWithTag("control").performTouchInput { down(Offset(width * at, height / 2f)) }
        val frames = List(FrameCount) {
            rule.mainClock.advanceTimeByFrame()
            rule.capture("scene")
        }
        rule.onNodeWithTag("control").performTouchInput { cancel() }
        // The release waits for a frame of the system, not of the test clock.
        repeat(3) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            rule.mainClock.advanceTimeBy(1_000)
        }
        return frames
    }

    private companion object {
        const val FrameCount = 12
    }
}
