package io.github.kizaki_r.liquidglass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.takeOrElse
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Wraps your screen so [LiquidGlassTabBar] can refract what is behind it. Put your real screen in [content] and
 * the bar in [bar]; no other setup is needed. Other glass that floats over the page, such as [LiquidGlassIconButton] or
 * [LiquidGlassSurface], goes in [bar] as well.
 *
 * ```
 * LiquidGlassScaffold(
 *     bar = {
 *         LiquidGlassTabBar(
 *             selectedIndex = selected, onTabSelected = { selected = it }, tabsCount = 4,
 *             modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 20.dp),
 *         ) { ... LiquidGlassTab { Icon(...) } ... }
 *     },
 * ) {
 *     MyScreen()   // draw edge to edge: it must extend under the bar
 * }
 * ```
 *
 * [content] is drawn first and recorded; [bar] is drawn on top, so the bar is never part of what it refracts.
 * Where [content] draws nothing, the recording holds the theme's window background, if that is a plain color and is
 * not a light one in dark mode. If something else shows through there, give its color as [backgroundColor], or draw it
 * inside [content] if it is an image.
 *
 * - A dialog, popup or bottom sheet is a window of its own and cannot see this recording at the right place. For glass in
 *   there, put another [LiquidGlassScaffold] inside that window.
 * - Do not scale the bar alone, for example with `Modifier.scale`: what it shows would no longer line up with the page.
 *   Animate the whole scaffold, or move the bar with an offset.
 * - Never use the backdrop inside the content it records. Glass would be drawing itself, and the app crashes in native
 *   code. [content] does not get this backdrop, so it can only happen with one you pass around yourself.
 *
 * @param backgroundColor the color behind [content], where [content] does not draw one itself. It is only used for what
 * the glass shows; it is not drawn on the screen. Unspecified = the theme's window background, as described above.
 */
@Composable
fun LiquidGlassScaffold(
    modifier: Modifier = Modifier,
    bar: @Composable BoxScope.() -> Unit,
    backgroundColor: Color = Color.Unspecified,
    content: @Composable () -> Unit,
) {
    // Where content draws no background the recording would be transparent there, and the sharp screen would show
    // through its blurred copy in the bar. So the recording starts with what the window paints behind everything.
    // Read through a State: a new backdrop would not learn where it is until the next layout.
    val behind by rememberUpdatedState(backgroundColor.takeOrElse { windowBackgroundColor() })
    val backdrop = rememberLayerBackdrop {
        if (behind.isSpecified) drawRect(behind)
        drawContent()
    }
    Box(modifier) {
        Box(Modifier.layerBackdrop(backdrop).fillMaxSize()) { content() }
        CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdrop) {
            bar()
        }
    }
}
