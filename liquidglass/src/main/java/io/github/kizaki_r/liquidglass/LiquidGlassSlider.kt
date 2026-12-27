package io.github.kizaki_r.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.isRuntimeShaderSupported
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Lets the library's own tests find the thumb. */
internal const val SliderThumbTestTag = "LiquidGlassSliderThumb"

/** Height of the slider's touch target, however small the parts are drawn. */
private val SliderTouchHeight = 48.dp

/** The distance that the jelly stretch counts as one unit of speed, as on the tab bar. */
private val SliderJellyTravel = 300.dp

/** Width used when the parent does not limit it (e.g. a horizontally scrolling row). */
private val SliderDefaultWidth = 240.dp

/** Size of the parts of a [LiquidGlassSlider]. */
@Immutable
data class LiquidGlassSliderMetrics(
    /** Height of the capsule track. */
    val trackHeight: Dp = 6.dp,
    /** Width of the thumb at rest. The lifted lens is this times [LiquidGlassLens.liftScaleX]. */
    val thumbWidth: Dp = 38.dp,
    /** Height of the thumb at rest. The lifted lens is this times [LiquidGlassLens.liftScaleY]. */
    val thumbHeight: Dp = 24.dp,
    /**
     * Diameter of the tick marks drawn when `steps` is above 0 (0 = no ticks). They are left out where stops are closer
     * together than twice this.
     */
    val tickSize: Dp = 3.dp,
    /** How far an end of the track gives when the finger drags past it. The track is inset by this much. */
    val maxRubberBand: Dp = 4.dp,
    /** Width of the ring inside the thumb while the slider has keyboard focus (0 = no ring). */
    val focusRingWidth: Dp = 2.dp,
    /** Blur radius of the shadow under the resting thumb. */
    val restingShadowRadius: Dp = 6.dp,
    /** How far down the resting shadow sits. */
    val restingShadowOffsetY: Dp = 2.dp,
    /** Blur radius of the shadow under the lifted lens. */
    val liftedShadowRadius: Dp = 10.dp,
    /** How far down the lifted shadow sits. */
    val liftedShadowOffsetY: Dp = 4.dp,
)

/** Colors of a [LiquidGlassSlider]. Use [LiquidGlassDefaults.sliderColors]. */
@Immutable
data class LiquidGlassSliderColors(
    /** The filled part of the track, and the focus ring. */
    val accentColor: Color,
    /** The empty part of the track. */
    val trackColor: Color,
    /** The thumb at rest. */
    val thumbColor: Color,
    /** Tick marks on the empty part. */
    val tickColor: Color,
    /** Tick marks on the filled part. */
    val accentTickColor: Color,
    /** Shadow under the resting thumb; its alpha is the strength. */
    val restingShadowColor: Color,
    /** Shadow under the lifted lens; its alpha is the strength. */
    val liftedShadowColor: Color,
    /** The thumb when the slider is disabled. Keep it opaque: the track runs on under the thumb. */
    val disabledThumbColor: Color,
    /** Opacity of the track and the shadow when the slider is disabled. */
    val disabledAlpha: Float,
)

/**
 * Every tunable value of [LiquidGlassSlider]. Start from [LiquidGlassDefaults.sliderStyle] and override what you need:
 * ```
 * val style = LiquidGlassDefaults.sliderStyle(darkTheme, accentColor = MaterialTheme.colorScheme.primary)
 * LiquidGlassSlider(value, onValueChange, style = style.copy(metrics = style.metrics.copy(trackHeight = 4.dp)))
 * ```
 */
