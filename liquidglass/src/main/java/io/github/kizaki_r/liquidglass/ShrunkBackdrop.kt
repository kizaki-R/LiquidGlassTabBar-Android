package io.github.kizaki_r.liquidglass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import com.kyant.backdrop.Backdrop

/**
 * Draws [inner] scaled by [contentScale] about the center of the node that draws it (the lens).
 * The lens's own layerBlock scale is also about its center and the backdrop library already draws backdrops with
 * the inverse of that transform, so both are plain scales about the same point and commute: on screen
 * the content shrinks about the lens center. Wrap only the control's own layer in it, so the page behind is
 * not shrunk.
 */
internal class ShrunkBackdrop(
    private val inner: Backdrop,
    private val contentScale: () -> Float
) : Backdrop {
    override val isCoordinatesDependent: Boolean get() = inner.isCoordinatesDependent

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val s = contentScale()
        if (s == 1f || coordinates == null) {
            with(inner) { drawBackdrop(density, coordinates, layerBlock) }
            return
        }
        // Pill-local, unscaled layout size. Not this.size: DrawBackdropNode records into a layer
        // padded by the effect padding and has already translated the canvas by that padding.
        val pivot = Offset(coordinates.size.width / 2f, coordinates.size.height / 2f)
        scale(s, s, pivot) {
            with(inner) { drawBackdrop(density, coordinates, layerBlock) }
        }
    }
}
