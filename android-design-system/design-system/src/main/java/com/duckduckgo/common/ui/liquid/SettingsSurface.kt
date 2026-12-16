package com.duckduckgo.common.ui.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Settings surface & inset grouped table design tokens.
 */
val SettingsGroupCornerRadius = 24.dp
val SettingsRowInset = 20.dp
val SettingsDividerThickness = 0.5.dp
val SettingsDividerStartIndent = 60.dp

@Composable
fun settingsPageBackgroundColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF0A0A0F) else Color(0xFFF2F2F7)

@Composable
fun settingsGroupSurfaceColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF141522) else Color(0xFFFFFFFF)

@Composable
fun settingsDividerColor(): Color =
    if (isSystemInDarkTheme()) Color(0x33FFFFFF) else Color(0x20000000)

@Composable
fun settingsRowPressedColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF242636) else Color(0xFFE5E5EA)

@Composable
private fun settingsCellColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF141522) else Color.White

@Composable
fun settingsGroupBorderBrush(): Brush {
    val dark = isSystemInDarkTheme()
    return Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.15f else 0.55f),
            Color.White.copy(alpha = if (dark) 0.04f else 0.16f),
        ),
    )
}

@Composable
fun Modifier.settingsGlassGroup(
    shape: Shape = RoundedCornerShape(SettingsGroupCornerRadius),
): Modifier = this
    .clip(shape)
    .background(settingsCellColor())
    .border(0.5.dp, settingsGroupBorderBrush(), shape)

fun Modifier.settingsIconPuck(
    accent: Color,
    shape: Shape = RoundedCornerShape(8.dp),
): Modifier = this
    .clip(shape)
    .background(accent.copy(alpha = 0.18f))

val ColorOsIconColors = listOf(
    Color(0xFFF7931E), // orange
    Color(0xFF1DA1F2), // sky blue
    Color(0xFF2DBE5B), // green
    Color(0xFF3B7BF6), // blue
    Color(0xFFF2642E), // deep orange
    Color(0xFF8C5CF6), // purple
    Color(0xFFF5B321), // yellow
    Color(0xFF14B8A6), // teal
    Color(0xFFF2545B), // red
    Color(0xFF5B6CF0), // indigo
)

@Composable
fun ColorOsIconDisc(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides color,
        ) {
            Box(
                Modifier.graphicsLayer {
                    scaleX = 1.08f
                    scaleY = 1.08f
                },
                contentAlignment = Alignment.Center,
            ) { content() }
        }
    }
}
