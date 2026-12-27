package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.isRuntimeShaderSupported
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/** How long the thumb waits on the side the user picked for the app to change `checked`. */
private const val AnswerTimeoutMillis = 500L

/** A finger rests this long before the thumb lifts, so a list scrolled from here does not flash glass. */
private const val LiftDelayMillis = 40L

/** A drag released faster than this (per second) picks the side it is moving to, wherever the thumb is. */
private val FlickSpeed = 300.dp

private val MinTouchHeight = 48.dp

/** The jelly stretch is tuned for a pill that travels about this far; speed is measured against it. */
private val JellySpan = 300.dp

/** Lets the library's own tests find the thumb. */
internal const val SwitchThumbTestTag = "LiquidGlassSwitchThumb"

/**
 * Every tunable value of [LiquidGlassSwitch]. Start from [LiquidGlassDefaults.switchStyle] and override what you need,
 * copying the groups so that the values chosen for the switch stay:
 * ```
 * val style = LiquidGlassDefaults.switchStyle(darkTheme)
 * LiquidGlassSwitch(checked, onCheckedChange, style = style.copy(lens = style.lens.copy(dispersion = 0.dp)))
 * ```
 */
@Immutable
data class LiquidGlassSwitchStyle(
    /** Color of the track when off. The thumb's position mixes it with [checkedTrackColor]. */
    val uncheckedTrackColor: Color,
    /** Color of the track when on: your accent color. */
    val checkedTrackColor: Color,
    /** Color of the ring around the track while the switch has keyboard focus. */
    val focusRingColor: Color,
    /** Color of the solid thumb. */
    val thumbColor: Color = Color.White,
    /** Width of the track. */
    val trackWidth: Dp = 60.dp,
    /** Height of the track. The touch target is never lower than 48 dp. */
    val trackHeight: Dp = 28.dp,
    /** Width of the resting thumb. It travels the track's width less this and the gap on both sides. */
    val thumbWidth: Dp = 36.dp,
    /** Height of the resting thumb. Half of what the track is taller is the gap around it. */
    val thumbHeight: Dp = 24.dp,
    /** Blur radius of the shadow under the resting thumb. */
    val shadowRadius: Dp = 6.dp,
    /** How far down that shadow falls. */
    val shadowOffsetY: Dp = 2.dp,
    /** Opacity of that shadow (0 = off). */
    val shadowAlpha: Float = 0.28f,
    /** Blur radius of the shadow under the lifted lens. */
    val liftedShadowRadius: Dp = 14.dp,
    /** How far down the lifted lens's shadow falls. */
    val liftedShadowOffsetY: Dp = 4.dp,
    /** Opacity of the lifted lens's shadow (0 = off). */
    val liftedShadowAlpha: Float = 0.18f,
    /** How much of [thumbColor] stays on the lifted lens (0 = clear glass). */
    val liftedThumbAlpha: Float = 0f,
    /** The same where there is no lens shader (below Android 13): the lifted thumb is see-through but does not bend. */
    val unrefractedThumbAlpha: Float = 0.45f,
    /** Opacity of the track and the shadow when disabled. */
    val disabledAlpha: Float = 0.4f,
    /** Opacity of the thumb when disabled. It needs more than the track to stay visible on a light one. */
    val disabledThumbAlpha: Float = 0.75f,
    /** Width of the keyboard focus ring. */
    val focusRingWidth: Dp = 2.dp,
    /**
     * The lifted thumb. The lens is taller than the track, so its rim has to bend far enough to bring the track's color
     * up to the edge: with less `rimRefraction` or a smaller `contentScale` the page shows above and below the track.
     * `tabLiftScale` is not used here. `contentScale` sizes the track as seen through the lens, and
     * only where the lens shader can hide the step to the track outside.
     */
    val lens: LiquidGlassLens = LiquidGlassLens(
        liftScaleX = 1.5f,
        liftScaleY = 1.6f,
        contentScale = 1f,
        rimWidth = 10.dp,
        rimRefraction = 10.dp,
        dispersionWidth = 8.dp,
        dispersion = 1.5.dp,
        innerShadowRadius = 4.dp,
        innerShadowOffsetY = 3.dp,
        innerShadowAlpha = 0.3f,
    ),
    /** Timing and stretch. `tapSlide` moves the thumb on a tap or a change by the app; `rubberBand` is not used. */
    val motion: LiquidGlassMotion = LiquidGlassMotion(
        tapSlide = SpringConfig(0.85f, 500f),
        liftX = SpringConfig(0.7f, 350f),
        liftY = SpringConfig(0.75f, 350f),
    ),
    /** Lines along the edge of the lifted lens, which keep it visible over a plain background. */
    val edge: LiquidGlassEdge = LiquidGlassEdge(),
)

