// A segmented control on the tab bar's glass engine: quiet in the page, a lens only while it is touched.
package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/** How long a finger has to stay put before the lens comes to it. A list gets this long to take the touch as a scroll. */
private const val HoldMillis = 100L

/** How long the capsule waits on the segment the user picked for the app to change `selectedIndex`. */
private const val AnswerTimeoutMillis = 500L

private val MinTouchHeight = 48.dp

/** The distance that the jelly stretch counts as one unit of speed, as on the tab bar. */
private val JellyTravel = 300.dp

/** Lets the library's own tests find the capsule. */
internal const val SegmentThumbTestTag = "LiquidGlassSegmentThumb"

// A smaller and calmer lens than the tab bar's: the capsule is lower and often much wider, and it sits over small text.
private val SegmentLens = LiquidGlassLens(
    liftScaleX = 1.2f,
    liftScaleY = 1.4f,
    contentScale = 0.94f,
    tabLiftScale = 1.18f,
    rimWidth = 9.dp,
    rimRefraction = 6.dp,
    dispersionWidth = 8.dp,
    dispersion = 3.dp,
    innerShadowRadius = 6.dp,
    innerShadowOffsetY = 4.dp,
    innerShadowAlpha = 0.4f,
)

// Less stretch than the tab bar, for the same reason: a share of a wide capsule is a lot of pixels.
private val SegmentMotion = LiquidGlassMotion(jellyStretchX = 0.5f, jellyStretchY = 0.2f, jellyLimit = 0.12f)

private val SegmentPanel = LiquidGlassPanel(rimWidth = 10.dp, rimRefraction = 14.dp)

/** Every tunable value of [LiquidGlassSegmentedControl]. Start from [LiquidGlassDefaults.segmentedControlStyle]. */
@Immutable
data class LiquidGlassSegmentedControlStyle(
    /** Fill of the track when the control is in the page. */
    val trackColor: Color,
    /** The solid capsule on the chosen segment when the control is in the page. */
    val thumbColor: Color,
    /** Shadow under that capsule; transparent for none. */
    val thumbShadowColor: Color,
    /** Text color of the `labels` form of the control. Your own `content` picks its own colors. */
    val labelColor: Color,
    /** A floating control (one with a backdrop): glass surface, resting capsule, press glow and view in the lens. */
    val glassColors: LiquidGlassColors,
    /** Height of the drawn track. To the finger the control is never less than 48 dp high. */
    val trackHeight: Dp = 40.dp,
    /** Gap between the resting capsule and the edge of the track. */
    val thumbInset: Dp = 3.dp,
    /** Space at each side of a label. It sets the width of a control that is not given one. */
    val labelPadding: Dp = 16.dp,
    /** Text size of the `labels` form. */
    val labelSize: TextUnit = 14.sp,
    /** Blur of the resting capsule's shadow. Much more than the room around the capsule is cut off. */
    val thumbShadowRadius: Dp = 4.dp,
    /** How far that shadow falls below the capsule. */
    val thumbShadowOffsetY: Dp = 1.dp,
    /** How far the lifted lens may reach past an end of the track. */
    val maxLensOverhang: Dp = 8.dp,
    /** Opacity of the capsule and labels (and of an in-page track) while disabled. */
    val disabledAlpha: Float = 0.4f,
    /** The frosted track of a floating control. */
    val panel: LiquidGlassPanel = SegmentPanel,
    /** The lifted capsule. */
    val lens: LiquidGlassLens = SegmentLens,
    /** Springs and jelly of the capsule. `rubberBand` is not used here. */
    val motion: LiquidGlassMotion = SegmentMotion,
    /** Lines along the edge of the lens and of a floating track. */
    val edge: LiquidGlassEdge = LiquidGlassEdge(),
)

