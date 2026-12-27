package io.github.kizaki_r.liquidglass

import android.os.Build
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

/**
 * Opacity of a see-through surface: [blurred] where the page behind it can be blurred (API 31), otherwise nearly
 * opaque, so that sharp text behind it does not compete with the labels.
 */
internal fun glassAlpha(blurred: Float): Float = if (Build.VERSION.SDK_INT >= 31) blurred else 0.95f

/** A capsule, or a rounded rectangle if a radius is given: the shapes the glass can take. */
internal fun glassShape(cornerRadius: Dp = Dp.Unspecified): Shape =
    if (cornerRadius.isSpecified) RoundedRectangle(cornerRadius) else Capsule()

/**
 * The same for a surface without glass. Clipping to the continuous curve of [glassShape] is not anti-aliased, which the
 * light along the edge of the glass hides; on a plain fill the steps show. Circular corners are smooth.
 */
internal fun solidShape(cornerRadius: Dp = Dp.Unspecified): Shape =
    if (cornerRadius.isSpecified) RoundedCornerShape(cornerRadius) else CircleShape

/**
 * A capsule of frosted glass that stays in place: the bar of the tab bar, a button, a floating group.
 *
 * @param color the surface drawn over the blurred content; its alpha decides how much shows through.
 * @param grow scale of the whole surface, e.g. a little above 1 while it is pressed.
 * @param cornerRadius makes it a rounded rectangle instead of a capsule.
 * @param tone limits on how dark or bright the glass may get, for labels on it; null leaves it as it is.
 */
internal fun Modifier.glassPanel(
    backdrop: Backdrop,
    panel: LiquidGlassPanel,
    edge: LiquidGlassEdge,
    color: Color,
    grow: () -> Float = { 1f },
    cornerRadius: Dp = Dp.Unspecified,
    tone: GlassTone? = null
): Modifier {
    // With limits, the surface color is mixed in by the shader that holds them. Without that shader, only a more
    // opaque surface can hold them.
    val shaded = tone != null && isGlassToneSupported
    val surface = if (tone != null && !shaded) color.copy(alpha = tone.surfaceAlpha(color)) else color
    return this
        .glassEdge(edge, scaleX = grow, scaleY = grow, cornerRadius = cornerRadius)
        .drawBackdrop(
            backdrop = backdrop,
            shape = { glassShape(cornerRadius) },
            effects = {
                colorControls(saturation = panel.saturation)
                blur(panel.blur.toPx())
                // Narrow refracting rim with a little dispersion; the middle stays readable.
                lens(
                    panel.rimWidth.toPx(),
                    panel.rimRefraction.toPx(),
                    chromaticAberration = true
                )
                if (tone != null && shaded) glassToneEffect(color, tone)
            },
            layerBlock = {
                val scale = grow()
                scaleX = scale
                scaleY = scale
            },
            onDrawSurface = { if (!shaded) drawRect(surface) }
        )
}

/**
 * The moving capsule of a control. At rest it is whatever [drawResting] paints; while pressed it lifts into a lens
 * that bends [backdrop] at its rim, and it stretches with the speed of [animation].
 *
 * The lens is drawn in the thumb's unscaled space, hence the divisions by `liftScaleX`: the lifted thumb is that much
 * larger on screen.
 *
 * @param backdrop what is seen through the lens. Where it is transparent the page itself stays visible, unbent.
 * @param shadow shadow for a press progress above 0 (resting) up to 1 (lifted).
 * @param seeThroughAtRest false if [drawResting] alone makes up the resting thumb. Then nothing of [backdrop] is drawn
 *   until it lifts, which saves work and keeps a translucent track from being drawn twice.
 * @param drawResting paints the resting surface with the given alpha, which goes to 0 as the lens lifts.
 */
