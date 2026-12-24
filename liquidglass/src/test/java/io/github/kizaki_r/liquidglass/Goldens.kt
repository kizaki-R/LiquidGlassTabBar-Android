package io.github.kizaki_r.liquidglass

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertEquals
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The node with [tag] as the hardware renderer draws it, with whatever lies behind and over it. Does not move the
 * test clock. The test needs `@GraphicsMode(NATIVE)`, and SDK 35 or later for anything that runs a shader.
 */
internal fun AndroidComposeTestRule<*, out ComponentActivity>.capture(tag: String): Bitmap {
    waitForIdle()
    val window = activity.window
    val whole = Bitmap.createBitmap(window.decorView.width, window.decorView.height, Bitmap.Config.ARGB_8888)
    var result = -1
    runOnUiThread { PixelCopy.request(window, whole, { result = it }, Handler(Looper.getMainLooper())) }
    waitForIdle()
    assertEquals("PixelCopy", PixelCopy.SUCCESS, result)
    val bounds = onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
    return Bitmap.createBitmap(
        whole, bounds.left.roundToInt(), bounds.top.roundToInt(), bounds.width.roundToInt(), bounds.height.roundToInt()
    )
}

/**
 * Golden images for the tests that look at pixels. The goldens are the PNG files in `src/test/goldens`; record them
 * with `-Pgoldens=record` and look at them before committing. Every run also writes what it drew to
 * `build/goldens`, plus a `.diff.png` (differences in red) for an image that fails.
 *
 * They are drawn by the renderer of the computer, so they say that the look has not changed, not that it is what a
 * phone shows.
 */
internal object Goldens {
    private val goldens = File("src/test/goldens")
    private val results = File("build/goldens")

    /**
     * Fails when more than [maxDifferent] pixels are off by more than [tolerance] levels in any channel.
     * Runs on one machine give identical pixels; the slack is for rounding elsewhere.
     */
    fun check(name: String, actual: Bitmap, tolerance: Int = 2, maxDifferent: Int = 0) {
        results.mkdirs()
        val drawn = File(results, "$name.png").also { actual.savePng(it) }
        val diffFile = File(results, "$name.diff.png").also { it.delete() }
        val golden = File(goldens, "$name.png")
        if (System.getProperty("goldens") == "record") {
            goldens.mkdirs()
            actual.savePng(golden)
            return
        }
        if (!golden.exists()) {
            throw AssertionError("No golden ${golden.path}. Look at ${drawn.absolutePath}, then record with -Pgoldens=record.")
        }
        // Decoded from memory: decodeFile can leave the file open, and Windows then refuses to replace it.
        val bytes = golden.readBytes()
        val expected = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) { "Cannot read ${golden.path}" }
        if (expected.width != actual.width || expected.height != actual.height) {
            throw AssertionError(
                "$name is ${actual.width}x${actual.height}, the golden ${expected.width}x${expected.height}: ${drawn.absolutePath}"
            )
        }

        val width = actual.width
        val a = actual.pixels()
        val e = expected.pixels()
        val diff = IntArray(a.size)
        var different = 0
        var largest = 0
        for (i in a.indices) {
            val delta = max(
                max(abs(Color.red(a[i]) - Color.red(e[i])), abs(Color.green(a[i]) - Color.green(e[i]))),
                max(abs(Color.blue(a[i]) - Color.blue(e[i])), abs(Color.alpha(a[i]) - Color.alpha(e[i])))
            )
            largest = max(largest, delta)
            diff[i] = if (delta > tolerance) {
                different++
                Color.RED
            } else {
                // The golden, faded, to show where the differences are.
                val gray = (Color.red(e[i]) + Color.green(e[i]) + Color.blue(e[i])) / 3
                val faded = 192 + gray / 4
                Color.rgb(faded, faded, faded)
            }
        }
        if (different > maxDifferent) {
            Bitmap.createBitmap(diff, width, actual.height, Bitmap.Config.ARGB_8888).savePng(diffFile)
            throw AssertionError(
                "$name: $different pixels differ from the golden (largest difference $largest of 255). " +
                    "See ${diffFile.absolutePath} and ${drawn.absolutePath}."
            )
        }
    }

    private fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

    private fun Bitmap.savePng(file: File) = file.outputStream().use { compress(Bitmap.CompressFormat.PNG, 100, it) }
}
