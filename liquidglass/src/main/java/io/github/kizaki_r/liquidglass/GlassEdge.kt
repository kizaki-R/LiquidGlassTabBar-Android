package io.github.kizaki_r.liquidglass

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.util.lerp
import kotlin.math.sqrt

/**
 * Draws the [edge] lines of a capsule: a dark outline just outside it and a light band just inside.
 *
 * Put it before `drawBackdrop`, which clips to the shape and would cut the outline off. That also puts it outside
 * the backdrop's `layerBlock`, so the scale has to be passed in; the lines keep their width while the glass grows.
 */
internal fun Modifier.glassEdge(
    edge: LiquidGlassEdge,
    scaleX: () -> Float,
    scaleY: () -> Float,
    alpha: () -> Float = { 1f }
): Modifier {
    if (edge.outlineAlpha <= 0f && edge.lightAlpha <= 0f) return this
    return drawWithContent {
        drawContent()
        val a = alpha()
        if (a <= 0f) return@drawWithContent
        val glass = Size(size.width * scaleX(), size.height * scaleY())
        val outline = edge.outlineWidth.toPx()
        val light = edge.lightWidth.toPx()
        drawCapsuleLine(glass, outline, outline / 2f, Color.Black, edge.outlineAlpha * a, 1f, edge.outlineTopBottom)
        drawCapsuleLine(glass, light, -light / 2f, Color.White, edge.lightAlpha * a, 0f, 1f)
    }
}

/**
 * Strokes a capsule of size [glass] about the center of the node, moved outward by [outset]. The strength goes from
 * [sides] at the left / right tips to [topBottom] along the straight edges, following the curve of the caps.
 */
private fun DrawScope.drawCapsuleLine(
    glass: Size,
    width: Float,
    outset: Float,
    color: Color,
    alpha: Float,
    sides: Float,
    topBottom: Float
) {
    if (width <= 0f || alpha <= 0f) return
    val line = Size(glass.width + 2f * outset, glass.height + 2f * outset)
    val left = center.x - line.width / 2f
    // The caps are half circles before the scale, so they end this far (as a fraction of the width) from the tips.
    val cap = (size.height / size.width / 2f).coerceAtMost(0.5f)

    fun stop(t: Float) = color.copy(alpha = (alpha * lerp(sides, topBottom, sqrt(t * (2f - t)))).coerceIn(0f, 1f))
    val brush = Brush.horizontalGradient(
        0f to stop(0f),
        cap * 0.1f to stop(0.1f),
        cap * 0.4f to stop(0.4f),
        cap to stop(1f),
        1f - cap to stop(1f),
        1f - cap * 0.4f to stop(0.4f),
        1f - cap * 0.1f to stop(0.1f),
        1f to stop(0f),
        startX = left,
        endX = left + line.width
    )
    drawRoundRect(
        brush = brush,
        topLeft = Offset(left, center.y - line.height / 2f),
        size = line,
        cornerRadius = CornerRadius(line.width * cap, line.height / 2f),
        style = Stroke(width)
    )
}