internal fun Modifier.glassThumb(
    backdrop: Backdrop,
    animation: DampedDragAnimation,
    lens: LiquidGlassLens,
    edge: LiquidGlassEdge,
    shadow: (progress: Float) -> Shadow = { progress -> Shadow(alpha = progress) },
    seeThroughAtRest: Boolean = true,
    drawResting: DrawScope.(alpha: Float) -> Unit
): Modifier = this
    .glassEdge(
        edge,
        scaleX = { animation.stretchedScaleX },
        scaleY = { animation.stretchedScaleY },
        alpha = { animation.pressProgress }
    )
    .drawBackdrop(
        backdrop = backdrop,
        shape = { Capsule() },
        effects = {
            // Edge-only refraction + dispersion: content in the middle of the lens is barely magnified.
            val strength = animation.pressProgress / lens.liftScaleX
            glassLens(
                refractionHeight = lens.rimWidth.toPx() * strength,
                refractionAmount = lens.rimRefraction.toPx() * strength,
                dispersionHeight = lens.dispersionWidth.toPx() * strength,
                dispersionAmount = lens.dispersion.toPx() * strength
            )
        },
        // Null at rest: a highlight or shadow with alpha 0 would still be recorded.
        highlight = { animation.pressProgress.ifLifted { Highlight.Default.copy(alpha = it) } },
        shadow = { animation.pressProgress.ifLifted(shadow) },
        // Narrow top-lit bevel: darkens only the rim, the interior stays bright.
        innerShadow = {
            animation.pressProgress.ifLifted { progress ->
                InnerShadow(
                    radius = lens.innerShadowRadius * progress,
                    offset = DpOffset(0.dp, lens.innerShadowOffsetY * progress),
                    alpha = lens.innerShadowAlpha * progress
                )
            }
        },
        layerBlock = {
            scaleX = animation.stretchedScaleX
            scaleY = animation.stretchedScaleY
        },
        onDrawBackdrop = { draw -> if (seeThroughAtRest || animation.pressProgress > 0f) draw() },
        onDrawSurface = { drawResting(1f - animation.pressProgress) }
    )

/**
 * The solid surface of a resting thumb, fading as the lens lifts. It is drawn over the glass and not inside it, because
 * the glass is clipped to its shape without anti-aliasing, which shows on a white thumb over a dark track. Draw a round
 * rect, which is smooth everywhere, and not the continuous curve of the glass. Use it with `seeThroughAtRest = false`
 * and an empty `drawResting`, and put it before [glassThumb].
 *
 * @param alpha opacity for a press progress from 0 (resting) to 1 (lifted).
 * @param draw paints the surface with that opacity; its size is that of the resting thumb.
 */
internal fun Modifier.solidThumb(
    animation: DampedDragAnimation,
    alpha: (progress: Float) -> Float = { 1f - it },
    draw: DrawScope.(alpha: Float) -> Unit
): Modifier = drawWithContent {
    drawContent()
    val a = alpha(animation.pressProgress.coerceIn(0f, 1f))
    if (a <= 0f) return@drawWithContent
    scale(animation.stretchedScaleX, animation.stretchedScaleY) { draw(a) }
}

/**
 * True from the first frame in which the thumb lifts, and from then on. A control inside a page builds its lens, and the
 * recordings the lens shows, only then: at rest they draw nothing, yet they cost more to build than the rest of the
 * control, all in the one frame in which a page full of controls opens.
 */
@Composable
internal fun rememberLensNeeded(animation: DampedDragAnimation): Boolean {
    val lifted by remember(animation) { derivedStateOf { animation.pressProgress > 0f } }
    val once = remember { booleanArrayOf(false) }
    if (lifted) once[0] = true
    return once[0]
}

private inline fun <T> Float.ifLifted(block: (progress: Float) -> T): T? = if (this > 0f) block(this) else null

/**
 * Leaves out the part of the content that the thumb covers. A control inside the page cannot record the page (it would
 * record itself), so its lens shows only a bent copy of the control's own track, with the page showing through the
 * rest. Without this the straight track would be visible behind the bent one. Use it with `seeThroughAtRest = false`,
 * and put `layerBackdrop` after it: a recording made before it would have the hole in it.
 *
 * This clips instead of erasing with `BlendMode.DstOut`, which would need an offscreen layer for every frame of a drag.
 *
 * @param thumbSize unscaled size of the thumb in px.
 * @param thumbLeft left edge of the unscaled thumb in px, from the left edge of this node; it is centered vertically.
 */
internal fun Modifier.cutOutThumb(
    animation: DampedDragAnimation,
    thumbSize: DrawScope.() -> Size,
    thumbLeft: DrawScope.() -> Float
): Modifier = this
    .drawWithContent {
        // At rest the thumb paints its own surface over the track.
        if (animation.pressProgress <= 0f) {
            drawContent()
            return@drawWithContent
        }
        val thumb = thumbSize()
        // The same outline as the thumb's: its curve is not a circular arc, and it is scaled together with the thumb.
        val path = Path().apply { addOutline(Capsule().createOutline(thumb, layoutDirection, this@drawWithContent)) }
        path.transform(
            Matrix().apply {
                translate(thumbLeft() + thumb.width / 2f, size.height / 2f)
                scale(animation.stretchedScaleX, animation.stretchedScaleY)
                translate(-thumb.width / 2f, -thumb.height / 2f)
            }
        )
        clipPath(path, ClipOp.Difference) { this@drawWithContent.drawContent() }
    }