/**
 * The default switch for a light or a dark app theme.
 *
 * @param accentColor the track when on, and the focus ring. The defaults, like the track when off, have a contrast of at
 *   least 3:1 against the white thumb.
 */
fun LiquidGlassDefaults.switchStyle(
    darkTheme: Boolean,
    accentColor: Color = if (darkTheme) Color(0xFF2F81F7) else Color(0xFF1668E3)
): LiquidGlassSwitchStyle =
    LiquidGlassSwitchStyle(
        uncheckedTrackColor = if (darkTheme) Color(0xFF636369) else Color(0xFF8E8E93),
        checkedTrackColor = accentColor,
        focusRingColor = accentColor,
        disabledThumbAlpha = if (darkTheme) 0.45f else 0.85f,
        edge = LiquidGlassEdge(
            outlineAlpha = if (darkTheme) 0.5f else 0.2f,
            outlineTopBottom = 1f,
            lightAlpha = if (darkTheme) 0.35f else 0.7f,
        ),
    )

/** What the switch keeps track of between the finger, the app and the animation. */
private class SwitchState(checked: Boolean) {
    /** The side the thumb rests on: the app's `checked`, except while its answer to the user is awaited. */
    var shown by mutableStateOf(checked)

    /** True while a finger drags the thumb; nothing else moves it then. */
    var dragged by mutableStateOf(false)

    /** Where the thumb was last sent, from 0 (off) to 1 (on). */
    var sentTo = sideOf(checked)

    /** Waits for the app to take the user's choice over. */
    var answer: Job? = null
}

private fun sideOf(checked: Boolean) = if (checked) 1f else 0f

