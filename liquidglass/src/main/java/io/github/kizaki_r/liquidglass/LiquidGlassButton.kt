package io.github.kizaki_r.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.tanh

/** Lets the library's own tests find the glass of a button, which grows and leans inside its touch area. */
internal const val ButtonSurfaceTestTag = "LiquidGlassButtonSurface"

private val MinTouchTarget = 48.dp

/** Every tunable value of [LiquidGlassButton] and [LiquidGlassIconButton]. Use [LiquidGlassDefaults.buttonStyle]. */
@Immutable
data class LiquidGlassButtonStyle(
    /** Height of the button, and the diameter of the round one. Below 48 dp the touch target stays 48 dp. */
    val height: Dp = 48.dp,
    /** Space between the ends of a capsule button and its content. */
    val horizontalPadding: Dp = 18.dp,
    /** Space between the items of the content, e.g. an icon and its label. */
    val contentSpacing: Dp = 6.dp,
    /** The frosted glass over the page. */
    val panel: LiquidGlassPanel = LiquidGlassPanel(blur = 10.dp, rimWidth = 10.dp, rimRefraction = 16.dp, saturation = 1.5f),
    /** Lines along the edge. Off by default. */
    val edge: LiquidGlassEdge = LiquidGlassEdge(),
    /** Color (with alpha) of the glass surface; lower alpha shows more of the page and is harder to read on. */
    val glassColor: Color,
    /** Fill used instead of glass where there is no backdrop, i.e. for a button inside the page. */
    val flatColor: Color,
    /** Opacity of a tint over the glass; lower shows more of what is behind. */
    val tintAlpha: Float = 0.8f,
    /** Color (with alpha) of the light that spreads from the finger. */
    val glowColor: Color,
    /** The same on a tinted button: fainter, so that a white label stays readable while the light is under it. */
    val tintGlowColor: Color = Color.White.copy(alpha = 0.3f),
    /** Color (with alpha) laid over the whole button while pressed, so that the light also reads on light glass. */
    val pressShade: Color,
    /** How far the light reaches once it has spread. */
    val glowRadius: Dp = 72.dp,
    /** How much longer the longer side of the button gets while pressed; it scales as a whole. */
    val pressGrow: Dp = 6.dp,
    /** Farthest the button leans toward a dragged finger (0 = it stays put). */
    val maxLean: Dp = 5.dp,
    /** Opacity of the content of a disabled button. On a tinted one it fades less (1.6 times this) to stay legible. */
    val disabledAlpha: Float = 0.38f,
    /** Color (with alpha) of a disabled tinted button, shown instead of its tint. */
    val disabledTint: Color,
    /** Color of the ring shown while the button has keyboard focus. */
    val focusColor: Color,
    /**
     * Springs used by the button: `liftX` growing, `releaseScale` shrinking back, `follow` leaning and
     * `rubberBand` springing back upright.
     */
    val motion: LiquidGlassMotion = LiquidGlassMotion(),
)

/** The default button style for a light or a dark app theme. Without blur (below API 31) the glass is more opaque. */
fun LiquidGlassDefaults.buttonStyle(darkTheme: Boolean): LiquidGlassButtonStyle =
    if (darkTheme) {
        LiquidGlassButtonStyle(
            glassColor = Color(0xFF28282C).copy(alpha = glassAlpha(0.72f)),
            flatColor = Color.White.copy(alpha = 0.12f),
            glowColor = Color.White.copy(alpha = 0.28f),
            pressShade = Color.White.copy(alpha = 0.03f),
            disabledTint = Color(0xFF636366).copy(alpha = 0.8f),
            focusColor = Color.White.copy(alpha = 0.85f),
        )
    } else {
        LiquidGlassButtonStyle(
            glassColor = Color(0xFFFAFAFA).copy(alpha = glassAlpha(0.62f)),
            flatColor = Color.Black.copy(alpha = 0.07f),
            glowColor = Color.White.copy(alpha = 0.85f),
            pressShade = Color.Black.copy(alpha = 0.09f),
            disabledTint = Color(0xFF8E8E93).copy(alpha = 0.7f),
            focusColor = Color.Black.copy(alpha = 0.75f),
        )
    }

