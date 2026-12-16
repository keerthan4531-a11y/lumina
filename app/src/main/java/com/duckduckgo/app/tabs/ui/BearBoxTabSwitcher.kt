/*
 * Copyright (c) 2026 DuckDuckGo / Lumina BearBox Edition
 *
 * Full-Compose Liquid Glass Tab Switcher with DynamicIslandMorph header pill,
 * GPU lens refraction cards, and Aquamorphic spring swipe-to-dismiss.
 */

package com.duckduckgo.app.tabs.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.duckduckgo.app.tabs.model.TabEntity
import com.duckduckgo.common.ui.liquid.DynamicIslandMorphShape
import com.duckduckgo.common.ui.liquid.morphEase
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidButton
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private object TabGlassPalette {
    val VoidBg = Color(0xFF0A0A0F)
    val GlassCard = Color(0xFF282A36).copy(alpha = 0.44f)
    val ActiveGlassCard = Color(0xFF1A2D3D).copy(alpha = 0.56f)
    val CyanGlow = Color(0xFF00E5FF)
    val VioletGlow = Color(0xFF8B5CF6)
    val TextPrimary = Color(0xFFE8EAED)
    val TextSecondary = Color(0xFF9AA0A6)
}

@Composable
fun BearBoxTabSwitcher(
    tabs: List<TabEntity>,
    activeTabId: String?,
    onTabSelected: (TabEntity) -> Unit,
    onTabClosed: (index: Int, TabEntity) -> Unit,
    onNewTabClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberLayerBackdrop()
    val haptic = LocalHapticFeedback.current
    var islandExpanded by remember { mutableStateOf(false) }

    val islandProgress by animateFloatAsState(
        targetValue = if (islandExpanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 330f),
        label = "islandMorph",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "tabsAurora")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tabsPulse",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TabGlassPalette.VoidBg),
    ) {
        // Layer 1: Live GPU Backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(TabGlassPalette.VoidBg),
        ) {
            Box(
                modifier = Modifier
                    .size((240 * pulse).dp)
                    .offset(x = (-40).dp, y = 40.dp)
                    .blur(80.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(TabGlassPalette.CyanGlow.copy(alpha = 0.22f), Color.Transparent),
                        ),
                        CircleShape,
                    ),
            )
            Box(
                modifier = Modifier
                    .size((260 * pulse).dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 40.dp, y = (-80).dp)
                    .blur(84.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(TabGlassPalette.VioletGlow.copy(alpha = 0.22f), Color.Transparent),
                        ),
                        CircleShape,
                    ),
            )
        }

        // Layer 2: Foreground Content
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // DynamicIslandMorph Floating Status Pill
            val density = LocalDensity.current
            val pillShape = with(density) {
                DynamicIslandMorphShape(
                    progress = morphEase(islandProgress),
                    pillHeightPx = 44.dp.toPx(),
                    pillInsetPx = 28.dp.toPx(),
                    pillRadiusPx = 22.dp.toPx(),
                    pillTopOffsetPx = 6.dp.toPx(),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (islandExpanded) 86.dp else 56.dp)
                    .padding(horizontal = 16.dp)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { pillShape },
                        effects = {
                            vibrancy()
                            blur(10.dp.toPx())
                        },
                        highlight = { Highlight.Default },
                        onDrawSurface = { drawRect(TabGlassPalette.GlassCard) },
                    )
                    .clip(pillShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        islandExpanded = !islandExpanded
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(TabGlassPalette.CyanGlow, CircleShape),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${tabs.size} Active ${if (tabs.size == 1) "Tab" else "Tabs"}",
                            color = TabGlassPalette.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (islandExpanded) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Swipe any card sideways to close • Tap to switch",
                            color = TabGlassPalette.TextSecondary,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            // 2-Column Liquid Glass Tab Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                itemsIndexed(tabs, key = { idx, tab -> "${tab.tabId}_$idx" }) { index, tab ->
                    BearBoxLiquidTabCard(
                        tab = tab,
                        isActive = tab.tabId == activeTabId,
                        backdrop = backdrop,
                        onSelect = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTabSelected(tab)
                        },
                        onClose = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTabClosed(index, tab)
                        },
                    )
                }
            }
        }

        // Floating LiquidButton "+ New Tab" Pill at Bottom
        LiquidButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onNewTabClicked()
            },
            backdrop = backdrop,
            surfaceColor = TabGlassPalette.ActiveGlassCard,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
                .height(50.dp),
        ) {
            Icon(
                painter = painterResource(id = com.duckduckgo.mobile.android.R.drawable.ic_add_24),
                contentDescription = "New Tab",
                tint = TabGlassPalette.CyanGlow,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "New Tab",
                color = TabGlassPalette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun BearBoxLiquidTabCard(
    tab: TabEntity,
    isActive: Boolean,
    backdrop: Backdrop,
    onSelect: () -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(animationScope = scope) }
    val dragOffsetX = remember { Animatable(0f) }
    val shape = RoundedCornerShape(22.dp)
    val borderColor = if (isActive) TabGlassPalette.CyanGlow.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)

    val draggableState = rememberDraggableState { delta ->
        scope.launch { dragOffsetX.snapTo(dragOffsetX.value + delta) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
            .alpha((1f - abs(dragOffsetX.value) / 420f).coerceIn(0.2f, 1f))
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                onDragStopped = {
                    if (abs(dragOffsetX.value) > 160f) {
                        onClose()
                    } else {
                        scope.launch {
                            dragOffsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 330f))
                        }
                    }
                },
            )
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(14.dp.toPx())
                    lens(14.dp.toPx(), 26.dp.toPx(), true)
                },
                highlight = { Highlight.Default },
                layerBlock = {
                    val progress = highlight.pressProgress
                    val scale = lerp(1f, 0.96f, progress)
                    val maxOffset = size.minDimension
                    val offset = highlight.offset
                    translationX = maxOffset * tanh(0.03f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.03f * offset.y / maxOffset)
                    val angle = atan2(offset.y, offset.x)
                    val dragScale = 2.dp.toPx() / size.height
                    scaleX = scale + dragScale * abs(cos(angle) * offset.x / size.maxDimension) * (size.width / size.height).fastCoerceAtMost(1f)
                    scaleY = scale + dragScale * abs(sin(angle) * offset.y / size.maxDimension) * (size.height / size.width).fastCoerceAtMost(1f)
                },
                onDrawSurface = {
                    drawRect(if (isActive) TabGlassPalette.ActiveGlassCard else TabGlassPalette.GlassCard)
                },
            )
            .border(if (isActive) 1.2.dp else 0.6.dp, borderColor, shape)
            .clip(shape)
            .then(highlight.modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
            )
            .padding(14.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            if (isActive) TabGlassPalette.CyanGlow.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                            Capsule(),
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (isActive) "Active" else "Tab",
                        color = if (isActive) TabGlassPalette.CyanGlow else TabGlassPalette.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(Color.White.copy(alpha = 0.10f), CircleShape)
                        .clip(CircleShape)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✕",
                        color = TabGlassPalette.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = tab.title?.takeIf { it.isNotBlank() } ?: "New Tab",
                color = TabGlassPalette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = tab.url?.takeIf { it.isNotBlank() } ?: "lumina://newtab",
                color = TabGlassPalette.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
