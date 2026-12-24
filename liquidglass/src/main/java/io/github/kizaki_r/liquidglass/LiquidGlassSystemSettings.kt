package io.github.kizaki_r.liquidglass

import android.app.UiModeManager
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.max

/**
 * What the system's accessibility settings ask of glass. Android has no public "reduce transparency" setting; if your
 * app has its own, set [contrast] to 1.
 */
@Immutable
data class LiquidGlassSystemSettings(
    /** How much more contrast was asked for, 0 to 1: color contrast (Android 14+), high contrast text (Android 16+). */
    val contrast: Float = 0f,
    /** Animations are turned off. */
    val removeAnimations: Boolean = false,
)

/**
 * This style adjusted to [settings], and unchanged when they ask for nothing: more contrast makes the glass more
 * opaque, the resting pill stronger and the edge stronger; without animations there is no jelly stretch and no rubber band.
 * This is for the tab bar; the styles of the other controls have no such function yet.
 *
 * ```
 * style = LiquidGlassDefaults.style(darkTheme).adaptedTo(rememberLiquidGlassSystemSettings())
 * ```
 */
fun LiquidGlassStyle.adaptedTo(settings: LiquidGlassSystemSettings): LiquidGlassStyle {
    var style = this
    val c = settings.contrast.coerceIn(0f, 1f)
    if (c > 0f) {
        style = style.copy(
            colors = colors.copy(
                panelColor = colors.panelColor.copy(alpha = lerp(colors.panelColor.alpha, 1f, c)),
                restingPillColor = colors.restingPillColor.copy(
                    alpha = (colors.restingPillColor.alpha * (1f + c)).coerceAtMost(1f)
                ),
                lensSeenSurfaceAlpha = lerp(colors.lensSeenSurfaceAlpha, 1f, c),
            ),
            // The dark line shows on light pages, the light one on dark pages.
            edge = edge.copy(
                outlineAlpha = max(edge.outlineAlpha, 0.6f * c),
                outlineTopBottom = max(edge.outlineTopBottom, c),
                lightAlpha = max(edge.lightAlpha, 0.5f * c),
            ),
        )
    }
    // Springs already finish at once when animations are off; what is left are the deformations tied to the finger.
    if (settings.removeAnimations) {
        style = style.copy(
            motion = motion.copy(jellyStretchX = 0f, jellyStretchY = 0f),
            metrics = metrics.copy(maxRubberBand = 0.dp),
        )
    }
    return style
}

/** The [LiquidGlassSystemSettings] of this device, updated when they change. */
@Composable
fun rememberLiquidGlassSystemSettings(): LiquidGlassSystemSettings {
    val context = LocalContext.current
    var settings by remember(context) { mutableStateOf(readSystemSettings(context)) }
    DisposableEffect(context) {
        val update = { settings = readSystemSettings(context) }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = update()
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        val stopContrast = if (Build.VERSION.SDK_INT >= 34) listenToContrast(context, update) else null
        val stopText = if (Build.VERSION.SDK_INT >= 36) listenToContrastText(context, update) else null
        // Anything may have changed between the first read and the registrations.
        update()
        onDispose {
            resolver.unregisterContentObserver(observer)
            stopContrast?.invoke()
            stopText?.invoke()
        }
    }
    return settings
}

private fun readSystemSettings(context: Context): LiquidGlassSystemSettings {
    var contrast = 0f
    if (Build.VERSION.SDK_INT >= 34) contrast = colorContrast(context)
    if (Build.VERSION.SDK_INT >= 36 && isHighContrastText(context)) contrast = 1f
    val scale = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    return LiquidGlassSystemSettings(contrast = contrast.coerceIn(0f, 1f), removeAnimations = scale == 0f)
}

@RequiresApi(34)
private fun colorContrast(context: Context): Float =
    context.getSystemService(UiModeManager::class.java)?.contrast ?: 0f

@RequiresApi(34)
private fun listenToContrast(context: Context, update: () -> Unit): (() -> Unit)? {
    val manager = context.getSystemService(UiModeManager::class.java) ?: return null
    val listener = UiModeManager.ContrastChangeListener { update() }
    manager.addContrastChangeListener(context.mainExecutor, listener)
    return { manager.removeContrastChangeListener(listener) }
}

@RequiresApi(36)
private fun isHighContrastText(context: Context): Boolean =
    context.getSystemService(AccessibilityManager::class.java)?.isHighContrastTextEnabled == true

@RequiresApi(36)
private fun listenToContrastText(context: Context, update: () -> Unit): (() -> Unit)? {
    val manager = context.getSystemService(AccessibilityManager::class.java) ?: return null
    val listener = AccessibilityManager.HighContrastTextStateChangeListener { update() }
    manager.addHighContrastTextStateChangeListener(context.mainExecutor, listener)
    return { manager.removeHighContrastTextStateChangeListener(listener) }
}
