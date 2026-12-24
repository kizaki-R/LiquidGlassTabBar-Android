package io.github.kizaki_r.liquidglass

import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the buttons and the surface look like, in both themes and over a plain page, black text on white and a page of
 * hard colored edges: at rest, held with the fingers off center, after the fingers moved, and with keyboard focus.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ButtonGoldenTest(private val name: String, private val dark: Boolean, private val page: Page) {

    enum class Page { Plain, Text, Colors }

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var inputMode: InputModeManager

    @Test
    fun rest() {
        assumeTrue(page != Page.Text)
        check("rest")
    }

    /** Several fingers at once, each off the center of its button. The disabled one must not react. */
    @Test
    fun pressed() = check("pressed") {
        hold(0, "continue", 0.2f, 0.5f)
        hold(1, "tinted", 0.8f, 0.35f)
        hold(2, "circle", 0.3f, 0.3f)
        hold(3, "disabled", 0.5f, 0.5f)
        hold(4, "flat", 0.3f, 0.6f)
        hold(5, "play", 0.7f, 0.7f)
    }

    /** One finger slid along its button, one left its button (cancelled), one pulled a round button. */
    @Test
    fun dragged() {
        onlyOnThePlainPage()
        check("dragged", after = {
            move(0, "continue", 0.9f, 0.5f)
            move(1, "tinted", 0.5f, 2.2f)
            move(2, "circle", 0.85f, 0.8f)
        }) {
            hold(0, "continue", 0.5f, 0.5f)
            hold(1, "tinted", 0.5f, 0.5f)
            hold(2, "circle", 0.5f, 0.5f)
        }
    }

    @Test
    fun focused() {
        onlyOnThePlainPage()
        show()
        rule.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        rule.onNodeWithTag("continue").performSemanticsAction(SemanticsActions.RequestFocus)
        rule.mainClock.advanceTimeBy(1_000)
        Goldens.check("button-$name-focused", rule.capture("scene"))
    }

    /** The busy pages are for reading the labels; the other states do not depend on the page. */
    private fun onlyOnThePlainPage() = assumeTrue(page == Page.Plain)

    private fun show() {
        // Time only moves when told to, so every run stops the springs at the same frame.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            inputMode = LocalInputModeManager.current
            Scene()
        }
        rule.mainClock.advanceTimeBy(500)
    }

    private fun check(state: String, after: (Fingers.() -> Unit)? = null, press: (Fingers.() -> Unit)? = null) {
        show()
        for (step in listOfNotNull(press, after)) {
            val targets = listOf("continue", "tinted", "circle", "disabled", "flat", "play")
                .associateWith { rule.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
            rule.onRoot().performTouchInput {
                val scope = this
                step(object : Fingers {
                    fun at(tag: String, x: Float, y: Float) = targets.getValue(tag).let {
                        Offset(it.left + it.width * x, it.top + it.height * y)
                    }
                    override fun hold(finger: Int, tag: String, x: Float, y: Float) = scope.down(finger, at(tag, x, y))
                    override fun move(finger: Int, tag: String, x: Float, y: Float) =
                        scope.moveTo(finger, at(tag, x, y))
                })
            }
            rule.mainClock.advanceTimeBy(1_500)
        }
        Goldens.check("button-$name-$state", rule.capture("scene"))
    }

    /** Puts fingers on buttons; [x] and [y] are fractions of the button's size. */
    private interface Fingers {
        fun hold(finger: Int, tag: String, x: Float, y: Float)
        fun move(finger: Int, tag: String, x: Float, y: Float)
    }

    @Composable
    private fun Scene() {
        val ink = if (dark) Color.White else Color.Black
        val style = LiquidGlassDefaults.buttonStyle(dark)
        val lines = LiquidGlassDefaults.clearStyle(dark).edge
        LiquidGlassScaffold(
            modifier = Modifier.size(360.dp, 372.dp).testTag("scene"),
            bar = {
                LiquidGlassIconButton({}, Modifier.offset(16.dp, 16.dp).testTag("circle"), darkTheme = dark) { Icon(ink) }
                Row(Modifier.offset(232.dp, 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassIconButton({}, darkTheme = dark) { Icon(ink) }
                    LiquidGlassIconButton({}, darkTheme = dark, tint = Blue) { Icon(Color.White) }
                }
                LiquidGlassButton({}, Modifier.offset(16.dp, 80.dp).testTag("continue"), darkTheme = dark) {
                    Label("Continue", ink)
                }
                LiquidGlassButton({}, Modifier.offset(136.dp, 80.dp).testTag("tinted"), darkTheme = dark, tint = Blue) {
                    Icon(Color.White)
                    Label("Add", Color.White)
                }
                LiquidGlassButton(
                    {}, Modifier.offset(16.dp, 140.dp).testTag("disabled"), enabled = false, darkTheme = dark
                ) {
                    Label("Disabled", ink)
                }
                LiquidGlassButton(
                    {}, Modifier.offset(136.dp, 140.dp), enabled = false, darkTheme = dark, tint = Blue
                ) {
                    Label("Disabled", Color.White)
                }
                LiquidGlassSurface(
                    Modifier.offset(16.dp, 204.dp).width(328.dp),
                    darkTheme = dark,
                    style = LiquidGlassDefaults.surfaceStyle(dark).copy(cornerRadius = 24.dp, edge = lines),
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).padding(start = 8.dp)) { Label("Now playing", ink) }
                        LiquidGlassIconButton({}, Modifier.testTag("play"), darkTheme = dark) { Icon(ink) }
                    }
                }
                LiquidGlassSurface(Modifier.offset(16.dp, 296.dp), darkTheme = dark) {
                    Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { LiquidGlassIconButton({}, darkTheme = dark) { Icon(ink) } }
                    }
                }
                LiquidGlassIconButton(
                    {}, Modifier.offset(280.dp, 300.dp), darkTheme = dark, style = style.copy(edge = lines)
                ) {
                    Icon(ink)
                }
            },
        ) {
            Box(Modifier.fillMaxSize()) {
                Background()
                // Inside the page there is no backdrop: these two are flat.
                LiquidGlassButton({}, Modifier.offset(248.dp, 80.dp).testTag("flat"), darkTheme = dark) {
                    Label("Flat", if (page == Page.Text) Color.Black else ink)
                }
                LiquidGlassButton({}, Modifier.offset(264.dp, 140.dp), darkTheme = dark, tint = Blue) {
                    Label("Flat", Color.White)
                }
            }
        }
    }

    @Composable
    private fun Label(text: String, color: Color) =
        BasicText(text, style = TextStyle(color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))

    /** A plus sign: the library has no icons of its own. */
    @Composable
    private fun Icon(color: Color) = Canvas(Modifier.size(20.dp)) {
        val line = 2.5.dp.toPx()
        drawRect(color, Offset(0f, (size.height - line) / 2f), Size(size.width, line))
        drawRect(color, Offset((size.width - line) / 2f, 0f), Size(line, size.height))
    }

    @Composable
    private fun Background() = when (page) {
        Page.Plain -> Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF101418) else Color(0xFFF2F4F8)))
        // Black on white in both themes: the hardest page for dark glass with white labels.
        Page.Text -> Column(Modifier.fillMaxSize().background(Color.White)) {
            repeat(24) {
                BasicText(
                    "Black text on a white page, line after line of it.",
                    style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
        Page.Colors -> Canvas(Modifier.fillMaxSize()) {
            val bands = listOf(0xFFE5484D, 0xFFF5A524, 0xFF30A46C, 0xFF0091FF, 0xFF8E4EC6, 0xFF101418, 0xFFF2F4F8)
            val band = size.width / bands.size
            drawRect(Color(0xFF0B486B))
            bands.forEachIndexed { i, color ->
                drawRect(Color(color), Offset(i * band, 0f), Size(band * 0.7f, size.height))
            }
            for (row in 0..12) {
                for (i in 0..9) {
                    drawCircle(
                        if ((i + row) % 2 == 0) Color(0xFFFFD60A) else Color.White,
                        radius = 7.dp.toPx(),
                        center = Offset(i * size.width / 9, row * 32.dp.toPx() + 12.dp.toPx()),
                    )
                }
            }
        }
    }

    companion object {
        private val Blue = Color(0xFF0A7AFF)

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun scenes(): List<Array<Any>> = listOf(
            arrayOf("light-plain", false, Page.Plain),
            arrayOf("light-text", false, Page.Text),
            arrayOf("light-colors", false, Page.Colors),
            arrayOf("dark-plain", true, Page.Plain),
            arrayOf("dark-text", true, Page.Text),
            arrayOf("dark-colors", true, Page.Colors),
        )
    }
}