/** The default segmented control style for a light or a dark app theme. */
fun LiquidGlassDefaults.segmentedControlStyle(darkTheme: Boolean): LiquidGlassSegmentedControlStyle =
    LiquidGlassSegmentedControlStyle(
        trackColor = Color(0xFF767680).copy(alpha = if (darkTheme) 0.28f else 0.14f),
        thumbColor = if (darkTheme) Color(0xFF636368) else Color.White,
        thumbShadowColor = Color.Black.copy(alpha = if (darkTheme) 0.24f else 0.14f),
        labelColor = if (darkTheme) Color.White.copy(alpha = 0.94f) else Color.Black.copy(alpha = 0.88f),
        // No press glow: on a track this low the additive white turns the whole of the glass solid. The dark glass is
        // lighter than the bar's, which looks black on something this small, and the capsule stands out more.
        glassColors = colors(darkTheme).let {
            if (darkTheme) it.copy(
                panelColor = Color(0xFF242428).copy(alpha = glassAlpha(0.78f)),
                restingPillColor = Color.White.copy(alpha = 0.2f),
                pressGlow = 0f
            )
            else it.copy(restingPillColor = Color.Black.copy(alpha = 0.12f), pressGlow = 0f)
        },
    )

/**
 * A segmented control: a row of equal segments for closely related choices, such as a filter or a view mode.
 *
 * At rest it is a flat track with a solid capsule on the chosen segment. A tap slides the capsule to another segment.
 * Pressing and holding, or dragging sideways, brings it under the finger as a lens that bends the labels and the track
 * below it; on release it settles on the nearest segment. A vertical swipe that starts on the control is left to the
 * list around it.
 *
 * In a page it needs nothing else. In [LiquidGlassScaffold]'s `bar` slot (or with any [backdrop] of what lies behind
 * it) it floats: the track is frosted glass and the lens sees the page too.
 *
 * The control is as wide as its modifier says; if that leaves the width open, as wide as [count] times its widest
 * segment. [content] is composed twice, once for what you see and once for what is seen in the lens.
 *
 * @param selectedIndex index of the chosen segment, from 0 until [count]. The capsule follows it whenever it changes.
 * @param onSelectedIndexChange called when the user picks another segment; update [selectedIndex] in response. If it
 *   has not changed to that segment about half a second later, the capsule goes back. Not called when the app changes
 *   [selectedIndex] itself, nor when the user picks the segment that is already chosen.
 * @param count number of segments, meant for 2 to about 5.
 * @param enabled a disabled control is dimmed and ignores touches and accessibility clicks.
 * @param backdrop the content behind a floating control; null for a control in the page.
 * @param darkTheme picks the default [style]; pass your app's theme, not necessarily the system's.
 * @param style every tunable value.
 * @param accentColor color of the labels as seen inside the lens (use your normal label color for no change).
 * @param content draws the label or icon of one segment. It gets no clicks of its own.
 */
