package io.github.kizaki_r.liquidglass

import android.util.TypedValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * The plain color the theme paints behind everything in the window, or [Color.Unspecified] if there is none to go by:
 * the window's background is not a plain color, or it is light while the system is dark. In that last case an app
 * that follows the system usually draws a dark background of its own over the window.
 */
@Composable
internal fun windowBackgroundColor(): Color {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    // Keyed on the configuration too: day and night themes differ.
    return remember(context, LocalConfiguration.current, dark) {
        val value = TypedValue()
        val found = context.theme.resolveAttribute(android.R.attr.windowBackground, value, true)
        if (found && value.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT) {
            Color(value.data).takeUnless { dark && it.luminance() > 0.5f } ?: Color.Unspecified
        } else {
            Color.Unspecified
        }
    }
}
