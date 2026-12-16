/*
 * Copyright (c) 2026 DuckDuckGo / Lumina BearBox Edition
 *
 * Chrome-style Home Layout with BearBox-Ultra Liquid Glass (AGSL RuntimeShader)
 * and MyTube2.0-inspired rich media Discover cards.
 */

package com.duckduckgo.app.browser.newtab

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import com.duckduckgo.app.browser.R
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import com.kyant.backdrop.catalog.components.LiquidButton
import com.kyant.backdrop.catalog.utils.InteractiveHighlight
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

private object BearBoxPalette {
    val DeepVoid = Color(0xFF0A0A0F)
    val GlassFilm = Color(0xFF4A4A4E).copy(alpha = 0.30f)
    val GlassCardFilm = Color(0xFF282A36).copy(alpha = 0.42f)
    val CyanGlow = Color(0xFF00E5FF)
    val VioletGlow = Color(0xFF8B5CF6)
    val BlueAccent = Color(0xFF3B82F6)
    val TextPrimary = Color(0xFFE8EAED)
    val TextSecondary = Color(0xFF9AA0A6)
}

private data class QuickShortcut(
    val label: String,
    val iconUrl: String,
    val fallbackRes: Int,
    val accent: Color,
    val url: String,
)

@Composable
fun BearBoxLuminaHome(
    newsItems: List<LuminaNewsItem>,
    selectedTopicIndex: Int,
    isLoadingNews: Boolean,
    onSearchSubmit: (String) -> Unit,
    onVoiceClicked: () -> Unit,
    onAiChatClicked: () -> Unit,
    onQuickLinkClicked: (String) -> Unit,
    onTopicSelected: (Int) -> Unit,
    onNewsClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberLayerBackdrop()
    val haptic = LocalHapticFeedback.current
    var query by remember { mutableStateOf("") }

    val infiniteTransition = rememberInfiniteTransition(label = "bearBoxAurora")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auroraPulse",
    )

    val topics = remember { listOf("For You", "Tech", "Privacy", "World", "AI") }
    val shortcuts = remember {
        listOf(
            QuickShortcut("YouTube", "https://www.google.com/s2/favicons?domain=youtube.com&sz=128", R.drawable.ic_shortcut_youtube, Color(0xFFFF3D57), "https://m.youtube.com"),
            QuickShortcut("Facebook", "https://www.google.com/s2/favicons?domain=facebook.com&sz=128", R.drawable.ic_shortcut_facebook, Color(0xFF1877F2), "https://m.facebook.com"),
            QuickShortcut("Cricbuzz", "https://www.google.com/s2/favicons?domain=cricbuzz.com&sz=128", R.drawable.ic_shortcut_cricbuzz, Color(0xFF009270), "https://m.cricbuzz.com"),
            QuickShortcut("Wikipedia", "https://www.google.com/s2/favicons?domain=wikipedia.org&sz=128", R.drawable.ic_shortcut_wikipedia, Color(0xFFE2E8F0), "https://en.m.wikipedia.org"),
            QuickShortcut("Flipkart", "https://www.google.com/s2/favicons?domain=flipkart.com&sz=128", R.drawable.ic_shortcut_flipkart, Color(0xFFFFD600), "https://www.flipkart.com"),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BearBoxPalette.DeepVoid),
    ) {
        // Layer 1: Live GPU Backdrop (ambient aurora orbs for optical lens refraction)
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(backdrop)
                .background(BearBoxPalette.DeepVoid),
        ) {
            Box(
                modifier = Modifier
                    .size((240 * pulse).dp)
                    .offset(x = (-30).dp, y = 10.dp)
                    .blur(72.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                BearBoxPalette.CyanGlow.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
            Box(
                modifier = Modifier
                    .size((280 * pulse).dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 50.dp, y = 100.dp)
                    .blur(84.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                BearBoxPalette.VioletGlow.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .align(Alignment.BottomCenter)
                    .offset(y = (-60).dp)
                    .blur(90.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                BearBoxPalette.BlueAccent.copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
        }

        // Layer 2: Chrome-style Foreground Liquid Glass UI
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Centered Animated Mascot + Brand Title (like Chrome's centered Google logo)
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { CircleShape },
                        effects = {
                            vibrancy()
                            blur(10.dp.toPx())
                            lens(14.dp.toPx(), 28.dp.toPx(), true)
                        },
                        highlight = { Highlight.Default },
                        onDrawSurface = { drawRect(BearBoxPalette.GlassFilm) },
                    )
                    .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        LottieAnimationView(ctx).apply {
                            setAnimation(R.raw.card_animation)
                            repeatCount = LottieDrawable.INFINITE
                            playAnimation()
                        }
                    },
                    modifier = Modifier.size(64.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Lumina",
                color = BearBoxPalette.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Single Primary Liquid Glass Search Bar (Direct Typing + Full-size Mic & Lens)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(12.dp.toPx())
                            lens(14.dp.toPx(), 28.dp.toPx(), true)
                        },
                        highlight = { Highlight.Default },
                        onDrawSurface = { drawRect(BearBoxPalette.GlassFilm) },
                    )
                    .border(0.6.dp, Color.White.copy(alpha = 0.18f), Capsule())
                    .padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search_24),
                    contentDescription = "Search",
                    tint = BearBoxPalette.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search or type URL",
                            color = BearBoxPalette.TextSecondary,
                            fontSize = 16.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = BearBoxPalette.TextPrimary,
                            fontSize = 16.sp,
                        ),
                        cursorBrush = SolidColor(BearBoxPalette.CyanGlow),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val trimmed = query.trim()
                                if (trimmed.isNotEmpty()) {
                                    onSearchSubmit(trimmed)
                                }
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Full-size Voice Mic Glass Circle Button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { CircleShape },
                            effects = {
                                vibrancy()
                                blur(6.dp.toPx())
                                lens(8.dp.toPx(), 16.dp.toPx())
                            },
                            highlight = { Highlight.Default },
                            onDrawSurface = { drawRect(Color.White.copy(alpha = 0.08f)) },
                        )
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onVoiceClicked()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_voice_mic),
                        contentDescription = "Voice search",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Full-size AI Lens Glass Circle Button
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { CircleShape },
                            effects = {
                                vibrancy()
                                blur(6.dp.toPx())
                                lens(8.dp.toPx(), 16.dp.toPx())
                            },
                            highlight = { Highlight.Default },
                            onDrawSurface = { drawRect(BearBoxPalette.CyanGlow.copy(alpha = 0.14f)) },
                        )
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAiChatClicked()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ai_lens),
                        contentDescription = "AI Lens",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Chrome-Style 2-Pill Row: AI Mode | Fire Mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LiquidButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAiChatClicked()
                    },
                    backdrop = backdrop,
                    surfaceColor = BearBoxPalette.GlassFilm,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Text(
                        text = "✨ AI Mode",
                        color = BearBoxPalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                LiquidButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickLinkClicked("https://duckduckgo.com/?q=trending+today")
                    },
                    backdrop = backdrop,
                    surfaceColor = BearBoxPalette.GlassFilm,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Text(
                        text = "🔥 Trending",
                        color = BearBoxPalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Chrome-Style Quick Shortcuts Glass Container
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedCornerShape(24.dp) },
                        effects = {
                            vibrancy()
                            blur(10.dp.toPx())
                            lens(10.dp.toPx(), 20.dp.toPx(), true)
                        },
                        highlight = { Highlight.Default },
                        onDrawSurface = { drawRect(BearBoxPalette.GlassCardFilm) },
                    )
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                shortcuts.forEach { shortcut ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickLinkClicked(shortcut.url)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(shortcut.accent.copy(alpha = 0.14f), CircleShape)
                                .border(0.6.dp, shortcut.accent.copy(alpha = 0.42f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = shortcut.iconUrl,
                                contentDescription = shortcut.label,
                                placeholder = painterResource(id = shortcut.fallbackRes),
                                error = painterResource(id = shortcut.fallbackRes),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = shortcut.label,
                            color = BearBoxPalette.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Draggable LiquidBottomTabs (64.dp height + parent scroll-lock fixed!)
            LiquidBottomTabs(
                selectedTabIndex = { selectedTopicIndex.coerceIn(0, topics.lastIndex) },
                onTabSelected = { index ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTopicSelected(index)
                },
                backdrop = backdrop,
                tabsCount = topics.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
            ) {
                topics.forEachIndexed { index, label ->
                    val isSelected = index == selectedTopicIndex
                    LiquidBottomTab(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTopicSelected(index)
                        },
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) BearBoxPalette.TextPrimary else BearBoxPalette.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live Google News RSS Feed inside MyTube2.0-inspired Rich Glass Cards
            if (isLoadingNews && newsItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { RoundedCornerShape(22.dp) },
                            effects = {
                                vibrancy()
                                blur(12.dp.toPx())
                                lens(12.dp.toPx(), 24.dp.toPx(), true)
                            },
                            highlight = { Highlight.Default },
                            onDrawSurface = { drawRect(BearBoxPalette.GlassCardFilm) },
                        )
                        .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Loading live stories…",
                        color = BearBoxPalette.TextSecondary,
                        fontSize = 14.sp,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    newsItems.take(6).forEach { item ->
                        BearBoxGlassNewsCard(
                            item = item,
                            backdrop = backdrop,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNewsClicked(item.link)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BearBoxGlassNewsCard(
    item: LuminaNewsItem,
    backdrop: Backdrop,
    onClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(animationScope = scope) }
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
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
                    val scale = lerp(1f, 0.97f, progress)
                    val maxOffset = size.minDimension
                    val offset = highlight.offset
                    translationX = maxOffset * tanh(0.03f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.03f * offset.y / maxOffset)
                    val angle = atan2(offset.y, offset.x)
                    val dragScale = 2.dp.toPx() / size.height
                    scaleX = scale + dragScale * abs(cos(angle) * offset.x / size.maxDimension) * (size.width / size.height).fastCoerceAtMost(1f)
                    scaleY = scale + dragScale * abs(sin(angle) * offset.y / size.maxDimension) * (size.height / size.width).fastCoerceAtMost(1f)
                },
                onDrawSurface = { drawRect(BearBoxPalette.GlassCardFilm) },
            )
            .border(0.6.dp, Color.White.copy(alpha = 0.14f), shape)
            .clip(shape)
            .then(highlight.modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .background(BearBoxPalette.CyanGlow.copy(alpha = 0.14f), Capsule())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = item.source.ifBlank { "Discover" },
                    color = BearBoxPalette.CyanGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "Live • Read →",
                color = BearBoxPalette.TextSecondary,
                fontSize = 11.sp,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = item.title,
                color = BearBoxPalette.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 21.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!item.imageUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(12.dp))
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 96.dp, height = 74.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f)),
                )
            }
        }
    }
}
