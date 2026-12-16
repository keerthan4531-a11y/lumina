package com.duckduckgo.common.ui.liquid

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.sqrt

/**
 * The clip window for the "Dynamic Island" player / tab morph.
 *
 * At [progress] `1f` this is the plain full-screen rectangle the expanded tab/sheet has always
 * drawn into. As the sheet collapses toward `0f` the window contracts down to exactly the target
 * pill: [pillHeightPx] tall, [pillInsetPx] in from each edge, [pillRadiusPx] corners, and its top
 * edge [pillTopOffsetPx] below the top of the sheet's collapsed region.
 */
@Immutable
data class DynamicIslandMorphShape(
    val progress: Float,
    val pillHeightPx: Float,
    val pillInsetPx: Float,
    val pillRadiusPx: Float,
    val pillTopOffsetPx: Float = 0f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val p = progress.coerceIn(0f, 1f)
        val collapsing = 1f - p

        if (size.width <= 0f || size.height <= 0f) {
            return Outline.Rectangle(size.toRect())
        }

        val inset = (pillInsetPx * collapsing).coerceAtMost(size.width / 2f)
        val top = (pillTopOffsetPx * collapsing).coerceIn(0f, size.height)
        val bottom =
            ((pillTopOffsetPx + pillHeightPx) * collapsing + size.height * p)
                .coerceIn(top, size.height)
        val height = bottom - top
        val radius =
            (pillRadiusPx * sqrt(collapsing))
                .coerceAtMost(minOf(size.width / 2f - inset, height / 2f))

        return Outline.Rounded(
            RoundRect(
                left = inset,
                top = top,
                right = size.width - inset,
                bottom = bottom,
                cornerRadius = CornerRadius(radius),
            )
        )
    }
}

private fun Size.toRect() = androidx.compose.ui.geometry.Rect(0f, 0f, width, height)

fun morphEase(p: Float): Float {
    val x = p.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}