@Immutable
data class LiquidGlassSliderStyle(
    /** Sizes of the track, thumb, ticks and shadows. */
    val metrics: LiquidGlassSliderMetrics = LiquidGlassSliderMetrics(),
    /**
     * The lifted thumb. `contentScale` is the size of the track as seen inside the lens (above 1 magnifies it), applied
     * from Android 13; `tabLiftScale` is not used.
     */
    val lens: LiquidGlassLens = LiquidGlassLens(
        liftScaleX = 1.5f,
        liftScaleY = 1.55f,
        contentScale = 1.25f,
        rimWidth = 11.dp,
        rimRefraction = 11.dp,
        dispersionWidth = 8.dp,
        dispersion = 3.dp,
        innerShadowRadius = 4.dp,
        innerShadowOffsetY = 2.dp,
        innerShadowAlpha = 0.3f,
    ),
    /** Colors for the theme. */
    val colors: LiquidGlassSliderColors,
    /**
     * Timing: `tapSlide` is the glide to a tapped spot, `rubberBand` the track settling back; the lift, release,
     * velocity and jelly values work as in the tab bar.
     */
    val motion: LiquidGlassMotion = LiquidGlassMotion(),
    /** Lines along the edge of the lifted lens; they help it read on a plain background. */
    val edge: LiquidGlassEdge = LiquidGlassEdge(),
)

/** Colors of a slider for a light or a dark app theme. */
fun LiquidGlassDefaults.sliderColors(darkTheme: Boolean): LiquidGlassSliderColors =
    if (darkTheme) {
        LiquidGlassSliderColors(
            accentColor = Color(0xFF0A84FF),
            trackColor = Color.White.copy(alpha = 0.2f),
            thumbColor = Color.White,
            tickColor = Color.White.copy(alpha = 0.45f),
            accentTickColor = Color.White.copy(alpha = 0.75f),
            restingShadowColor = Color.Black.copy(alpha = 0.35f),
            liftedShadowColor = Color.Black.copy(alpha = 0.4f),
            disabledThumbColor = Color(0xFF7C7C82),
            disabledAlpha = 0.4f,
        )
    } else {
        LiquidGlassSliderColors(
            accentColor = Color(0xFF007AFF),
            trackColor = Color.Black.copy(alpha = 0.12f),
            thumbColor = Color.White,
            tickColor = Color.Black.copy(alpha = 0.3f),
            accentTickColor = Color.White.copy(alpha = 0.75f),
            restingShadowColor = Color.Black.copy(alpha = 0.2f),
            liftedShadowColor = Color.Black.copy(alpha = 0.18f),
            disabledThumbColor = Color(0xFFF1F1F3),
            disabledAlpha = 0.4f,
        )
    }

/**
 * The default slider style for a light or a dark app theme.
 *
 * @param accentColor the filled part of the track, and the focus ring.
 */
fun LiquidGlassDefaults.sliderStyle(
    darkTheme: Boolean,
    accentColor: Color = sliderColors(darkTheme).accentColor
): LiquidGlassSliderStyle =
    LiquidGlassSliderStyle(
        colors = sliderColors(darkTheme).copy(accentColor = accentColor),
        edge = LiquidGlassEdge(
            outlineAlpha = if (darkTheme) 0.5f else 0.12f,
            lightAlpha = if (darkTheme) 0.35f else 0.6f,
        ),
    )

/**
 * A horizontal slider for use inside a page. At rest a capsule track with a solid thumb; while touched the thumb
 * lifts into a clear lens that shows the track bent at its rim. It needs no backdrop: the lens refracts a copy of the
 * slider's own track.
 *
 * Touch: dragging the thumb keeps the distance between finger and thumb. A tap on the track moves the thumb there
 * when the finger lifts, and a horizontal drag that starts on the track brings the thumb under the finger. A vertical
 * drag is left to the scrolling parent and changes nothing.
 *
 * Keyboard: left / right arrows move one step (1% of the range without steps), Page Up / Down 10% or one step if that is more, Home / End go to
 * the ends.
 *
 * @param value current value; the thumb always shows it, clamped to [valueRange].
 * @param onValueChange called with the value the user asks for; update [value] in response. If you keep or change it,
 *   the thumb shows what you keep.
 * @param enabled false stops touch, keys and the accessibility action, and dims the slider.
 * @param valueRange values at the two ends of the track.
 * @param steps number of stops between the two ends; 0 = continuous.
 * @param onValueChangeFinished called once when a touch, key press or accessibility action ends, e.g. to save the
 *   value. A cancelled gesture calls it only if it had already changed the value.
 * @param neutralValue where the filled part starts; set it inside [valueRange] for a value that goes both ways.
 * @param darkTheme picks the default [style]; pass your app's theme, not necessarily the system's.
 * @param style every tunable value, see [LiquidGlassSliderStyle].
 */
