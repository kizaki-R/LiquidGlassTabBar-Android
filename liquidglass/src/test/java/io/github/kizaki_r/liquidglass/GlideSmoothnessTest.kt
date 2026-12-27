package io.github.kizaki_r.liquidglass

import android.os.Looper
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.random.Random

/**
 * The pill gliding to a tapped tab, frame by frame at several refresh rates: it widens and narrows back once. Each run
 * lets the finger go at another moment and starts the frames a little late, as a phone does.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GlideSmoothnessTest {

    @Test
    fun glidesSmoothlyAt60Hz() = check(hz = 60)

    @Test
    fun glidesSmoothlyAt90Hz() = check(hz = 90)

    @Test
    fun glidesSmoothlyAt120Hz() = check(hz = 120)

    @Test
    fun glidesSmoothlyWithSlowFrames() = check(hz = 120, slowFrames = true)

    private fun check(hz: Int, slowFrames: Boolean = false) {
        val failures = mutableListOf<String>()
        for (tabs in listOf(1, 2, 4)) {
            val runs = List(200) { glide(hz, tabs, slowFrames, Random(it * 1000 + hz)) }
            val narrowed = runs.minOf { it.min() }
            val wavers = runs.map(::waver)
            if (narrowed < 1f - Tolerance) failures += "$tabs tabs: narrows to $narrowed while it moves toward later tabs"
            if (wavers.max() > Tolerance) failures += "$tabs tabs: the stretch drops by ${wavers.max()} and comes back"
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /** How far the stretch drops at some point before it rises again. */
    private fun waver(stretch: List<Float>): Float {
        val after = stretch.runningFoldRightMax()
        var before = 0f
        return stretch.indices.maxOf {
            before = maxOf(before, stretch[it])
            minOf(before, after[it]) - stretch[it]
        }
    }

    private fun List<Float>.runningFoldRightMax() = asReversed().runningReduce(::maxOf).asReversed()

    /** The horizontal stretch in each frame of a tap that sends the pill [tabs] tabs further. */
    private fun glide(hz: Int, tabs: Int, slowFrames: Boolean, random: Random): List<Float> {
        val scheduler = TestCoroutineScheduler()
        val frames = BroadcastFrameClock()
        val scope = CoroutineScope(StandardTestDispatcher(scheduler) + frames + Job())
        val animation = DampedDragAnimation(
            animationScope = scope,
            motion = LiquidGlassMotion(),
            initialValue = 0f,
            valueRange = 0f..4f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScaleX = 1.34f,
            pressedScaleY = 1.45f
        )
        val main = shadowOf(Looper.getMainLooper())
        val target = tabs.toFloat()
        val frame = 1_000_000_000L / hz
        val start = random.nextLong(5_000_000L)
        val releaseAt = 30_000_000L + random.nextLong(130_000_000L)

        var now = 0L
        fun waitUntil(nanos: Long) {
            if (nanos > now) {
                main.idleFor(Duration.ofNanos(nanos - now))
                now = nanos
            }
        }

        fun runLaunched() = repeat(6) {
            Snapshot.sendApplyNotifications()
            scheduler.runCurrent()
        }

        val stretch = mutableListOf<Float>()
        var time = 0L
        var step = 0
        while (time < 600_000_000L) {
            waitUntil(start + time + random.nextLong(700_000L))
            // Touch comes first in a frame, then what it launched, then the animations.
            when {
                time == 0L -> {
                    animation.softSlide = true
                    animation.press()
                    animation.updateValue(target)
                }
                step == 0 && time >= releaseAt -> {
                    step = 1
                    animation.animateToValue(target)
                    animation.release()
                }
                step == 1 -> { // The app has answered.
                    step = 2
                    animation.animateToValue(target)
                }
            }
            runLaunched()
            waitUntil(now + random.nextLong(400_000L))
            frames.sendFrame(1_000_000_000L + time)
            runLaunched()
            stretch += animation.stretchedScaleX / animation.scaleX
            // A slow frame: up to five are left out.
            time += frame * if (slowFrames && random.nextInt(8) == 0) 2 + random.nextInt(5) else 1
        }
        scope.cancel()
        return stretch
    }

    private companion object {
        /** 2% of the width of the pill, about 1.5 dp. */
        const val Tolerance = 0.02f
    }
}
