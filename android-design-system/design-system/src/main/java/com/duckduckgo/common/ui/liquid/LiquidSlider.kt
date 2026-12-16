/*
 * Copyright (c) 2026 DuckDuckGo / Lumina Space Edition
 *
 * Liquid Slider with Lens Refraction, Touch Slop Arbitration and Damped Motion
 */

package com.duckduckgo.common.ui.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

private val ThumbWidth = 40.dp
private val ThumbHeight = 24.dp
private val TrackHeight = 6.dp

@Composable
fun LiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    accentColor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop = rememberInContentBackdrop()
) {
    val isLightTheme = !isSystemInDarkTheme()
    val activeColor = accentColor.takeOrElse {
        if (isLightTheme) Color(0xFF0088FF) else Color(0xFF0091FF)
    }
    val trackColor = if (isLightTheme) Color(0xFF787878).copy(0.2f) else Color(0xFF787880).copy(0.36f)
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f

    val snap: (Float) -> Float = { raw ->
        if (steps <= 0) raw.coerceIn(valueRange)
        else {
            val stepSize = span / (steps + 1)
            (valueRange.start + ((raw - valueRange.start) / stepSize).fastRoundToInt() * stepSize)
                .coerceIn(valueRange)
        }
    }

    val trackBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier.fillMaxWidth().height(ThumbHeight),
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidth = constraints.maxWidth
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        val dampedDragAnimation = remember(animationScope) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = value,
                valueRange = valueRange,
                visibilityThreshold = span * 0.001f,
                initialScale = 1f,
                pressedScale = 1.5f,
                onDragStarted = {},
                onDragStopped = {},
                onDrag = { _, _ -> }
            )
        }

        var dragging by remember { mutableStateOf(false) }
        val dragFraction = remember { mutableFloatStateOf(0f) }
        val dragVelocity = remember { mutableFloatStateOf(0f) }

        val progressOf: () -> Float = {
            if (dragging) dragFraction.floatValue
            else dampedDragAnimation.progress.fastCoerceIn(0f, 1f)
        }

        val thumbPx = with(LocalDensity.current) { ThumbWidth.toPx() }
        val travelPx = (trackWidth - thumbPx).coerceAtLeast(1f)

        val fractionAt: (Float) -> Float = { x ->
            val raw = ((x - thumbPx / 2f) / travelPx).fastCoerceIn(0f, 1f)
            if (isLtr) raw else 1f - raw
        }
        val publish: (Float) -> Unit = { fraction ->
            val snapped = snap(valueRange.start + fraction * span)
            dragFraction.floatValue = ((snapped - valueRange.start) / span).fastCoerceIn(0f, 1f)
            onValueChange(snapped)
        }

        val currentValue by rememberUpdatedState(value)
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentValue }
                .collectLatest { latest ->
                    if (!dragging && dampedDragAnimation.targetValue != latest) {
                        dampedDragAnimation.updateValue(latest)
                    }
                }
        }

        Box(Modifier.layerBackdrop(trackBackdrop)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(trackColor)
                    .height(TrackHeight)
                    .fillMaxWidth()
            )

            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(activeColor)
                    .height(TrackHeight)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val width = (thumbPx / 2f + travelPx * progressOf()).fastRoundToInt()
                        layout(width.coerceIn(0, constraints.maxWidth), placeable.height) {
                            placeable.place(0, 0)
                        }
                    }
            )
        }

        Box(
            Modifier
                .graphicsLayer {
                    translationX = travelPx * progressOf() * if (isLtr) 1f else -1f
                }
                .drawBackdrop(
                    backdrop = rememberBackdrop(trackBackdrop) { drawBackdrop ->
                        val progress = dampedDragAnimation.pressProgress
                        val scaleX = lerp(2f / 3f, 1f, progress)
                        val scaleY = lerp(0f, 1f, progress)
                        scale(scaleX, scaleY) {
                            drawBackdrop()
                        }
                    },
                    shape = { RoundedCornerShape(50) },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur(8f.dp.toPx() * (1f - progress))
                        lens(
                            10f.dp.toPx() * progress,
                            14f.dp.toPx() * progress,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 4f.dp,
                            color = Color.Black.copy(alpha = 0.05f)
                        )
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 4f.dp * progress,
                            alpha = progress
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity =
                            (if (dragging) dragVelocity.floatValue else dampedDragAnimation.velocity) / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(Color.White.copy(alpha = 1f - progress * 0.55f))
                    }
                )
                .size(ThumbWidth, ThumbHeight)
        )

        Box(
            Modifier
                .matchParentSize()
                .pointerInput(trackWidth, isLtr, steps, valueRange) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalX = 0f
                        var totalY = 0f
                        var claimed = false
                        var abandoned = false
                        var last = down.position

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.fastFirstOrNull { it.id == down.id }
                            if (change == null) {
                                abandoned = true
                                break
                            }
                            if (!claimed && change.isConsumed) {
                                abandoned = true
                                break
                            }

                            last = change.position
                            if (!change.pressed) break

                            val delta = change.positionChange()
                            totalX += delta.x
                            totalY += delta.y

                            if (!claimed) {
                                if (abs(totalY) > slop && abs(totalY) > abs(totalX)) {
                                    abandoned = true
                                    break
                                }
                                if (abs(totalX) > slop) {
                                    claimed = true
                                    dragging = true
                                    dragVelocity.floatValue = 0f
                                    dampedDragAnimation.press()
                                }
                            }

                            if (claimed) {
                                dragVelocity.floatValue =
                                    dragVelocity.floatValue * 0.7f + (delta.x / travelPx) * 3f
                                publish(fractionAt(change.position.x))
                                change.consume()
                            }
                        }

                        when {
                            claimed -> {
                                val target = snap(valueRange.start + dragFraction.floatValue * span)
                                dragVelocity.floatValue = 0f
                                dampedDragAnimation.snapToValue(target) { dragging = false }
                                dampedDragAnimation.release()
                                onValueChangeFinished?.invoke()
                            }

                            !abandoned -> {
                                val target = snap(valueRange.start + fractionAt(last.x) * span)
                                dampedDragAnimation.animateToValue(target)
                                onValueChange(target)
                                onValueChangeFinished?.invoke()
                            }
                        }
                    }
                }
        )
    }
}