@Composable
fun LiquidGlassSegmentedControl(
    selectedIndex: Int,
    onSelectedIndexChange: (index: Int) -> Unit,
    count: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: LiquidGlassSegmentedControlStyle = LiquidGlassDefaults.segmentedControlStyle(darkTheme),
    accentColor: Color = if (darkTheme) Color.White else Color.Black,
    content: @Composable (index: Int) -> Unit
) {
    // A list of choices that is still loading.
    if (count < 1) return

    val last = count - 1
    val selected by rememberUpdatedState(selectedIndex)
    val currentCount by rememberUpdatedState(count)
    val currentOnChange by rememberUpdatedState(onSelectedIndexChange)
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val lensStyle = style.lens
    val glassColors = style.glassColors
    val thumbColor = if (backdrop == null) style.thumbColor else glassColors.restingPillColor

    // Where the capsule rests. The app's selectedIndex is the truth; this runs ahead of it only between a choice by
    // the user and the app's answer.
    var currentIndex by remember { mutableIntStateOf(selectedIndex.coerceIn(0, last)) }
    // Non-null while the app has not answered the last choice yet.
    var pending by remember { mutableStateOf<Job?>(null) }

    val thumb = remember(scope, style.motion, lensStyle.liftScaleX, lensStyle.liftScaleY, count) {
        val start = currentIndex.coerceIn(0, last)
        SegmentThumb(
            DampedDragAnimation(
                animationScope = scope,
                motion = style.motion,
                initialValue = start.toFloat(),
                valueRange = 0f..maxOf(last, 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScaleX = lensStyle.liftScaleX,
                pressedScaleY = lensStyle.liftScaleY
            ),
            start
        )
    }
    val animation = thumb.animation

    LaunchedEffect(Unit) {
        snapshotFlow { selected.coerceIn(0, currentCount - 1) }
            .collectLatest { currentIndex = it }
    }
    // Moves that did not come from a finger: the app's own changes and the way back after a refusal. No glass.
    LaunchedEffect(thumb) {
        snapshotFlow { currentIndex.coerceIn(0, last) }
            .collect { index -> if (!thumb.held && thumb.target != index) thumb.slide(index) }
    }

    fun select(index: Int) {
        currentIndex = index
        pending?.cancel()
        pending = scope.launch {
            currentOnChange(index)
            val accepted = withTimeoutOrNull(AnswerTimeoutMillis) {
                snapshotFlow { selected }.first { it == index }
            }
            if (accepted == null && currentIndex == index) currentIndex = selected.coerceIn(0, currentCount - 1)
            pending = null
        }
    }

    // What the user did: a tap, the end of a drag or an accessibility click.
    fun choose(index: Int, lifted: Boolean, soft: Boolean) {
        val moves = lifted || thumb.target != index
        if (index != selected || pending != null) select(index) else currentIndex = index
        if (moves) thumb.glide(index, soft)
    }

    // The capsule in px of the control: one segment wide, and where it is now, measured from the left.
    fun Density.thumbWidth(width: Float): Float =
        ((width - 2f * style.thumbInset.toPx()) / count).coerceAtLeast(0f)

    fun Density.thumbHeight(height: Float): Float =
        (minOf(style.trackHeight.toPx(), height) - 2f * style.thumbInset.toPx()).coerceAtLeast(0f)

    fun Density.thumbLeft(width: Float): Float {
        val inset = style.thumbInset.toPx()
        val segment = thumbWidth(width)
        val fromStart = inset + animation.value * segment
        val left = if (isLtr) fromStart else width - fromStart - segment
        // Keep the lifted lens within maxLensOverhang of the ends.
        val grow = segment * (animation.stretchedScaleX - 1f) / 2f
        val min = grow - style.maxLensOverhang.toPx()
        val max = width - segment - min
        return if (min <= max) left.fastCoerceIn(min, max) else (width - segment) / 2f
    }

    // Sizes a child as the capsule and moves it in its layer, so a drag neither recomposes nor measures again.
    fun Modifier.asThumb(layer: GraphicsLayerScope.() -> Unit): Modifier = layout { measurable, constraints ->
        // While a parent asks for intrinsic sizes there is no width to divide.
        if (!constraints.hasBoundedWidth || !constraints.hasBoundedHeight) return@layout layout(0, 0) {}
        val width = thumbWidth(constraints.maxWidth.toFloat()).fastRoundToInt()
        // The jelly is tuned for a travel of 300 dp: a value counts for as many of those as a segment is wide.
        if (width > 0) animation.velocityUnit = JellyTravel.toPx() / width
        val height = thumbHeight(constraints.maxHeight.toFloat()).fastRoundToInt()
        val placeable = measurable.measure(Constraints.fixed(width, height))
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeWithLayer(0, (constraints.maxHeight - height) / 2) {
                translationX = thumbLeft(constraints.maxWidth.toFloat())
                layer()
            }
        }
    }

    // On the outer box, so finger positions map straight to segments.
    val gesture = if (!enabled) Modifier else Modifier.pointerInput(thumb, isLtr, style.thumbInset) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            val inset = style.thumbInset.toPx()
            // From the size of the moment: the control can be resized under a finger that stays down (rotation, split
            // screen).
            fun segment() = (size.width - 2f * inset) / count
            if (segment() <= 0f) return@awaitEachGesture

            fun valueAt(x: Float): Float {
                val segment = segment()
                if (segment <= 0f) return 0f
                val fromStart = if (isLtr) x else size.width - x
                return ((fromStart - inset) / segment - 0.5f).fastCoerceIn(0f, last.toFloat())
            }

            var position = valueAt(down.position.x)
            var dragged = false
            // Stays false when the touch turns into a scroll or is cancelled.
            var released = false
            try {
                var waiting = true
                var change = withTimeoutOrNull(HoldMillis) { awaitTapOrDrag(down).also { waiting = false } }
                if (waiting) {
                    thumb.hold(position)
                    change = awaitTapOrDrag(down)
                }
                while (change != null) {
                    if (!dragged && abs(change.position.x - down.position.x) > viewConfiguration.touchSlop) {
                        dragged = true
                        if (!thumb.held) thumb.hold(position)
                    }
                    if (dragged) {
                        position = valueAt(change.position.x)
                        thumb.drag(position)
                    }
                    if (!change.pressed) {
                        released = true
                        break
                    }
                    change = awaitDrag(down.id)
                }
            } finally {
                val lifted = thumb.held
                thumb.held = false
                if (released) {
                    choose(position.fastRoundToInt(), lifted = lifted, soft = !dragged)
                } else if (lifted) {
                    thumb.glide(currentIndex.coerceIn(0, last), soft = true)
                }
            }
        }
    }

    // The soft glow under the finger, only on the glass track of a floating control and only if the style asks.
    val thumbCenter by rememberUpdatedState { width: Float ->
        with(density) { thumbLeft(width) + thumbWidth(width) / 2f }
    }
    val highlight =
        if (backdrop == null || glassColors.pressGlow <= 0f) null
        else remember(scope, glassColors.pressGlow) {
            InteractiveHighlight(
                animationScope = scope,
                strength = glassColors.pressGlow,
                position = { size, _ -> Offset(thumbCenter(size.width), size.height / 2f) }
            )
        }
    val glow = if (highlight != null && enabled) highlight.gestureModifier else Modifier

    val trackCopy = rememberLayerBackdrop()
    val labelsCopy = rememberLayerBackdrop()
    val contentScale = { lerp(1f, lensStyle.contentScale, animation.pressProgress) }
    val lensTrack = remember(trackCopy, animation, lensStyle.contentScale) { ShrunkBackdrop(trackCopy, contentScale) }
    val lensLabels = remember(labelsCopy, animation, lensStyle.contentScale) { ShrunkBackdrop(labelsCopy, contentScale) }
    // The resting capsule as the lens sees it, under the labels: as the lens starts to lift it shows exactly what was
    // there, and the capsule fades out from between the track and the labels.
    val lensCapsule = rememberCanvasBackdrop { drawRect(thumbColor, alpha = 1f - animation.pressProgress) }
    val lensBackdrop =
        if (backdrop == null) rememberCombinedBackdrop(lensTrack, lensCapsule, lensLabels)
        else rememberCombinedBackdrop(backdrop, lensTrack, lensCapsule, lensLabels)

    // The drawn track: lower than the touch area and centered in it.
    val trackBounds = Modifier.wrapContentHeight().height(style.trackHeight).fillMaxWidth()
    val dim = if (enabled) Modifier else Modifier.alpha(style.disabledAlpha)

    Box(
        modifier
            .then(gesture)
            .then(glow)
            .segmentedSize(maxOf(style.trackHeight, MinTouchHeight)),
        propagateMinConstraints = true
    ) {
        if (backdrop != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .then(trackBounds)
                    .glassPanel(backdrop, style.panel, style.edge, glassColors.panelColor)
                    .then(highlight?.modifier ?: Modifier)
            )
        }

        // What you see at rest. The lens replaces the part of it that it covers.
        Box(
            dim.cutOutThumb(
                animation,
                thumbSize = {
                    Size(
                        thumbWidth(size.width).fastRoundToInt().toFloat(),
                        thumbHeight(size.height).fastRoundToInt().toFloat()
                    )
                },
                thumbLeft = { thumbLeft(size.width) }
            ),
            propagateMinConstraints = true
        ) {
            if (backdrop == null) {
                Box(Modifier.matchParentSize().then(trackBounds).background(style.trackColor, solidShape()))
            }
            Box(
                Modifier
                    .matchParentSize()
                    .asThumb {
                        scaleX = animation.stretchedScaleX
                        scaleY = animation.stretchedScaleY
                    }
                    .testTag(SegmentThumbTestTag)
                    .then(
                        if (backdrop != null) Modifier
                        else Modifier.dropShadow(solidShape()) {
                            radius = style.thumbShadowRadius.toPx()
                            offset = Offset(0f, style.thumbShadowOffsetY.toPx())
                            color = style.thumbShadowColor
                            alpha = 1f - animation.pressProgress
                        }
                    )
                    .drawBehind {
                        drawRoundRect(
                            thumbColor,
                            cornerRadius = CornerRadius(size.height / 2f),
                            alpha = (1f - animation.pressProgress).fastCoerceIn(0f, 1f)
                        )
                    }
            )
            Row(Modifier.selectableGroup().padding(horizontal = style.thumbInset)) {
                repeat(count) { index ->
                    Segment(
                        style,
                        Modifier.semantics(mergeDescendants = true) {
                            // One value out of several, not a way to another page: a radio button, not a tab.
                            role = Role.RadioButton
                            this.selected = index == selectedIndex
                            if (enabled) {
                                onClick { choose(index, lifted = false, soft = true); true }
                            } else {
                                disabled()
                            }
                        }
                    ) { content(index) }
                }
            }
        }

        if (!rememberLensNeeded(animation)) return@Box

        // The track and the labels again, only to be seen in the lens: never shown and not in the semantics tree.
        Box(Modifier.matchParentSize().clearAndSetSemantics {}.alpha(0f).layerBackdrop(trackCopy)) {
            if (backdrop == null) {
                Box(Modifier.matchParentSize().then(trackBounds).background(style.trackColor, solidShape()))
            } else {
                Box(
                    Modifier
                        .matchParentSize()
                        .then(trackBounds)
                        .glassEdge(style.edge, scaleX = { 1f }, scaleY = { 1f })
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = animation.pressProgress
                                colorControls(saturation = style.panel.saturation)
                                blur(lerp(style.panel.blur.toPx(), glassColors.lensSeenBlur.toPx(), progress))
                                lens(
                                    style.panel.rimWidth.toPx() * progress,
                                    style.panel.rimRefraction.toPx() * progress
                                )
                            },
                            highlight = { Highlight.Default.copy(alpha = animation.pressProgress) },
                            onDrawSurface = {
                                val progress = animation.pressProgress
                                drawRect(
                                    glassColors.panelColor,
                                    alpha = lerp(1f, glassColors.lensSeenSurfaceAlpha, progress)
                                )
                            }
                        )
                        .then(highlight?.modifier ?: Modifier)
                )
            }
        }
        Row(
            Modifier
                .matchParentSize()
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(labelsCopy)
                .padding(horizontal = style.thumbInset)
        ) {
            repeat(count) { index ->
                Segment(
                    style,
                    Modifier.graphicsLayer {
                        val progress = animation.pressProgress
                        val scale = lerp(1f, lensStyle.tabLiftScale, progress)
                        scaleX = scale
                        scaleY = scale
                        // Turns into the accent color as the lens lifts, without a jump.
                        colorFilter =
                            if (progress <= 0f) null
                            else ColorFilter.tint(
                                accentColor.copy(alpha = accentColor.alpha * progress.fastCoerceIn(0f, 1f)),
                                BlendMode.SrcAtop
                            )
                    }
                ) { content(index) }
            }
        }

        // The lens. There is none of it until the capsule lifts: at rest everything above is plain drawing, so no
        // seam and no doubled text.
        Box(
            Modifier
                .matchParentSize()
                .asThumb {}
                .glassThumb(
                    backdrop = lensBackdrop,
                    animation = animation,
                    lens = lensStyle,
                    edge = style.edge,
                    seeThroughAtRest = false,
                    drawResting = {}
                )
        )
    }
}