/**
 * A floating glass button: a capsule for a label or an icon with a label. For a single icon use
 * [LiquidGlassIconButton].
 *
 * It is meant to float over the page, so put it in [LiquidGlassScaffold]'s `bar` slot: it then refracts the page.
 * Without a backdrop (used inside the page) it is a flat translucent fill. Do not place it on the tab bar or on a
 * [LiquidGlassSurface]'s glass yourself; inside a [LiquidGlassSurface] it is flat on its own.
 *
 * While pressed it grows a little, light spreads from the finger and it leans toward a dragged finger. Releasing
 * outside the button, or scrolling a list that starts on it, cancels the click.
 *
 * The content brings its own colors, like the tabs of the bar do.
 *
 * @param onClick called on a tap, a keyboard activation or an activation by an accessibility service.
 * @param backdrop the content to refract; defaults to the one provided by [LiquidGlassScaffold], null = flat.
 * @param darkTheme picks the default [style]; pass your app's theme, not necessarily the system's.
 * @param tint colors the glass for the one prominent action; leave unspecified for clear glass.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: LiquidGlassButtonStyle = LiquidGlassDefaults.buttonStyle(darkTheme),
    tint: Color = Color.Unspecified,
    content: @Composable RowScope.() -> Unit
) = GlassButton(onClick, modifier, enabled, backdrop, style, tint) {
    Row(
        Modifier
            .padding(horizontal = style.horizontalPadding)
            .graphicsLayer { alpha = style.contentAlpha(enabled, tint) },
        horizontalArrangement = Arrangement.spacedBy(style.contentSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * The round form of [LiquidGlassButton] for a single icon: [LiquidGlassButtonStyle.height] across. Give the icon a
 * content description. A size in [modifier] makes it larger or smaller.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: LiquidGlassButtonStyle = LiquidGlassDefaults.buttonStyle(darkTheme),
    tint: Color = Color.Unspecified,
    content: @Composable () -> Unit
) = GlassButton(onClick, modifier, enabled, backdrop, style, tint) {
    Box(Modifier.graphicsLayer { alpha = style.contentAlpha(enabled, tint) }) { content() }
}

private fun LiquidGlassButtonStyle.contentAlpha(enabled: Boolean, tint: Color): Float = when {
    enabled -> 1f
    tint.isSpecified -> (disabledAlpha * 1.6f).coerceAtMost(1f)
    else -> disabledAlpha
}

@Composable
private fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    backdrop: Backdrop?,
    style: LiquidGlassButtonStyle,
    tint: Color,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val focused = interactionSource.collectIsFocusedAsState()
    val glowColor = if (tint.isSpecified) style.tintGlowColor else style.glowColor
    val highlight = remember(scope, glowColor, style.pressShade, style.glowRadius) {
        InteractiveHighlight(scope, glow = FingerGlow(glowColor, style.pressShade, style.glowRadius))
    }
    val press = remember(scope, style.motion, highlight) { ButtonPress(scope, style.motion, highlight) }

    // The touch area and the glass drawn in its middle. Only read by gesture, layer and draw code.
    var touchSize by remember { mutableStateOf(IntSize.Zero) }
    var glassSize by remember { mutableStateOf(IntSize.Zero) }
    fun toGlass(touch: Offset) =
        touch - Offset((touchSize.width - glassSize.width) / 2f, (touchSize.height - glassSize.height) / 2f)

    // clickable decides what counts as a press: it waits inside scrolling lists and gives up when the finger leaves.
    LaunchedEffect(interactionSource, press) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> press.press(toGlass(interaction.pressPosition))
                is PressInteraction.Release, is PressInteraction.Cancel -> press.release()
            }
        }
    }
    LaunchedEffect(enabled, press) { if (!enabled) press.release() }

    val density = LocalDensity.current
    val pressGrow = with(density) { style.pressGrow.toPx() }
    val maxLean = with(density) { style.maxLean.toPx() }
    val grow = {
        val longer = max(glassSize.width, glassSize.height)
        if (longer == 0) 1f else 1f + pressGrow / longer * press.growProgress
    }
    val lean = Modifier.graphicsLayer {
        translationX = press.lean.x
        translationY = press.lean.y
    }

    val color = when {
        !tint.isSpecified -> if (backdrop != null) style.glassColor else style.flatColor
        // Without glass there is nothing to see through to but a paler tint.
        enabled -> if (backdrop != null) tint.copy(alpha = tint.alpha * style.tintAlpha) else tint
        else -> style.disabledTint
    }
    val surface =
        if (backdrop != null) {
            lean.glassPanel(backdrop, style.panel, style.edge, color, grow = grow)
        } else {
            lean
                .graphicsLayer {
                    val scale = grow()
                    scaleX = scale
                    scaleY = scale
                }
                .clip(solidShape())
                .drawBehind { drawRect(color) }
        }

    Box(
        modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .onSizeChanged { touchSize = it }
            // Only watches: clickable above handles the click.
            .pointerInput(press, maxLean) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    while (true) {
                        val change = awaitPointerEvent().changes.fastFirstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        press.follow(toGlass(change.position), change.position - down.position, maxLean)
                    }
                }
            }
            .minimumTouchTarget(),
        // A size asked for in the modifier goes on to the glass.
        propagateMinConstraints = true
    ) {
        Box(
            Modifier
                .defaultMinSize(minWidth = style.height, minHeight = style.height)
                .onSizeChanged { glassSize = it }
                .then(surface)
                .then(highlight.modifier)
                .drawWithContent {
                    drawContent()
                    if (focused.value) {
                        val ring = 2.dp.toPx()
                        drawRoundRect(
                            color = style.focusColor,
                            topLeft = Offset(ring, ring),
                            size = Size(size.width - 2 * ring, size.height - 2 * ring),
                            cornerRadius = CornerRadius(size.height / 2f - ring),
                            style = Stroke(ring)
                        )
                    }
                }
                .testTag(ButtonSurfaceTestTag),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/** Reserves at least 48 dp each way and centers a smaller button in it. */
