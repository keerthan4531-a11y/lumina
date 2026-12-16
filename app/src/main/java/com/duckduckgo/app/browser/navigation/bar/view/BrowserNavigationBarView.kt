/*
 * Copyright (c) 2025 DuckDuckGo
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.duckduckgo.app.browser.navigation.bar.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.DrawableRes
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.coordinatorlayout.widget.CoordinatorLayout.AttachedBehavior
import androidx.coordinatorlayout.widget.CoordinatorLayout.Behavior
import androidx.core.content.ContextCompat
import androidx.core.view.doOnAttach
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duckduckgo.app.browser.R
import com.duckduckgo.app.browser.databinding.ViewBrowserNavigationBarBinding
import com.duckduckgo.common.ui.foldingdock.FoldingDock
import com.duckduckgo.common.ui.foldingdock.FoldingDockTab
import com.duckduckgo.common.ui.liquid.LocalAppBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command.NotifyAutofillButtonClicked
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command.NotifyBookmarksButtonClicked
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command.NotifyFireButtonClicked
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command.NotifyMenuButtonClicked
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command.NotifyNewTabButtonClicked
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command.NotifyTabsButtonClicked
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.Command.NotifyTabsButtonLongClicked
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.EnabledState
import com.duckduckgo.app.browser.navigation.bar.view.BrowserNavigationBarViewModel.ViewState
import com.duckduckgo.app.browser.omnibar.OmnibarType
import com.duckduckgo.app.browser.omnibar.OmnibarView
import com.duckduckgo.app.browser.webview.TopOmnibarBrowserContainerLayoutBehavior
import com.duckduckgo.browser.ui.PulseAnimation
import com.duckduckgo.codegen.annotations.InjectWith
import com.duckduckgo.common.ui.viewbinding.viewBinding
import com.duckduckgo.common.utils.ConflatedJob
import com.duckduckgo.common.utils.ViewViewModelFactory
import com.duckduckgo.di.android.support.AndroidSupportInjection
import com.duckduckgo.di.scopes.ViewScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import kotlin.math.abs

@InjectWith(ViewScope::class)
class BrowserNavigationBarView @JvmOverloads constructor(
    private val context: Context,
    private val attrs: AttributeSet? = null,
    defStyle: Int = 0,
) : FrameLayout(context, attrs, defStyle), AttachedBehavior {

    override fun setVisibility(visibility: Int) {
        val isVisibilityUpdated = this.visibility != visibility

        super.setVisibility(visibility)

        /**
         * This notifies all view behaviors that depend on the [BrowserNavigationBarView] to recalculate whenever the bar's visibility changes,
         * for example, we require that in [TopOmnibarBrowserContainerLayoutBehavior] to remove the bottom inset when navigation bar disappears.
         * The base coordinator behavior doesn't notify dependent views when visibility changes, so we need to do that manually.
         */
        val parent = parent
        if (isVisibilityUpdated && parent is CoordinatorLayout) {
            parent.dispatchDependentViewsChanged(this)
        }
    }

    @Inject
    lateinit var viewModelFactory: ViewViewModelFactory

    private val binding: ViewBrowserNavigationBarBinding by viewBinding()

    private val viewModel: BrowserNavigationBarViewModel by lazy {
        ViewModelProvider(
            findViewTreeViewModelStoreOwner()!!,
            viewModelFactory,
        )[BrowserNavigationBarViewModel::class.java]
    }

    private var conflatedCommandsJob: ConflatedJob = ConflatedJob()
    private var conflatedStateJob: ConflatedJob = ConflatedJob()

    private val lifecycleOwner: LifecycleOwner by lazy {
        requireNotNull(findViewTreeLifecycleOwner())
    }

    private val pulseAnimation: PulseAnimation by lazy {
        PulseAnimation(lifecycleOwner)
    }

    val popupMenuAnchor: View = binding.menuButton

    var browserNavigationBarObserver: BrowserNavigationBarObserver? = null

    private var composeViewState by mutableStateOf<ViewState?>(null)
    private var selectedDockKey by mutableStateOf("bookmarks")
    private var isDockFolded by mutableStateOf(false)

    fun setViewMode(viewMode: ViewMode) {
        doOnAttach {
            viewModel.setViewMode(viewMode)
        }
    }

    fun setFireButtonHighlight(highlighted: Boolean) {
        doOnAttach {
            viewModel.setFireButtonHighlight(highlighted)
        }
    }

    fun setLocked(locked: Boolean) {
        doOnAttach {
            viewModel.setLocked(locked)
        }
    }

    fun setBrowserMenuIcon(@DrawableRes icon: Int) {
        doOnAttach {
            ContextCompat.getDrawable(this.context, icon)?.let {
                binding.browserMenuImageView.setImageDrawable(it)
            }
        }
    }

    fun disableViewStateSaving() {
        binding.browserMenuImageView.isSaveEnabled = false
        binding.tabsButton.isSaveEnabled = false
        binding.fireIconImageView.isSaveEnabled = false
        binding.bookmarksImageView.isSaveEnabled = false
        binding.autofillButtonImageView.isSaveEnabled = false
        binding.newTabButtonImageView.isSaveEnabled = false
    }

    override fun onAttachedToWindow() {
        AndroidSupportInjection.inject(this)
        super.onAttachedToWindow()

        val viewTreeLifecycleOwner = findViewTreeLifecycleOwner()!!
        viewTreeLifecycleOwner.lifecycle.addObserver(viewModel)
        val coroutineScope = viewTreeLifecycleOwner.lifecycleScope

        conflatedCommandsJob += viewModel.commands
            .onEach(::processCommands)
            .launchIn(coroutineScope)

        conflatedStateJob += viewModel.viewState
            .onEach(::renderView)
            .launchIn(coroutineScope)

        binding.foldingDockComposeView.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool,
        )
        binding.foldingDockComposeView.setContent {
            val state = composeViewState
            if (state != null && state.isVisible) {
                val backdrop = rememberLayerBackdrop()
                val dockTabs = buildList {
                    if (state.newTabButtonVisible) {
                        add(
                            FoldingDockTab(
                                key = "new_tab",
                                title = "New Tab",
                                icon = com.duckduckgo.mobile.android.R.drawable.ic_add_24,
                                onClick = {
                                    selectedDockKey = "new_tab"
                                    viewModel.onNewTabButtonClicked()
                                },
                            ),
                        )
                    }
                    if (state.autofillButtonVisible) {
                        add(
                            FoldingDockTab(
                                key = "autofill",
                                title = "Autofill",
                                icon = com.duckduckgo.mobile.android.R.drawable.ic_key_24,
                                onClick = {
                                    selectedDockKey = "autofill"
                                    viewModel.onAutofillButtonClicked()
                                },
                            ),
                        )
                    }
                    if (state.bookmarksButtonVisible) {
                        add(
                            FoldingDockTab(
                                key = "bookmarks",
                                title = "Bookmarks",
                                icon = com.duckduckgo.mobile.android.R.drawable.ic_bookmarks_24,
                                onClick = {
                                    selectedDockKey = "bookmarks"
                                    viewModel.onBookmarksButtonClicked()
                                },
                            ),
                        )
                    }
                    if (state.fireButtonVisible) {
                        add(
                            FoldingDockTab(
                                key = "fire",
                                title = "Fire",
                                icon = com.duckduckgo.mobile.android.R.drawable.ic_fire_24,
                                onClick = {
                                    selectedDockKey = "fire"
                                    viewModel.onFireButtonClicked()
                                },
                            ),
                        )
                    }
                    if (state.tabsButtonVisible) {
                        add(
                            FoldingDockTab(
                                key = "tabs",
                                title = if (state.tabsCount > 0) "Tabs (${state.tabsCount})" else "Tabs",
                                icon = com.duckduckgo.mobile.android.R.drawable.ic_tab_24,
                                onClick = {
                                    selectedDockKey = "tabs"
                                    viewModel.onTabsButtonClicked()
                                },
                            ),
                        )
                    }
                    add(
                        FoldingDockTab(
                            key = "menu",
                            title = "Menu",
                            icon = com.duckduckgo.mobile.android.R.drawable.ic_menu_vertical_24,
                            onClick = {
                                selectedDockKey = "menu"
                                viewModel.onMenuButtonClicked()
                            },
                        ),
                    )
                }

                CompositionLocalProvider(LocalAppBackdrop provides backdrop) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        // Ambient backdrop layer so FoldingDock shader refracts rich depth
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .layerBackdrop(backdrop)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0x000A0A0F),
                                            Color(0xCC0A0A0F),
                                        ),
                                    ),
                                ),
                        )
                        val haptic = LocalHapticFeedback.current
                        val contentTabs = dockTabs.dropLast(1)
                        val selectedContentIndex = contentTabs.indexOfFirst { it.key == selectedDockKey }.coerceAtLeast(0)
                        FoldingDock(
                            tabs = dockTabs,
                            selectedKey = selectedDockKey,
                            folded = isDockFolded,
                            onUnfold = { isDockFolded = false },
                            hasSearchTab = true,
                            showLabels = true,
                            accentColor = Color(0xFF00E5FF),
                            openBar = if (contentTabs.size >= 2) {
                                { barModifier ->
                                    LiquidBottomTabs(
                                        selectedTabIndex = { selectedContentIndex },
                                        onTabSelected = { idx ->
                                            val tab = contentTabs.getOrNull(idx)
                                            if (tab != null && tab.key != selectedDockKey) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                tab.onClick()
                                            }
                                        },
                                        backdrop = backdrop,
                                        tabsCount = contentTabs.size,
                                        modifier = barModifier.height(64.dp),
                                    ) {
                                        contentTabs.forEach { tab ->
                                            val isSelected = tab.key == selectedDockKey
                                            LiquidBottomTab(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    tab.onClick()
                                                },
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = tab.icon),
                                                    contentDescription = tab.title,
                                                    tint = if (isSelected) Color(0xFF00E5FF) else Color(0xFFE8EAED),
                                                    modifier = Modifier.size(22.dp),
                                                )
                                                Text(
                                                    text = tab.title,
                                                    color = if (isSelected) Color(0xFF00E5FF) else Color(0xFF9AA0A6),
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }

        listOf(
            binding.newTabButton,
            binding.autofillButton,
            binding.bookmarksButton,
            binding.fireButton,
            binding.tabsButton,
            binding.menuButton,
        ).forEach { btn ->
            btn.setOnTouchListener { v, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        v.animate().scaleX(0.85f).scaleY(0.85f).setDuration(110)
                            .setInterpolator(android.view.animation.DecelerateInterpolator()).start()
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(300)
                            .setInterpolator(android.view.animation.OvershootInterpolator(2.2f)).start()
                    }
                }
                false
            }
        }

        binding.newTabButton.setOnClickListener {
            viewModel.onNewTabButtonClicked()
        }

        binding.autofillButton.setOnClickListener {
            viewModel.onAutofillButtonClicked()
        }

        binding.bookmarksButton.setOnClickListener {
            viewModel.onBookmarksButtonClicked()
        }

        binding.fireButton.setOnClickListener {
            viewModel.onFireButtonClicked()
        }

        binding.tabsButton.setOnClickListener {
            viewModel.onTabsButtonClicked()
        }

        binding.tabsButton.setOnLongClickListener {
            viewModel.onTabsButtonLongClicked()
        }

        binding.menuButton.setOnClickListener {
            viewModel.onMenuButtonClicked()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        findViewTreeLifecycleOwner()?.lifecycle?.removeObserver(viewModel)
        conflatedCommandsJob.cancel()
        conflatedStateJob.cancel()
    }

    override fun getBehavior(): Behavior<*> {
        return BottomViewBehavior(context, attrs)
    }

    private fun renderView(viewState: ViewState) {
        composeViewState = viewState
        binding.root.isVisible = viewState.isVisible

        binding.newTabButton.isVisible = viewState.newTabButtonVisible
        binding.autofillButton.isVisible = viewState.autofillButtonVisible
        binding.bookmarksButton.isVisible = viewState.bookmarksButtonVisible
        binding.fireButton.isVisible = viewState.fireButtonVisible
        binding.tabsButton.isVisible = viewState.tabsButtonVisible
        binding.tabsButton.count = viewState.tabsCount
        binding.tabsButton.hasUnread = viewState.hasUnreadTabs
        binding.browserMenuHighlight.isVisible = viewState.showBrowserMenuHighlight
        binding.shadowView.isVisible = viewState.showShadow

        renderFireButtonPulseAnimation(enabled = viewState.fireButtonHighlighted)
        applyEnabledState(viewState.enabledState)
    }

    private fun applyEnabledState(state: EnabledState) {
        val enabled = state == EnabledState.ALL
        val fireEnabled = enabled || state == EnabledState.FIRE_BUTTON_ONLY

        applyEnabled(binding.newTabButton, enabled)
        applyEnabled(binding.autofillButton, enabled)
        applyEnabled(binding.bookmarksButton, enabled)
        applyEnabled(binding.tabsButton, enabled)
        applyEnabled(binding.menuButton, enabled)
        applyEnabled(binding.fireButton, fireEnabled)
    }

    private fun applyEnabled(view: View, enabled: Boolean) {
        view.isEnabled = enabled
        view.alpha = if (enabled) 1.0f else 0.4f
    }

    private fun processCommands(command: Command) {
        when (command) {
            NotifyFireButtonClicked -> browserNavigationBarObserver?.onFireButtonClicked()
            NotifyTabsButtonClicked -> browserNavigationBarObserver?.onTabsButtonClicked()
            NotifyTabsButtonLongClicked -> browserNavigationBarObserver?.onTabsButtonLongClicked()
            NotifyMenuButtonClicked -> browserNavigationBarObserver?.onMenuButtonClicked()
            NotifyBookmarksButtonClicked -> browserNavigationBarObserver?.onBookmarksButtonClicked()
            NotifyNewTabButtonClicked -> browserNavigationBarObserver?.onNewTabButtonClicked()
            NotifyAutofillButtonClicked -> browserNavigationBarObserver?.onAutofillButtonClicked()
        }
    }

    private fun renderFireButtonPulseAnimation(enabled: Boolean) {
        if (enabled) {
            if (!pulseAnimation.isActive) {
                doOnLayout {
                    pulseAnimation.playOn(targetView = binding.fireIconImageView)
                }
            }
        } else {
            pulseAnimation.stop()
        }
    }

    enum class ViewMode {
        CustomTab,
        NewTab,
        Browser,
        DuckAI,
        TabManager,
    }

    /**
     * Behavior that offsets the navigation bar proportionally to the offset of the top omnibar.
     */
    inner class BottomViewBehavior(
        context: Context,
        attrs: AttributeSet?,
    ) : Behavior<View>(context, attrs) {
        override fun layoutDependsOn(
            parent: CoordinatorLayout,
            child: View,
            dependency: View,
        ): Boolean {
            return dependency is OmnibarView && dependency.omnibarType == OmnibarType.SPLIT
        }

        override fun onDependentViewChanged(
            parent: CoordinatorLayout,
            child: View,
            dependency: View,
        ): Boolean {
            if (dependency is OmnibarView && dependency.omnibarType == OmnibarType.SPLIT) {
                val dependencyOffset = abs(dependency.top)
                val height = dependency.measuredHeight.toFloat().coerceAtLeast(1f)
                val offsetPercentage = dependencyOffset.toFloat() / height
                isDockFolded = offsetPercentage > 0.35f
                child.translationY = 0f
                return true
            }
            return false
        }
    }
}
