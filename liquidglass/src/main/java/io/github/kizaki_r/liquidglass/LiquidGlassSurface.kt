package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop

/** Every tunable value of [LiquidGlassSurface]. Use [LiquidGlassDefaults.surfaceStyle]. */
@Immutable
data class LiquidGlassSurfaceStyle(
    /** Corner radius of a rounded rectangle; [Dp.Unspecified] = a capsule. */
    val cornerRadius: Dp = Dp.Unspecified,
    /** The frosted glass over the page. */
    val panel: LiquidGlassPanel = LiquidGlassPanel(blur = 14.dp, saturation = 1.5f),
    /** Lines along the edge. Off by default. */
    val edge: LiquidGlassEdge = LiquidGlassEdge(),
    /** Color (with alpha) of the glass surface; lower alpha shows more of the page and is harder to read on. */
    val glassColor: Color,
    /** Fill used instead of glass where there is no backdrop. */
    val flatColor: Color,
)

/** The default surface style for a light or a dark app theme. Without blur (below API 31) it is more opaque. */
fun LiquidGlassDefaults.surfaceStyle(darkTheme: Boolean): LiquidGlassSurfaceStyle =
    if (darkTheme) {
        LiquidGlassSurfaceStyle(
            glassColor = Color(0xFF242428).copy(alpha = glassAlpha(0.78f)),
            flatColor = Color.White.copy(alpha = 0.12f),
        )
    } else {
        LiquidGlassSurfaceStyle(
            glassColor = Color(0xFFFAFAFA).copy(alpha = glassAlpha(0.68f)),
            flatColor = Color.Black.copy(alpha = 0.07f),
        )
    }

/**
 * A still panel of frosted glass for a small floating group, such as a player bar. It does nothing when touched, but
 * touches on it do not reach the page behind.
 *
 * Put it in [LiquidGlassScaffold]'s `bar` slot so that it refracts the page; without a backdrop it is a flat
 * translucent fill. There is no glass on glass: inside it [LocalLiquidGlassBackdrop] is null, so a
 * [LiquidGlassButton] on it is flat.
 *
 * The content brings its own padding and colors.
 *
 * @param backdrop the content to refract; defaults to the one provided by [LiquidGlassScaffold], null = flat.
 * @param darkTheme picks the default [style]; pass your app's theme, not necessarily the system's.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: LiquidGlassSurfaceStyle = LiquidGlassDefaults.surfaceStyle(darkTheme),
    content: @Composable BoxScope.() -> Unit
) {
    val glass =
        if (backdrop != null) {
            Modifier.glassPanel(backdrop, style.panel, style.edge, style.glassColor, cornerRadius = style.cornerRadius)
        } else {
            Modifier.clip(solidShape(style.cornerRadius)).background(style.flatColor)
        }
    Box(
        modifier
            .then(glass)
            .semantics { isTraversalGroup = true }
            .pointerInput(Unit) {}
    ) {
        CompositionLocalProvider(LocalLiquidGlassBackdrop provides null) { content() }
    }
}