/**
 * [LiquidGlassSegmentedControl] with a line of text in each segment. The text uses [LiquidGlassSegmentedControlStyle]'s
 * `labelColor` and `labelSize`; a label too long for its segment is cut off with an ellipsis.
 *
 * @param labels one label per segment.
 */
@Composable
fun LiquidGlassSegmentedControl(
    selectedIndex: Int,
    onSelectedIndexChange: (index: Int) -> Unit,
    labels: List<String>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: LiquidGlassSegmentedControlStyle = LiquidGlassDefaults.segmentedControlStyle(darkTheme),
    accentColor: Color = if (darkTheme) Color.White else Color.Black,
) = LiquidGlassSegmentedControl(
    selectedIndex = selectedIndex,
    onSelectedIndexChange = onSelectedIndexChange,
    count = labels.size,
    modifier = modifier,
    enabled = enabled,
    backdrop = backdrop,
    darkTheme = darkTheme,
    style = style,
    accentColor = accentColor,
) { index ->
    BasicText(
        text = labels[index],
        style = TextStyle(color = style.labelColor, fontSize = style.labelSize, fontWeight = FontWeight.Medium),
        overflow = TextOverflow.Ellipsis,
        maxLines = 1
    )
}

@Composable
private fun RowScope.Segment(
    style: LiquidGlassSegmentedControlStyle,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(horizontal = style.labelPadding),
        contentAlignment = Alignment.Center
    ) { content() }
}

