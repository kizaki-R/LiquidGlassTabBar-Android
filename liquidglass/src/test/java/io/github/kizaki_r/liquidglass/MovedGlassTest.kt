package io.github.kizaki_r.liquidglass

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Glass that is moved while it is on screen must show what is behind its new place. The glass here has no blur and
 * hardly any color, over stripes of different colors, so that being a pixel off is visible.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class MovedGlassTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var place: Modifier by mutableStateOf(Modifier)

    private fun shot(at: Modifier): Bitmap {
        place = at
        return rule.capture("scene")
    }

    private fun show() = rule.setContent {
        val style = LiquidGlassDefaults.surfaceStyle(false)
        LiquidGlassScaffold(
            modifier = Modifier.size(320.dp, 100.dp).testTag("scene"),
            bar = {
                LiquidGlassSurface(
                    modifier = place.size(100.dp, 60.dp),
                    style = style.copy(panel = style.panel.copy(blur = 0.dp), glassColor = Color.White.copy(alpha = 0.1f)),
                ) {}
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 7.dp.toPx()
                for (i in 0..(size.width / step).toInt()) {
                    drawRect(Color.hsv(i * 37f % 360f, 1f, 0.9f), Offset(i * step, 0f), Size(step, size.height))
                }
            }
        }
    }

    private fun showsThePageThere(moved: Modifier) {
        show()
        val start = shot(Modifier)
        val after = shot(moved)
        val laidOutThere = shot(Modifier.padding(start = 90.dp, top = 20.dp))
        assertFalse("it moved", after.sameAs(start))
        assertTrue("same picture as glass laid out there", after.sameAs(laidOutThere))
    }

    @Test
    fun movedWithAnOffset() = showsThePageThere(Modifier.offset(90.dp, 20.dp))

    @Test
    fun movedWithAnOffsetReadDuringLayout() =
        showsThePageThere(Modifier.offset { IntOffset(90.dp.roundToPx(), 20.dp.roundToPx()) })

    @Test
    fun movedWithAGraphicsLayer() = showsThePageThere(
        Modifier.graphicsLayer {
            translationX = 90.dp.toPx()
            translationY = 20.dp.toPx()
        }
    )
}
