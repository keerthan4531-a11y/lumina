/*
 * Copyright (c) 2026 DuckDuckGo / Lumina Space Edition
 *
 * Page Backdrop recording for in-content liquid glass refraction
 */

package com.duckduckgo.common.ui.liquid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

val LocalPageBackdrop = compositionLocalOf<LayerBackdrop?> { null }

object PageGlass {
    var live by mutableStateOf(true)
}

val pageBackdropOrNull: LayerBackdrop?
    @Composable get() = if (PageGlass.live) LocalPageBackdrop.current else null

@Composable
fun PageBackdropHost(
    modifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    Box(modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(backdrop),
            content = background,
        )
        CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}
