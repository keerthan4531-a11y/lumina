package com.duckduckgo.common.ui.liquid

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import com.kyant.backdrop.catalog.components.LiquidButton
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule

// Lumina Liquid Glass Color Palette
object LuminaPalette {
    val DeepVoid = Color(0xFF04060B)
    val GlassSurface = Color(0xFF131936).copy(alpha = 0.55f)
    val GlassCard = Color(0xFF1A2244).copy(alpha = 0.40f)
    val CyanGlow = Color(0xFF00F0FF)
    val VioletGlow = Color(0xFF8B5CF6)
    val MagentaGlow = Color(0xFFE024C3)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF94A3B8)
}

@Composable
fun LuminaLiquidHomeScreen(
    onSearchClicked: () -> Unit,
    onVoiceClicked: () -> Unit,
    onAiChatClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onTabSwitcherClicked: () -> Unit,
    onFireButtonClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberLayerBackdrop()
    var selectedTab by remember { mutableIntStateOf(0) }

    // Ambient floating glow animation
    val infiniteTransition = rememberInfiniteTransition(label = "ambientGlow")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LuminaPalette.DeepVoid)
    ) {
        // === Layer 1: Ambient Glowing Orbs (Behind Glass) ===
        Box(
            modifier = Modifier
                .layerBackdrop(backdrop)
                .fillMaxSize()
        ) {
            // Cyan orb (top left)
            Box(
                modifier = Modifier
                    .size((260 * pulseScale).dp)
                    .offset(x = (-40).dp, y = 60.dp)
                    .blur(70.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                LuminaPalette.CyanGlow.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )

            // Violet orb (top right)
            Box(
                modifier = Modifier
                    .size((300 * pulseScale).dp)
                    .offset(x = 180.dp, y = 140.dp)
                    .blur(90.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                LuminaPalette.VioletGlow.copy(alpha = 0.30f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )

            // Magenta orb (bottom center)
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = (-80).dp)
                    .blur(80.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                LuminaPalette.MagentaGlow.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }

        // === Layer 2: Main Scrollable Content ===
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- Top App Bar ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Settings button with liquid glass
                LiquidButton(
                    onClick = onSettingsClicked,
                    backdrop = backdrop,
                    modifier = Modifier.height(44.dp),
                    surfaceColor = LuminaPalette.GlassSurface
                ) {
                    Text(
                        text = "⚙ Settings",
                        color = LuminaPalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                // Privacy Shield indicator
                Box(
                    modifier = Modifier
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                vibrancy()
                                blur(8.dp.toPx())
                                lens(8.dp.toPx(), 16.dp.toPx())
                            },
                            highlight = { Highlight.Default }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(LuminaPalette.CyanGlow, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Shield Active",
                            color = LuminaPalette.CyanGlow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // --- Hero Brand Emblem & Title ---
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            vibrancy()
                            blur(12.dp.toPx())
                            lens(16.dp.toPx(), 32.dp.toPx())
                        },
                        highlight = { Highlight.Default }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✨",
                    fontSize = 44.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Lumina",
                color = LuminaPalette.TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Text(
                text = "Next-Gen Liquid Privacy & AI",
                color = LuminaPalette.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // --- Central Liquid Glass Search Pill ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(14.dp.toPx())
                            lens(16.dp.toPx(), 28.dp.toPx())
                        },
                        highlight = { Highlight.Default }
                    )
                    .clickable { onSearchClicked() }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🔍",
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Search or type URL…",
                            color = LuminaPalette.TextSecondary,
                            fontSize = 16.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Voice Search Button
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { onVoiceClicked() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🎙", fontSize = 16.sp)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // AI Sparkle lens Button
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(LuminaPalette.CyanGlow.copy(alpha = 0.15f))
                                .clickable { onAiChatClicked() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "✦", color = LuminaPalette.CyanGlow, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // --- Quick Actions Row (Kyant0 Liquid Buttons) ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LiquidButton(
                    onClick = onAiChatClicked,
                    backdrop = backdrop,
                    modifier = Modifier.height(48.dp),
                    surfaceColor = LuminaPalette.GlassCard
                ) {
                    Text(
                        text = "✨ Lumina AI",
                        color = LuminaPalette.CyanGlow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                LiquidButton(
                    onClick = onFireButtonClicked,
                    backdrop = backdrop,
                    modifier = Modifier.height(48.dp),
                    surfaceColor = LuminaPalette.GlassCard
                ) {
                    Text(
                        text = "🔥 Burn Tabs",
                        color = Color(0xFFFF6B6B),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                LiquidButton(
                    onClick = onTabSwitcherClicked,
                    backdrop = backdrop,
                    modifier = Modifier.height(48.dp),
                    surfaceColor = LuminaPalette.GlassCard
                ) {
                    Text(
                        text = "📑 Tabs",
                        color = LuminaPalette.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- Glass Privacy Protection Card ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedCornerShape(24.dp) },
                        effects = {
                            vibrancy()
                            blur(12.dp.toPx())
                            lens(12.dp.toPx(), 20.dp.toPx())
                        },
                        highlight = { Highlight.Default }
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Neural Privacy Shield",
                            color = LuminaPalette.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ACTIVE",
                            color = LuminaPalette.CyanGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Zero tracking cookies, HTTPS auto-upgrade, and private encrypted AI queries enabled.",
                        color = LuminaPalette.TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(100.dp)) // Space for bottom tabs
        }

        // === Layer 3: Floating Liquid Glass Bottom Navigation ===
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            LiquidBottomTabs(
                selectedTabIndex = { selectedTab },
                onTabSelected = { index ->
                    selectedTab = index
                    when (index) {
                        0 -> { /* Home */ }
                        1 -> onAiChatClicked()
                        2 -> onTabSwitcherClicked()
                        3 -> onSettingsClicked()
                    }
                },
                backdrop = backdrop,
                tabsCount = 4,
                modifier = Modifier.fillMaxWidth().height(60.dp)
            ) {
                LiquidBottomTab(onClick = { selectedTab = 0 }) {
                    Text(text = "🏠", fontSize = 16.sp)
                    Text(text = "Home", color = if (selectedTab == 0) LuminaPalette.CyanGlow else LuminaPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                LiquidBottomTab(onClick = { selectedTab = 1; onAiChatClicked() }) {
                    Text(text = "✨", fontSize = 16.sp)
                    Text(text = "AI", color = if (selectedTab == 1) LuminaPalette.CyanGlow else LuminaPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                LiquidBottomTab(onClick = { selectedTab = 2; onTabSwitcherClicked() }) {
                    Text(text = "📑", fontSize = 16.sp)
                    Text(text = "Tabs", color = if (selectedTab == 2) LuminaPalette.CyanGlow else LuminaPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                LiquidBottomTab(onClick = { selectedTab = 3; onSettingsClicked() }) {
                    Text(text = "⚙", fontSize = 16.sp)
                    Text(text = "Settings", color = if (selectedTab == 3) LuminaPalette.CyanGlow else LuminaPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
