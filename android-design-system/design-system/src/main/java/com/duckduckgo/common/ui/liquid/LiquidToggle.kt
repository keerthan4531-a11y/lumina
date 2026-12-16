/*
 * Copyright (c) 2026 DuckDuckGo / Lumina Space Edition
 *
 * Liquid Toggle with Spring Dynamics, Smooth Ease and Refraction
 */

package com.duckduckgo.common.ui.liquid

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop

@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop = rememberInContentBackdrop(),
) {
    val dark = isSystemInDarkTheme()
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(ToggleTravelMs, easing = ColorOsSwitchEasing),
        label = "toggle",
    )
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val offTrack = if (dark) Color(0xFF8A8A8E) else Color(0xFFD5D5D8)
    val track = lerp(offTrack, ColorOsSwitchBlue, progress)
    Box(
        modifier = modifier
            .size(width = 50.dp, height = 28.dp)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .drawBehind {
                val radius = size.height / 2f
                drawRoundRect(track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius))
                val inset = 3.dp.toPx()
                val thumbHeight = size.height - inset * 2f
                val thumbWidth = thumbHeight
                val travel = size.width - inset * 2f - thumbWidth
                val left = inset + travel * progress
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.12f),
                    topLeft = androidx.compose.ui.geometry.Offset(left, inset + 1.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(thumbWidth, thumbHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(thumbHeight / 2f),
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = androidx.compose.ui.geometry.Offset(left, inset),
                    size = androidx.compose.ui.geometry.Size(thumbWidth, thumbHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(thumbHeight / 2f),
                )
            },
    )
}

private val ColorOsSwitchBlue = Color(0xFF1F7BFF)
private const val ToggleTravelMs = 280
private val ColorOsSwitchEasing = androidx.compose.animation.core.CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
