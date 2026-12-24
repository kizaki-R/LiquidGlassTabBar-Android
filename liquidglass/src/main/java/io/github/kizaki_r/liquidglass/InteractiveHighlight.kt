// Adapted from Kyant0/AndroidLiquidGlass catalog sample (Apache License 2.0), see NOTICE.
package io.github.kizaki_r.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.RuntimeShader
import com.kyant.backdrop.asComposeShader
import com.kyant.backdrop.isRuntimeShaderSupported
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** How far the glow of a [FingerGlow] already reaches when the press starts, as a fraction of its radius. */
private const val GlowStartRadius = 0.35f

/**
 * A second look for [InteractiveHighlight], for small see-through controls. White light alone cannot be seen on light
 * glass, so the whole surface is shaded by [shade] and the [light] at the finger stands out against it. It spreads
 * from the finger to [radius] and needs no shader, so it follows the finger on every API level.
 */
internal data class FingerGlow(val light: Color, val shade: Color, val radius: Dp)

/** Soft radial glow on the glass panel that follows the finger while pressed. */
internal class InteractiveHighlight(
    val animationScope: CoroutineScope,
    // 1 = full glow; 0 = off. The additive white glow is invisible on a light panel but lifts a dark
    // panel to gray, so the dark theme turns it off (a dark lens interior should match the bar).
    val strength: Float = 1f,
    val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset },
    // Null = the bar's glow: additive white, much wider than the panel is high.
    private val glow: FingerGlow? = null
) {

    private val pressProgressAnimationSpec =
        spring(0.5f, 300f, 0.001f)
    private val positionAnimationSpec =
        spring(0.5f, 300f, Offset.VisibilityThreshold)

    private val pressProgressAnimation =
        Animatable(0f, 0.001f)
    private val positionAnimation =
        Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero

    private val shader =
        if (glow == null && isRuntimeShaderSupported()) {
            RuntimeShader(
                """
uniform float2 size;
layout(color) uniform half4 color;
uniform float radius;
uniform float2 position;

half4 main(float2 coord) {
    float dist = distance(coord, position);
    float intensity = smoothstep(radius, radius * 0.5, dist);
    return color * intensity;
}"""
            )
        } else {
            null
        }

    val modifier: Modifier =
        Modifier.drawWithContent {
            val progress = pressProgressAnimation.value
            if (progress > 0f && strength > 0f) {
                if (glow != null) {
                    drawFingerGlow(glow, (progress * strength).fastCoerceIn(0f, 1f))
                } else if (shader != null) {
                    drawRect(
                        Color.White.copy(0.08f * progress * strength),
                        blendMode = BlendMode.Plus
                    )
                    shader.apply {
                        val position = position(size, positionAnimation.value)
                        setFloatUniform("size", size.width, size.height)
                        setColorUniform("color", Color.White.copy(0.15f * progress * strength))
                        setFloatUniform("radius", size.minDimension * 1.5f)
                        setFloatUniform(
                            "position",
                            position.x.fastCoerceIn(0f, size.width),
                            position.y.fastCoerceIn(0f, size.height)
                        )
                    }
                    drawRect(
                        ShaderBrush(shader.asComposeShader()),
                        blendMode = BlendMode.Plus
                    )
                } else {
                    drawRect(
                        Color.White.copy(0.25f * progress * strength),
                        blendMode = BlendMode.Plus
                    )
                }
            }

            drawContent()
        }

    private fun DrawScope.drawFingerGlow(glow: FingerGlow, amount: Float) {
        drawRect(glow.shade, alpha = amount)
        val finger = position(size, positionAnimation.value)
        val center = Offset(finger.x.fastCoerceIn(0f, size.width), finger.y.fastCoerceIn(0f, size.height))
        drawRect(
            Brush.radialGradient(
                0f to glow.light,
                0.45f to glow.light.copy(alpha = glow.light.alpha * 0.5f),
                1f to glow.light.copy(alpha = 0f),
                center = center,
                radius = (glow.radius.toPx() * lerp(GlowStartRadius, 1f, amount)).coerceAtLeast(1f)
            ),
            alpha = amount
        )
    }

    /** Starts the glow at [at]. [gestureModifier] calls it itself; a control with its own gesture calls it instead. */
    fun press(at: Offset) {
        startPosition = at
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { positionAnimation.snapTo(startPosition) }
        }
    }

    /** Moves the glow with the finger. */
    fun moveTo(at: Offset) {
        animationScope.launch { positionAnimation.snapTo(at) }
    }

    /** Fades the glow out on its way back to where it started. */
    fun release() {
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
        }
    }

    val gestureModifier: Modifier =
        Modifier.pointerInput(animationScope) {
            inspectDragGestures(
                onDragStart = { down -> press(down.position) },
                onDragEnd = { release() },
                onDragCancel = { release() }
            ) { change, _ -> moveTo(change.position) }
        }
}
