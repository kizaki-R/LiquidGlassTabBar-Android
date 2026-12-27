package io.github.kizaki_r.liquidglass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.isRuntimeShaderSupported
import org.intellij.lang.annotations.Language
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Keeps the labels readable whatever scrolls behind the glass. Off by default.
 *
 * On a bar whose panel is lighter than the labels, what shows through is never darker than the limit; on a darker one,
 * never brighter. Content well on the harmless side of the limit looks as it does without this; content far on the
 * other side ends up as an almost flat tone.
 *
 * From Android 13 the limit is applied pixel by pixel after the blur, so the glass stays as see-through as its
 * [LiquidGlassColors.panelColor] says. Below that there is no shader, and the panel is made opaque enough to hold the
 * limit over any content.
 */
@Immutable
data class LiquidGlassLegibility(
    /**
     * Lowest contrast (WCAG ratio, 1 to 21) between the labels and the glass behind them. 1 = off; 4.5 is level AA. The
     * selected tab gets it as well: the glass under its pill is held to what the bar's `accentColor` needs, so the pill
     * can be lighter or darker than the rest of the bar.
     */
    val minContrast: Float = 1f,
    /**
     * The color your unselected tab labels are drawn in. Unspecified = black in a light theme, white in a dark one.
     * A color that cannot reach [minContrast] on any glass gets plain white or black behind it.
     */
    val labelColor: Color = Color.Unspecified,
)

/** Limits on the relative luminance (0..1) of the glass surface. */
@Immutable
internal data class GlassTone(val floor: Float = 0f, val ceiling: Float = 1f)

/** The color of the unselected labels. */
internal fun LiquidGlassLegibility.labels(darkTheme: Boolean): Color =
    labelColor.takeOrElse { if (darkTheme) Color.White else Color.Black }

/**
 * The limits that [minContrast] asks of the glass behind [labels], or null when it is off. [panel] is the surface color
 * of the glass, [pill] what lies between the glass and the labels, if anything does.
 */
internal fun glassTone(minContrast: Float, labels: Color, panel: Color, pill: Color = Color.Transparent): GlassTone? {
    if (minContrast <= 1f) return null
    val label = labels.luminance()
    val ratio = minContrast
    // The glass stays on the side of the labels that the panel is on. The label alone does not say: a mid-tone one
    // (a blue, say) stands out more against black, yet on a light bar it needs the glass kept light.
    return if (panel.luminance() > label) {
        val floor = (ratio * (label + 0.05f) - 0.05f).coerceIn(0f, 1f)
        GlassTone(floor = max(floor, underPill(floor, pill)))
    } else {
        val ceiling = ((label + 0.05f) / ratio - 0.05f).coerceIn(0f, 1f)
        GlassTone(ceiling = min(ceiling, underPill(ceiling, pill)))
    }
}

/** What the glass under [pill] has to be, so that pill and glass together still have the luminance [limit]. */
private fun underPill(limit: Float, pill: Color): Float {
    if (pill.alpha >= 1f) return limit
    val encoded = (encode(limit) - pill.alpha * pill.luma()) / (1f - pill.alpha)
    return decode(encoded.coerceIn(0f, 1f))
}

/**
 * The opacity [surface] needs for the limits to hold over black and over white content: the way to keep them where
 * the content cannot be changed pixel by pixel.
 */
internal fun GlassTone.surfaceAlpha(surface: Color): Float {
    val luma = surface.luma()
    var alpha = surface.alpha
    if (floor > 0f) alpha = max(alpha, if (luma > 0f) encode(floor) / luma else 1f)
    if (ceiling < 1f) alpha = max(alpha, if (luma < 1f) (1f - encode(ceiling)) / (1f - luma) else 1f)
    return alpha.coerceIn(0f, 1f)
}

// The plain 2.2 curve is close enough to sRGB here, and the shader uses the same.
private fun encode(linear: Float): Float = linear.pow(1f / 2.2f)

private fun decode(encoded: Float): Float = encoded.pow(2.2f)

private fun Color.luma(): Float {
    val c = convert(ColorSpaces.Srgb)
    return 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
}

@Language("AGSL")
private const val GlassToneShader = """
uniform shader content;

uniform float4 surface;
uniform float floorLum;
uniform float ceilingLum;

half4 main(float2 coord) {
    float4 behind = float4(content.eval(coord));
    // The surface color over the blurred content, as drawing it on top would do.
    float alpha = surface.a + behind.a * (1.0 - surface.a);
    if (alpha <= 0.0) return half4(0.0);
    float3 color = (surface.rgb * surface.a + behind.rgb * (1.0 - surface.a)) / alpha;

    float3 lin = pow(max(color, float3(0.0)), float3(2.2));
    float lum = dot(lin, float3(0.2126, 0.7152, 0.0722));

    // Soft knees: near the limit the shading survives, where a hard clamp would cut it off. Content far beyond the
    // limit still ends up almost flat: the guarantee leaves it little room.
    float knee = max(min(floorLum, 1.0 - floorLum), 0.001);
    if (floorLum > 0.0 && lum < floorLum + knee) {
        float target = floorLum + knee * exp((lum - floorLum - knee) / knee);
        // Toward white, which keeps the hue.
        lin = mix(lin, float3(1.0), clamp((target - lum) / max(1.0 - lum, 0.0001), 0.0, 1.0));
    }
    knee = max(min(0.5 * ceilingLum, 1.0 - ceilingLum), 0.001);
    if (ceilingLum < 1.0 && lum > ceilingLum - knee) {
        float target = max(ceilingLum - knee * exp((ceilingLum - knee - lum) / knee), 0.0);
        lin *= target / max(lum, 0.0001);
    }
    return half4(float4(pow(lin, float3(1.0 / 2.2)) * alpha, alpha));
}"""

/** True where the limits can be applied pixel by pixel. */
internal val isGlassToneSupported: Boolean get() = isRuntimeShaderSupported()

/**
 * Draws [surface] over the content and holds the result inside [tone]; it replaces drawing the surface on top.
 *
 * @param strength 1 = the full limits, 0 = none (the lifted lens is meant to be see-through).
 */
internal fun BackdropEffectScope.glassToneEffect(surface: Color, tone: GlassTone, strength: Float = 1f) {
    val color = surface.convert(ColorSpaces.Srgb)
    runtimeShaderEffect("GlassTone", GlassToneShader, "content") {
        setFloatUniform("surface", color.red, color.green, color.blue, color.alpha)
        setFloatUniform("floorLum", tone.floor * strength)
        setFloatUniform("ceilingLum", 1f - (1f - tone.ceiling) * strength)
    }
}
