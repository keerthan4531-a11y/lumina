/*
 * Copyright (c) 2026 DuckDuckGo / Lumina Space Edition
 *
 * Damped Drag Animation with Velocity Tracking and Spring Physics
 */

package com.duckduckgo.common.ui.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Manages damped drag animations for sliders and toggles with velocity tracking.
 */
internal class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScale: Float,
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    val onDragStopped: DampedDragAnimation.() -> Unit,
    val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit,
    val velocityDampingRatio: Float = 0.5f,
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(velocityDampingRatio, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()

    private var valueJob: Job? = null
    private var velocityJob: Job? = null

    private var followTarget = Float.NaN
    private var followJob: Job? = null
    private val followVelocity = mutableFloatStateOf(0f)
    private val following get() = followJob?.isActive == true

    val value: Float get() = valueAnimation.value
    val progress: Float get() = (value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
    val targetValue: Float get() = if (!followTarget.isNaN()) followTarget else valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = if (following) followVelocity.floatValue else velocityAnimation.value

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        inspectDragGestures(
            onDragStart = { down ->
                onDragStarted(down.position)
                press()
            },
            onDragEnd = {
                onDragStopped()
                release()
            },
            onDragCancel = {
                onDragStopped()
                release()
            }
        ) { _, dragAmount ->
            onDrag(size, dragAmount)
        }
    }

    fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        animationScope.launch {
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun followTo(value: Float) {
        followTarget = value.coerceIn(valueRange)
        if (following) return
        valueJob?.cancel()
        velocityJob?.cancel()
        followVelocity.floatValue = 0f
        followJob = animationScope.launch {
            val stiffness = 1000f
            val damping = 2f * sqrt(stiffness)
            val range = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
            var x = valueAnimation.value
            var v = 0f
            var last = 0L
            while (isActive) {
                val dt = withFrameNanos { now ->
                    val step = if (last == 0L) 1f / 120f else ((now - last) / 1e9f).coerceIn(0f, 1f / 30f)
                    last = now
                    step
                }
                val target = followTarget
                if (target.isNaN()) break
                val steps = 4
                val h = dt / steps
                repeat(steps) {
                    val a = stiffness * (target - x) - damping * v
                    v += a * h
                    x += v * h
                }
                valueAnimation.snapTo(x.coerceIn(valueRange))
                val raw = v / range
                followVelocity.floatValue += (raw - followVelocity.floatValue) * (1f - exp(-dt * 17f))
            }
        }
    }

    private fun stopFollowing() {
        if (followTarget.isNaN() && !following) return
        followTarget = Float.NaN
        followJob?.cancel()
        followJob = null
        val from = followVelocity.floatValue
        followVelocity.floatValue = 0f
        velocityJob?.cancel()
        velocityJob = animationScope.launch {
            velocityAnimation.snapTo(from)
            velocityAnimation.animateTo(0f, velocityAnimationSpec)
        }
    }

    fun updateValue(value: Float) {
        stopFollowing()
        val targetValue = value.coerceIn(valueRange)
        if (valueAnimation.targetValue == targetValue) return
        valueJob?.cancel()
        valueJob = animationScope.launch {
            valueAnimation.animateTo(targetValue, valueAnimationSpec) { updateVelocity() }
        }
    }

    fun snapToValue(value: Float, onSnapped: () -> Unit = {}) {
        stopFollowing()
        val targetValue = value.coerceIn(valueRange)
        valueJob?.cancel()
        valueJob = animationScope.launch {
            valueAnimation.snapTo(targetValue)
            onSnapped()
        }
    }

    fun animateToValue(value: Float) {
        stopFollowing()
        animationScope.launch {
            mutatorMutex.mutate {
                press()
                val targetValue = value.coerceIn(valueRange)
                launch { valueAnimation.animateTo(targetValue, valueAnimationSpec) }
                if (velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(
            System.currentTimeMillis(),
            Offset(value, 0f)
        )
        val targetVelocity = velocityTracker.calculateVelocity().x / (valueRange.endInclusive - valueRange.start)
        if (abs(targetVelocity - velocityAnimation.targetValue) < visibilityThreshold) return
        velocityJob?.cancel()
        velocityJob = animationScope.launch {
            velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec)
        }
    }
}