private fun Modifier.minimumTouchTarget(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val width = max(placeable.width, MinTouchTarget.roundToPx())
    val height = max(placeable.height, MinTouchTarget.roundToPx())
    layout(width, height) {
        placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
    }
}

/** What a button does while it is held: it grows, lights up under the finger and leans toward it. */
private class ButtonPress(
    private val scope: CoroutineScope,
    private val motion: LiquidGlassMotion,
    private val highlight: InteractiveHighlight
) {
    private val growAnimation = Animatable(0f, 0.001f)
    private val leanAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
    private var pressed = false
    private var releasing: Job? = null

    /** 0 = at rest, 1 = fully grown; the spring may go a little past it. */
    val growProgress: Float get() = growAnimation.value
    val lean: Offset get() = leanAnimation.value

    fun press(at: Offset) {
        pressed = true
        releasing?.cancel()
        highlight.press(at)
        scope.launch {
            growAnimation.animateTo(1f, spring(motion.liftX.dampingRatio, motion.liftX.stiffness, 0.001f))
        }
    }

    /** The finger moved while down; [dragged] is how far it is from where it came down. */
    fun follow(at: Offset, dragged: Offset, maxLean: Float) {
        if (!pressed) return
        highlight.moveTo(at)
        val distance = dragged.getDistance()
        if (distance == 0f || maxLean <= 0f) return
        // Eases toward the limit, so it never stops dead.
        val target = dragged / distance * (maxLean * tanh(distance / (maxLean * 6f)))
        scope.launch {
            leanAnimation.animateTo(
                target,
                spring(motion.follow.dampingRatio, motion.follow.stiffness, Offset.VisibilityThreshold)
            )
        }
    }

    fun release() {
        if (!pressed) return
        pressed = false
        releasing = scope.launch {
            launch {
                leanAnimation.animateTo(
                    Offset.Zero,
                    spring(motion.rubberBand.dampingRatio, motion.rubberBand.stiffness, Offset.VisibilityThreshold)
                )
            }
            // A quick tap lets go before anything could be seen: let the button rise first.
            snapshotFlow { growAnimation.value }.first { it >= 0.6f }
            highlight.release()
            growAnimation.animateTo(0f, spring(motion.releaseScale.dampingRatio, motion.releaseScale.stiffness, 0.001f))
        }
    }
}