/**
 * The given width, or the content's own when it is left open; [height] however the content would like to be. The
 * intrinsic width is only asked for when needed, so content that has none still works in a control of a given width.
 */
private fun Modifier.segmentedSize(height: Dp): Modifier = layout { measurable, constraints ->
    val width =
        if (constraints.hasFixedWidth) constraints.maxWidth
        else measurable.maxIntrinsicWidth(constraints.maxHeight)
            .coerceIn(constraints.minWidth, constraints.maxWidth)
    val tall = height.roundToPx().coerceIn(constraints.minHeight, constraints.maxHeight)
    val placeable = measurable.measure(Constraints.fixed(width, tall))
    layout(width, tall) { placeable.place(0, 0) }
}

/** The capsule's animation, and where it was last sent: the animation itself only learns that a frame later. */
private class SegmentThumb(val animation: DampedDragAnimation, var target: Int) {

    /** A finger has brought the lens to itself; other moves wait until it is gone. */
    var held = false

    fun hold(value: Float) {
        held = true
        animation.softSlide = true
        animation.press()
        animation.updateValue(value)
    }

    fun drag(value: Float) {
        animation.softSlide = false
        animation.updateValue(value)
    }

    /** As a lens, for what the user did. [soft] is the slower spring of a tap. */
    fun glide(index: Int, soft: Boolean) {
        target = index
        animation.softSlide = soft
        animation.animateToValue(index.toFloat())
    }