@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    neutralValue: Float = valueRange.start,
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: LiquidGlassSliderStyle = LiquidGlassDefaults.sliderStyle(darkTheme)
) {
    require(steps >= 0) { "steps must be 0 or more, not $steps" }

    val m = style.metrics
    val colors = style.colors
    val lens = style.lens
    val motion = style.motion
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val currentValue by rememberUpdatedState(value)
    val currentRange by rememberUpdatedState(valueRange)
    val currentSteps by rememberUpdatedState(steps)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val scope = rememberCoroutineScope()

    // The thumb has no position of its own: it is drawn from the app's value, so it cannot lag behind it or disagree
    // with it. The one exception is the glide after a tap, which runs from where the thumb was to whatever the value
    // is in each frame (glide 0 -> 1). An app that refuses the tap therefore sees no movement.
    var glideFrom by remember { mutableFloatStateOf(0f) }
    var glide by remember { mutableFloatStateOf(1f) }
    var glideJob by remember { mutableStateOf<Job?>(null) }
    val shownFraction: () -> Float = {
        val target = fractionOf(currentValue, currentRange)
        if (glide == 1f) target else lerp(glideFrom, target, glide).coerceIn(0f, 1f)
    }
    // Press progress, lift and jelly. Its position spring is only used to measure how fast the thumb moves.
    val animation = remember(scope, motion, lens.liftScaleX, lens.liftScaleY) {
        DampedDragAnimation(
            animationScope = scope,
            motion = motion,
            initialValue = shownFraction(),
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScaleX = lens.liftScaleX,
            pressedScaleY = lens.liftScaleY
        )
    }
    LaunchedEffect(animation) {
        snapshotFlow { shownFraction() }.collect { animation.updateValue(it) }
    }
    // The glide of a tap ends with the lens settling. Stopped short, the lens has to be let go here, or it would stay
    // up (a key pressed during the glide); a finger that takes over presses it again right after.
    fun stopGlide() {
        if (glideJob?.isActive == true) animation.release()
        glideJob?.cancel()
        glide = 1f
    }

    // Finger travel (px) past an end of the track.
    val pull = remember { Animatable(0f) }

    fun DrawScope.geometry() = SliderGeometry(size.width, m.maxRubberBand.toPx(), m.thumbWidth.toPx(), isRtl)

    // How far (px, signed) the track's end has given. Only the end the thumb is at can give.
    fun give(width: Float, fraction: Float, max: Float): Float {
        val raw = pull.value
        val onScreen = if (isRtl) 1f - fraction else fraction
        if (raw == 0f || (raw < 0f && onScreen > 0f) || (raw > 0f && onScreen < 1f)) return 0f
        return max * raw.sign * EaseOut.transform((abs(raw) / width * 4f).coerceIn(0f, 1f))
    }

    var focused by remember { mutableStateOf(false) }
    // Set while a held key has changed the value and not been released.
    var keyChanged by remember { mutableStateOf(false) }

    val semantics = Modifier.semantics(mergeDescendants = true) {
        if (!enabled) disabled()
        progressBarRangeInfo = ProgressBarRangeInfo(clamp(value, valueRange), valueRange, steps)
        setProgress { asked ->
            val target = valueAt(fractionOf(asked, valueRange), valueRange, steps)
            if (!enabled || target == currentValue) {
                false
            } else {
                currentOnValueChange(target)
                currentOnFinished?.invoke()
                true
            }
        }
    }

    val keyboard = Modifier
        .onFocusChanged { focused = it.isFocused }
        .onKeyEvent { event ->
            if (!enabled) return@onKeyEvent false
            val step = if (steps > 0) 1f / (steps + 1) else 0.01f
            val page = max(step, 0.1f)
            val current = fractionOf(currentValue, valueRange)
            val asked = when (event.key) {
                Key.DirectionRight -> if (isRtl) current - step else current + step
                Key.DirectionLeft -> if (isRtl) current + step else current - step
                Key.PageUp -> current + page
                Key.PageDown -> current - page
                Key.MoveHome -> 0f
                Key.MoveEnd -> 1f
                else -> return@onKeyEvent false
            }
            if (event.type == KeyEventType.KeyDown) {
                val target = valueAt(asked.coerceIn(0f, 1f), valueRange, steps)
                if (target != currentValue) {
                    stopGlide()
                    keyChanged = true
                    currentOnValueChange(target)
                }
            } else if (event.type == KeyEventType.KeyUp && keyChanged) {
                keyChanged = false
                currentOnFinished?.invoke()
            }
            true
        }
        .focusable(enabled)

    val gestures = Modifier.pointerInput(enabled, isRtl, m, animation) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            // A list that is still flinging takes the touch to stop itself; leave that one alone.
            val down = awaitFirstDown()
            // From the size of the moment: the slider can be resized under a finger that stays down (rotation, split
            // screen).
            fun geometry() = SliderGeometry(size.width.toFloat(), m.maxRubberBand.toPx(), m.thumbWidth.toPx(), isRtl)
            val grabRadius = max(SliderTouchHeight.toPx(), m.thumbWidth.toPx()) / 2f
            val fromThumb = abs(down.position.x - geometry().center(shownFraction())) <= grabRadius

            // The last value handed to the app, and the app's value at that moment.
            var sent = currentValue
            var appThen = sent
            var changed = false
            var dragging = false
            // Stays false when the gesture is cancelled or turns out to be a scroll.
            var lifted = false
            // Finger minus thumb center while dragging, so that a grabbed thumb does not jump.
            var grabOffset = 0f

            fun send(fraction: Float) {
                val target = valueAt(fraction, currentRange, currentSteps)
                // Compared with what was sent, not only with the app's value: its answer may not be composed yet.
                // If the app has moved its value since (it clamps, or runs on by itself), the finger says it again.
                if (target != sent || (currentValue != appThen && target != currentValue)) {
                    sent = target
                    appThen = currentValue
                    changed = true
                    currentOnValueChange(target)
                }
            }

            if (fromThumb) {
                stopGlide()
                animation.press()
            }

            // Always settle, also when the gesture is cancelled.
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.fastFirstOrNull { it.id == down.id } ?: break
                    // A cancelled gesture arrives as an "up" that is already consumed; so does a parent's scroll.
                    if (change.isConsumed) break
                    val moved = change.position - down.position
                    if (!dragging) {
                        val slop = viewConfiguration.touchSlop
                        if (abs(moved.x) > slop && abs(moved.x) >= abs(moved.y)) {
                            dragging = true
                            stopGlide()
                            // The thumb starts from where it is: the travel spent on recognising the drag is left out.
                            if (fromThumb) {
                                grabOffset = down.position.x - geometry().center(shownFraction()) + moved.x.sign * slop
                            }
                            animation.press()
                        } else if (abs(moved.y) > slop) {
                            break
                        }
                    }
                    if (dragging) {
                        change.consume()
                        val x = change.position.x - grabOffset
                        val geometry = geometry()
                        send(geometry.fraction(x))
                        scope.launch { pull.snapTo(geometry.overshoot(x)) }
                    }
                    if (!change.pressed) {
                        lifted = true
                        break
                    }
                }
            } finally {
                if (lifted && !dragging && !fromThumb) {
                    // A tap on the track: the lens lifts, glides to the spot and settles.
                    val from = shownFraction()
                    glideJob?.cancel()
                    glideFrom = from
                    glide = 0f
                    send(geometry().fraction(down.position.x))
                    animation.press()
                    glideJob = scope.launch {
                        animate(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = spring(motion.tapSlide.dampingRatio, motion.tapSlide.stiffness, 0.001f)
                        ) { progress, _ -> glide = progress }
                        glide = 1f
                        animation.release()
                    }
                } else if (fromThumb || dragging) {
                    animation.release()
                }
                if (dragging) {
                    scope.launch {
                        pull.animateTo(0f, spring(motion.rubberBand.dampingRatio, motion.rubberBand.stiffness, 0.5f))
                    }
                }
                if (lifted || changed) currentOnFinished?.invoke()
            }
        }
    }

    val dim = if (enabled) 1f else colors.disabledAlpha
    val lensNeeded = rememberLensNeeded(animation)
    val trackBackdrop = rememberLayerBackdrop()
    // Without the bending, a track of another size would end in a visible step at the edge of the lens.
    val seenScale = if (isRuntimeShaderSupported()) lens.contentScale else 1f
    val lensBackdrop = remember(trackBackdrop, animation, seenScale) {
        ShrunkBackdrop(trackBackdrop) { lerp(1f, seenScale, animation.pressProgress) }
    }

    // Left edge of the resting thumb in a slider [width] px wide.
    fun thumbLeft(width: Float, inset: Float, thumbWidth: Float): Float {
        val fraction = shownFraction()
        val geometry = SliderGeometry(width, inset, thumbWidth, isRtl)
        return geometry.center(fraction) + give(width, fraction, inset) - thumbWidth / 2f
    }

    Layout(
        content = {
            // The track: recorded for the lens (uncut), and cut out on screen where the lifted thumb is.
            Box(
                Modifier
                    .alpha(dim)
                    .cutOutThumb(
                        animation,
                        thumbSize = { Size(m.thumbWidth.toPx(), m.thumbHeight.toPx()) },
                        thumbLeft = { thumbLeft(size.width, m.maxRubberBand.toPx(), m.thumbWidth.toPx()) }
                    )
                    .then(if (lensNeeded) Modifier.layerBackdrop(trackBackdrop) else Modifier)
                    .drawBehind {
                        val fraction = shownFraction()
                        val geometry = geometry()
                        val inset = m.maxRubberBand.toPx()
                        val stretch = give(size.width, fraction, inset)
                        val left = inset + min(stretch, 0f)
                        val right = size.width - inset + max(stretch, 0f)
                        val height = m.trackHeight.toPx()
                        val topLeft = Offset(left, center.y - height / 2f)
                        val trackSize = Size(right - left, height)
                        val corner = CornerRadius(height / 2f)
                        drawRoundRect(colors.trackColor, topLeft, trackSize, corner)

                        // The fill has the track's round ends and a straight border where it stops.
                        val neutral = fractionOf(neutralValue, currentRange)
                        val start = when {
                            neutral <= 0f -> if (isRtl) right else left
                            neutral >= 1f -> if (isRtl) left else right
                            else -> geometry.center(neutral)
                        }
                        val end = geometry.center(fraction) + stretch
                        val fillLeft = min(start, end)
                        val fillRight = max(start, end)
                        clipRect(left = fillLeft, right = fillRight) {
                            drawRoundRect(colors.accentColor, topLeft, trackSize, corner)
                        }

                        val radius = m.tickSize.toPx() / 2f
                        val spacing = (geometry.maxCenter - geometry.minCenter) / (steps + 1)
                        // Ticks closer together than this would read as a dotted line.
                        if (steps > 0 && radius > 0f && spacing >= radius * 4f) {
                            for (i in 0..steps + 1) {
                                val x = geometry.minCenter + i * spacing
                                val color = if (x in fillLeft..fillRight) colors.accentTickColor else colors.tickColor
                                drawCircle(color, radius, Offset(x, center.y))
                            }
                        }
                    }
            )
            Box(
                Modifier
                    // The shadow of the solid thumb; the lifted lens casts its own.
                    .dropShadow(CircleShape) {
                        radius = m.restingShadowRadius.toPx()
                        offset = Offset(0f, m.restingShadowOffsetY.toPx())
                        color = colors.restingShadowColor
                        alpha = (1f - animation.pressProgress).coerceIn(0f, 1f) * dim
                    }
                    .solidThumb(animation) { alpha ->
                        drawRoundRect(
                            if (enabled) colors.thumbColor else colors.disabledThumbColor,
                            cornerRadius = CornerRadius(size.height / 2f),
                            alpha = alpha
                        )
                        val ring = m.focusRingWidth.toPx()
                        if (focused && ring > 0f) {
                            drawRoundRect(
                                color = colors.accentColor,
                                topLeft = Offset(ring / 2f, ring / 2f),
                                size = Size(size.width - ring, size.height - ring),
                                cornerRadius = CornerRadius((size.height - ring) / 2f),
                                alpha = alpha,
                                style = Stroke(ring)
                            )
                        }
                    }
                    .then(
                        if (!lensNeeded) Modifier
                        else Modifier.glassThumb(
                            backdrop = lensBackdrop,
                            animation = animation,
                            lens = lens,
                            edge = style.edge,
                            shadow = { progress ->
                                Shadow(
                                    radius = m.liftedShadowRadius,
                                    offset = DpOffset(0.dp, m.liftedShadowOffsetY),
                                    color = colors.liftedShadowColor.let {
                                        it.copy(alpha = (it.alpha * progress).coerceIn(0f, 1f))
                                    }
                                )
                            },
                            // solidThumb is the whole resting thumb, so the lens draws nothing until it lifts.
                            seeThroughAtRest = false,
                            drawResting = {}
                        )
                    )
                    .testTag(SliderThumbTestTag)
            )
        },
        modifier = modifier
            .then(semantics)
            .then(keyboard)
            .then(gestures)
    ) { measurables, constraints ->
        val width = constraints.constrainWidth(
            if (constraints.hasBoundedWidth) constraints.maxWidth else SliderDefaultWidth.roundToPx()
        )
        // The jelly stretch is tuned for a travel of about 300 dp.
        val travel = width - 2f * m.maxRubberBand.toPx() - m.thumbWidth.toPx()
        if (travel > 0f) animation.velocityUnit = SliderJellyTravel.toPx() / travel
        val height = constraints.constrainHeight(maxOf(SliderTouchHeight, m.thumbHeight).roundToPx())
        val track = measurables[0].measure(Constraints.fixed(width, height))
        val thumb = measurables[1].measure(
            Constraints.fixed(m.thumbWidth.roundToPx(), m.thumbHeight.roundToPx())
        )
        layout(width, height) {
            track.place(0, 0)
            // Absolute placement: the geometry already mirrors for right-to-left.
            val left = thumbLeft(width.toFloat(), m.maxRubberBand.toPx(), m.thumbWidth.toPx())
            thumb.place(left.roundToInt(), (height - thumb.height) / 2)
        }
    }
}