/**
 * An on / off switch. At rest it is a flat track with a solid thumb; while touched the thumb lifts into a clear lens
 * that bends the track at its rim. It does not use the page backdrop, so it works anywhere, with or without
 * [LiquidGlassScaffold].
 *
 * A tap anywhere on it toggles. A drag decides by where the thumb is at release, and a quick flick by its direction.
 *
 * @param checked whether the switch is on. The thumb follows it whenever it changes.
 * @param onCheckedChange called when the user turns the switch; update [checked] in response. If it has not changed
 *   about half a second later, the thumb goes back. Null makes the switch a display of its state only, without touch
 *   or semantics of its own, for a row that is `toggleable` itself.
 * @param enabled false dims the switch and ignores touch.
 * @param darkTheme picks the default [style]; pass your app's theme, not necessarily the system's.
 * @param style every tunable value, see [LiquidGlassSwitchStyle].
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: LiquidGlassSwitchStyle = LiquidGlassDefaults.switchStyle(darkTheme),
) {
    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val currentStyle by rememberUpdatedState(style)
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val scope = rememberCoroutineScope()
    val state = remember { SwitchState(checked) }

    val travel = style.trackWidth - style.thumbWidth - (style.trackHeight - style.thumbHeight)
    val animation = remember(scope, style.motion, style.lens.liftScaleX, style.lens.liftScaleY, travel) {
        state.sentTo = sideOf(state.shown)
        DampedDragAnimation(
            animationScope = scope,
            motion = style.motion,
            initialValue = state.sentTo,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScaleX = style.lens.liftScaleX,
            pressedScaleY = style.lens.liftScaleY,
            velocityUnit = if (travel > 0.dp) JellySpan / travel else 0f
        )
    }

    LaunchedEffect(Unit) {
        snapshotFlow { currentChecked }.collect { state.shown = it }
    }
    // Moves the app makes (or takes back): the solid thumb slides over without turning to glass.
    LaunchedEffect(animation) {
        snapshotFlow { if (state.dragged) null else state.shown }.collect { shown ->
            if (shown != null && state.sentTo != sideOf(shown)) {
                state.sentTo = sideOf(shown)
                animation.softSlide = true
                animation.updateValue(state.sentTo)
            }
        }
    }

    // The user picked a side. The thumb stays there; if the app does not take the change over, it returns.
    fun pick(on: Boolean) {
        val report = currentOnCheckedChange ?: return
        state.answer?.cancel()
        state.shown = on
        report(on)
        state.answer = scope.launch {
            val accepted = withTimeoutOrNull(AnswerTimeoutMillis) { snapshotFlow { currentChecked }.first { it == on } }
            if (accepted == null && state.shown == on) state.shown = currentChecked
        }
    }

    // A move by the user's hand: through the lens, which settles once the thumb has arrived.
    fun travelTo(on: Boolean, soft: Boolean) {
        state.sentTo = sideOf(on)
        animation.softSlide = soft
        animation.animateToValue(state.sentTo)
    }

    // All in px; read in layout and draw only, so that moving the thumb does not recompose.
    fun Density.gap() = ((currentStyle.trackHeight - currentStyle.thumbHeight) / 2).toPx()
    fun Density.travel() = currentStyle.trackWidth.toPx() - currentStyle.thumbWidth.toPx() - 2f * gap()
    fun Density.thumbLeft(): Float {
        val left = gap() + animation.value * travel()
        return if (isLtr) left else currentStyle.trackWidth.toPx() - currentStyle.thumbWidth.toPx() - left
    }

    // toggleable brings the tap, the keyboard, the semantics and giving way to a scrolling list.
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val toggle = if (onCheckedChange == null) Modifier else Modifier.toggleable(
        value = checked,
        interactionSource = interactionSource,
        indication = null,
        enabled = enabled,
        role = Role.Switch,
        onValueChange = {
            val on = !state.shown
            pick(on)
            travelTo(on, soft = true)
        }
    )

    // Lifts the thumb under the finger and drags it. It comes after toggleable so it sees the pointer first, and a
    // drag it consumes is then no tap.
    val drag = if (onCheckedChange == null || !enabled) Modifier else Modifier.pointerInput(animation, isLtr) {
        awaitEachGesture {
            // A touch that stops a fling arrives consumed and is not ours.
            val down = awaitFirstDown()
            val lift = scope.launch {
                delay(LiftDelayMillis)
                animation.press()
            }
            val direction = if (isLtr) 1f else -1f
            val tracker = VelocityTracker().apply { addPointerInputChange(down) }
            val start = animation.value
            var position = start
            var dragging = false
            // Stays false when the gesture is cancelled or taken by a parent.
            var released = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.fastFirstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    tracker.addPointerInputChange(change)
                    val moved = change.position - down.position
                    if (!dragging) {
                        if (abs(moved.x) > viewConfiguration.touchSlop && abs(moved.x) >= abs(moved.y)) {
                            dragging = true
                            state.dragged = true
                            lift.cancel()
                            animation.press()
                            animation.softSlide = false
                        } else if (abs(moved.y) > viewConfiguration.touchSlop) {
                            break
                        }
                    }
                    if (dragging) {
                        change.consume()
                        position = (start + moved.x * direction / travel().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        state.sentTo = position
                        animation.updateValue(position)
                    }
                    if (!change.pressed) {
                        released = true
                        break
                    }
                    if (!dragging) {
                        // A parent has its turn after ours; if it claims this movement, the gesture is its.
                        awaitPointerEvent(PointerEventPass.Final)
                        if (change.isConsumed) break
                    }
                }
            } finally {
                // Always settle, also when the coroutine is cancelled mid-drag.
                lift.cancel()
                if (dragging) {
                    val speed = tracker.calculateVelocity().x * direction
                    val on = when {
                        !released -> state.shown
                        abs(speed) > FlickSpeed.toPx() -> speed > 0f
                        else -> position >= 0.5f
                    }
                    if (on != state.shown) pick(on)
                    travelTo(on, soft = false)
                    state.dragged = false
                } else {
                    // A tap goes on to toggleable, which moves the thumb.
                    animation.release()
                }
            }
        }
    }

    val lensNeeded = rememberLensNeeded(animation)
    val trackBackdrop = rememberLayerBackdrop()
    val shader = isRuntimeShaderSupported()
    // Without the bending, a smaller track would end in a visible step at the edge of the lens.
    val seenScale = if (shader) style.lens.contentScale else 1f
    val lensBackdrop = remember(trackBackdrop, animation, seenScale) {
        ShrunkBackdrop(trackBackdrop) { lerp(1f, seenScale, animation.pressProgress) }
    }
    val dim = if (enabled) 1f else style.disabledAlpha
    val thumbDim = if (enabled) 1f else style.disabledThumbAlpha
    val liftedAlpha = if (shader) style.liftedThumbAlpha else style.unrefractedThumbAlpha

    Box(
        modifier
            .then(toggle)
            .then(drag)
            .size(style.trackWidth, maxOf(MinTouchHeight, style.trackHeight)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .requiredSize(style.trackWidth, style.trackHeight)
                .drawBehind {
                    if (!focused) return@drawBehind
                    val width = style.focusRingWidth.toPx()
                    // Centered this far outside the track, leaving a gap as wide as the ring.
                    val out = width * 1.5f
                    drawRoundRect(
                        color = style.focusRingColor,
                        topLeft = Offset(-out, -out),
                        size = Size(size.width + 2f * out, size.height + 2f * out),
                        cornerRadius = CornerRadius(size.height / 2f + out),
                        style = Stroke(width)
                    )
                }
        ) {
            // The track. The inner node records it whole for the lens; the outer one cuts it out under the lens.
            Box(
                Modifier
                    .fillMaxSize()
                    .cutOutThumb(
                        animation,
                        thumbSize = { Size(style.thumbWidth.toPx(), style.thumbHeight.toPx()) },
                        thumbLeft = { thumbLeft() }
                    )
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(if (lensNeeded) Modifier.layerBackdrop(trackBackdrop) else Modifier)
                        .drawBehind {
                            val color = lerp(
                                style.uncheckedTrackColor,
                                style.checkedTrackColor,
                                animation.value.coerceIn(0f, 1f)
                            )
                            drawRoundRect(
                                color = color.copy(alpha = color.alpha * dim),
                                cornerRadius = CornerRadius(size.height / 2f)
                            )
                        }
                )
            }
            Box(
                Modifier
                    // thumbLeft() is measured from the left edge in both layout directions.
                    .align(AbsoluteAlignment.CenterLeft)
                    .graphicsLayer { translationX = thumbLeft() }
                    // The shadow of the solid thumb; the lifted lens casts its own.
                    .dropShadow(CircleShape) {
                        radius = style.shadowRadius.toPx()
                        offset = Offset(0f, style.shadowOffsetY.toPx())
                        color = Color.Black
                        alpha = style.shadowAlpha * (1f - animation.pressProgress.coerceIn(0f, 1f)) * dim
                    }
                    .solidThumb(animation, alpha = { progress -> lerp(1f, liftedAlpha, progress) * thumbDim }) { alpha ->
                        drawRoundRect(style.thumbColor, cornerRadius = CornerRadius(size.height / 2f), alpha = alpha)
                    }
                    .then(
                        if (!lensNeeded) Modifier
                        else Modifier.glassThumb(
                            backdrop = lensBackdrop,
                            animation = animation,
                            lens = style.lens,
                            edge = style.edge,
                            shadow = { progress ->
                                Shadow(
                                    radius = style.liftedShadowRadius,
                                    offset = DpOffset(0.dp, style.liftedShadowOffsetY),
                                    color = Color.Black.copy(alpha = (style.liftedShadowAlpha * progress).coerceIn(0f, 1f))
                                )
                            },
                            // solidThumb is the whole resting thumb, so the lens draws nothing until it lifts.
                            seeThroughAtRest = false,
                            drawResting = {}
                        )
                    )
                    .size(style.thumbWidth, style.thumbHeight)
                    .testTag(SwitchThumbTestTag)
            )
        }
    }
}