    /** As the solid capsule. */
    fun slide(index: Int) {
        target = index
        animation.softSlide = true
        animation.updateValue(index.toFloat())
    }
}

/**
 * Waits for the finger to lift or to move sideways and returns that change, consumed. Returns null if the touch is not
 * for the control: it moved up or down first, something else took it, or it was cancelled.
 */
private suspend fun AwaitPointerEventScope.awaitTapOrDrag(down: PointerInputChange): PointerInputChange? {
    while (true) {
        val change = awaitPointerEvent().changes.fastFirstOrNull { it.id == down.id }
        if (change == null || change.isConsumed) return null
        val moved = change.position - down.position
        if (abs(moved.y) > viewConfiguration.touchSlop && abs(moved.y) > abs(moved.x)) return null
        if (!change.pressed || abs(moved.x) > viewConfiguration.touchSlop) {
            change.consume()
            return change
        }
        // A scrolling parent takes its turn after us; look again once it had it.
        val after = awaitPointerEvent(PointerEventPass.Final).changes.fastFirstOrNull { it.id == down.id }
        if (after?.isConsumed == true) return null
    }
}

/** The next change of a finger the control has taken, or null if the gesture is cancelled. */
private suspend fun AwaitPointerEventScope.awaitDrag(id: PointerId): PointerInputChange? {
    val change = awaitPointerEvent().changes.fastFirstOrNull { it.id == id }
    if (change == null || change.isConsumed) return null
    change.consume()
    return change
}