/** Where the thumb can be in a slider [width] px wide, in screen coordinates (mirrored when [rtl]). */
private class SliderGeometry(width: Float, inset: Float, thumbWidth: Float, private val rtl: Boolean) {
    /** Leftmost thumb center. */
    val minCenter = inset + thumbWidth / 2f

    /** Rightmost thumb center. */
    val maxCenter = max(width - inset - thumbWidth / 2f, minCenter + 1f)

    fun center(fraction: Float): Float = lerp(minCenter, maxCenter, if (rtl) 1f - fraction else fraction)

    /** The value fraction a thumb centered at [x] stands for. */
    fun fraction(x: Float): Float {
        val onScreen = ((x - minCenter) / (maxCenter - minCenter)).coerceIn(0f, 1f)
        return if (rtl) 1f - onScreen else onScreen
    }

    /** How far [x] is past either end. */
    fun overshoot(x: Float): Float = x - x.coerceIn(minCenter, maxCenter)
}

// A value that is not a number (0f / 0f in the app, say position / duration with nothing loaded) and a range without
// length or given backwards are shown at the start. coerceIn would let the first through and throw for the last.
private fun fractionOf(value: Float, range: ClosedFloatingPointRange<Float>): Float {
    val length = range.endInclusive - range.start
    val fraction = if (length > 0f) (value - range.start) / length else 0f
    return if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
}

/** [value] inside [range] for the semantics, by the same rules as [fractionOf]. */
private fun clamp(value: Float, range: ClosedFloatingPointRange<Float>): Float {
    val start = if (range.start.isNaN()) 0f else range.start
    // Both comparisons are false for NaN.
    return if (value > start && range.endInclusive > start) minOf(value, range.endInclusive) else start
}

/** The value at [fraction] of the track, on the nearest step. */
private fun valueAt(fraction: Float, range: ClosedFloatingPointRange<Float>, steps: Int): Float {
    if (steps == 0) return lerp(range.start, range.endInclusive, fraction)
    val stop = (fraction * (steps + 1)).roundToInt()
    // Multiplied before dividing, so that round ranges give round values.
    return if (stop == steps + 1) range.endInclusive
    else range.start + (range.endInclusive - range.start) * stop / (steps + 1)
}
