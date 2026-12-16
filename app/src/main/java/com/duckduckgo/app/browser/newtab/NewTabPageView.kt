/*
 * Copyright (c) 2024 DuckDuckGo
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

package com.duckduckgo.app.browser.newtab

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.speech.RecognizerIntent
import android.widget.LinearLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import com.duckduckgo.app.browser.R
import com.duckduckgo.app.browser.HomeBackgroundLogo
import com.duckduckgo.app.browser.databinding.ViewNewTabBinding
import com.duckduckgo.app.browser.favicon.FaviconManager
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.DismissMessage
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.LaunchAddWidget
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.LaunchAppTPOnboarding
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.LaunchDefaultBrowser
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.LaunchDefaultCredentialProvider
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.LaunchPlayStore
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.LaunchScreen
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.SharePromoLinkRMF
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.Command.SubmitUrl
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.NewTabPageViewModelFactory
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.NewTabPageViewModelProviderFactory
import com.duckduckgo.app.browser.newtab.NewTabPageViewModel.ViewState
import com.duckduckgo.app.browser.remotemessage.asMessage
import com.duckduckgo.app.global.view.launchDefaultAppActivity
import com.duckduckgo.app.statistics.pixels.Pixel
import com.duckduckgo.app.tabs.BrowserNav
import com.duckduckgo.app.widget.AddWidgetLauncher
import com.duckduckgo.appbuildconfig.api.AppBuildConfig
import com.duckduckgo.browser.feature.toggles.AndroidBrowserConfigFeature
import com.duckduckgo.codegen.annotations.InjectWith
import com.duckduckgo.common.ui.store.AppTheme
import com.duckduckgo.common.ui.view.gone
import com.duckduckgo.common.ui.view.show
import com.duckduckgo.common.ui.view.toPx
import com.duckduckgo.common.ui.viewbinding.viewBinding
import com.duckduckgo.common.utils.ConflatedJob
import com.duckduckgo.common.utils.DispatcherProvider
import com.duckduckgo.common.utils.plugins.PluginPoint
import com.duckduckgo.di.android.support.AndroidSupportInjection
import com.duckduckgo.di.scopes.ViewScope
import com.duckduckgo.duckchat.api.DuckChatInputModeState
import com.duckduckgo.duckchat.api.InputMode
import com.duckduckgo.duckchat.api.nativeinput.NativeInputState
import com.duckduckgo.mobile.android.app.tracking.ui.AppTrackingProtectionScreens.AppTrackerOnboardingActivityWithEmptyParamsParams
import com.duckduckgo.navigation.api.GlobalActivityStarter
import com.duckduckgo.navigation.api.GlobalActivityStarter.DeeplinkActivityParams
import com.duckduckgo.newtabpage.api.interactions.HatchInteractionsPlugin
import com.duckduckgo.nextsteps.api.NextSteps
import com.duckduckgo.remote.messaging.api.RemoteMessage
import com.duckduckgo.remote.messaging.api.SharePromoLinkIntentFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority.WARN
import logcat.asLog
import logcat.logcat
import javax.inject.Inject

@InjectWith(ViewScope::class)
class NewTabPageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0,
    private val showLogo: Boolean = true,
    private val onHasContent: ((Boolean) -> Unit)? = null,
) : LinearLayout(context, attrs, defStyle) {

    @Inject
    lateinit var globalActivityStarter: GlobalActivityStarter

    @Inject
    lateinit var browserNav: BrowserNav

    @Inject
    lateinit var faviconManager: FaviconManager

    @Inject
    lateinit var pixel: Pixel

    @Inject
    lateinit var appTheme: AppTheme

    @Inject
    lateinit var dispatchers: DispatcherProvider

    @Inject
    lateinit var appBuildConfig: AppBuildConfig

    @Inject
    lateinit var addWidgetLauncher: AddWidgetLauncher

    @Inject
    lateinit var androidBrowserConfig: AndroidBrowserConfigFeature

    @Inject
    lateinit var inputModeState: DuckChatInputModeState

    @Inject
    lateinit var sharePromoLinkIntentFactory: SharePromoLinkIntentFactory

    @Inject
    lateinit var hatchInteractionsPlugins: PluginPoint<HatchInteractionsPlugin>

    @Inject
    lateinit var ntpEngagementTracker: NtpEngagementTracker

    @Inject
    lateinit var nextSteps: NextSteps

    private val binding: ViewNewTabBinding by viewBinding()

    private val homeBackgroundLogo by lazy { HomeBackgroundLogo(binding.ddgLogo) }

    @Inject
    lateinit var viewModelFactory: NewTabPageViewModelFactory

    private val viewModel: NewTabPageViewModel by lazy {
        val owner = findViewTreeViewModelStoreOwner()!!
        val tabNextStepsState = ViewModelProvider(owner)[TabNextStepsState::class.java]
        val providerFactory = NewTabPageViewModelProviderFactory(viewModelFactory, showDaxLogo = showLogo, tabNextStepsState)
        ViewModelProvider(owner = owner, factory = providerFactory)[NewTabPageViewModel::class.java]
    }

    private val conflatedStateJob = ConflatedJob()
    private val conflatedCommandJob = ConflatedJob()
    private val conflatedNativeInputJob = ConflatedJob()
    private val conflatedChatModeJob = ConflatedJob()

    private var lastSelectedMode: InputMode? = null
    private var logoAnimator: ValueAnimator? = null
    private var nextStepsSectionJob: Job? = null

    private var composeNewsItems by mutableStateOf<List<LuminaNewsItem>>(emptyList())
    private var composeSelectedTopicIndex by mutableIntStateOf(0)
    private var composeIsLoadingNews by mutableStateOf(true)

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN && ntpEngagementTracker.shouldReportEngagement()) {
            hatchInteractionsPlugins.getPlugins().forEach { it.onNtpEngaged() }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onAttachedToWindow() {
        AndroidSupportInjection.inject(this)
        super.onAttachedToWindow()

        findViewTreeLifecycleOwner()?.lifecycle?.addObserver(viewModel)

        configureLogoAnimation()
        setupLuminaSpaceTheme()

        conflatedStateJob += viewModel.viewState
            .onEach { render(it) }
            .launchIn(findViewTreeLifecycleOwner()?.lifecycleScope!!)

        conflatedCommandJob += viewModel.commands()
            .onEach { processCommands(it) }
            .launchIn(findViewTreeLifecycleOwner()?.lifecycleScope!!)

        // Search-only drops the UTI chrome margin so the logo isn't left too low.
        conflatedNativeInputJob += inputModeState.inputModeCapability
            .map { capability -> capability != NativeInputState.InputMode.SEARCH_ONLY }
            .onEach { updateLogoMargin(it) }
            .launchIn(findViewTreeLifecycleOwner()?.lifecycleScope!!)

        conflatedChatModeJob += inputModeState.displayedMode
            .onEach { mode -> updateLogoForMode(mode) }
            .launchIn(findViewTreeLifecycleOwner()?.lifecycleScope!!)

        disableViewStateSaving()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()

        findViewTreeLifecycleOwner()?.lifecycle?.removeObserver(viewModel)
        conflatedStateJob.cancel()
        conflatedCommandJob.cancel()
        conflatedNativeInputJob.cancel()
        conflatedChatModeJob.cancel()
        nextStepsSectionJob?.cancel()
        nextStepsSectionJob = null
        logoAnimator?.cancel()
        logoAnimator = null
        lastSelectedMode = null
    }

    private fun configureLogoAnimation() {
        with(binding.ddgLogo) {
            repeatCount = com.airbnb.lottie.LottieDrawable.INFINITE
            setAnimation(R.raw.card_animation)
            playAnimation()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun View.applyLiquidPressPhysics(scaleDown: Float = 0.94f) {
        setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    v.animate()
                        .scaleX(scaleDown)
                        .scaleY(scaleDown)
                        .setDuration(110)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(300)
                        .setInterpolator(OvershootInterpolator(2.2f))
                        .start()
                }
            }
            false
        }
    }

    private fun triggerSearch(query: String = "") {
        try {
            val act = context as? com.duckduckgo.app.browser.BrowserActivity
            if (act != null) {
                act.launchSearch(query)
                return
            }
            binding.tvSearchPlaceholder.requestFocus()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(binding.tvSearchPlaceholder, InputMethodManager.SHOW_IMPLICIT)
        } catch (e: Exception) {
            logcat(WARN) { "Failed to trigger search: ${e.asLog()}" }
        }
    }

    private fun triggerVoiceSearch() {
        try {
            val act = context as? com.duckduckgo.app.browser.BrowserActivity
            if (act != null) {
                act.launchVoiceSearch()
                return
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            triggerSearch()
        }
    }

    private fun setupLuminaSpaceTheme() {
        // Direct interactive typing in center search bar
        binding.tvSearchPlaceholder.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            ) {
                val q = v.text?.toString()?.trim().orEmpty()
                if (q.isNotEmpty()) {
                    submitUrl(q)
                }
                true
            } else {
                false
            }
        }

        // Tapping the outer search bar pill focuses input and requests keyboard
        binding.luminaSearchBar.setOnClickListener {
            binding.tvSearchPlaceholder.requestFocus()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(binding.tvSearchPlaceholder, InputMethodManager.SHOW_IMPLICIT)
        }

        // Bear-box-ultra tactile spring touch physics
        binding.luminaSearchBar.applyLiquidPressPhysics(scaleDown = 0.97f)
        binding.btnVoiceSearch.applyLiquidPressPhysics(scaleDown = 0.88f)
        binding.btnAiLens.applyLiquidPressPhysics(scaleDown = 0.88f)
        binding.cardCatMode.applyLiquidPressPhysics(scaleDown = 0.92f)
        binding.cardExplore.applyLiquidPressPhysics(scaleDown = 0.92f)
        binding.cardNews.applyLiquidPressPhysics(scaleDown = 0.92f)
        binding.glanceBar.applyLiquidPressPhysics(scaleDown = 0.96f)
        binding.cardQuickSports.applyLiquidPressPhysics(scaleDown = 0.92f)
        binding.cardQuickSunrise.applyLiquidPressPhysics(scaleDown = 0.92f)

        // Google 4-Color Voice Mic Action
        binding.btnVoiceSearch.setOnClickListener { triggerVoiceSearch() }

        // Google 4-Color Lens Action (Opens DuckChat AI)
        binding.btnAiLens.setOnClickListener {
            try {
                context.startActivity(browserNav.openDuckChat(context, duckChatUrl = "https://duck.ai"))
            } catch (e: Exception) {
                triggerSearch()
            }
        }

        // Chip: AI Mode -> opens Duck AI
        binding.cardCatMode.setOnClickListener {
            try {
                context.startActivity(browserNav.openDuckChat(context, duckChatUrl = "https://duck.ai"))
            } catch (e: Exception) {}
        }

        // Chip: Explore/Trending -> opens trending search
        binding.cardExplore.setOnClickListener {
            try {
                submitUrl("https://duckduckgo.com/?q=trending+today")
            } catch (e: Exception) {}
        }

        // Chip: News -> opens top news
        binding.cardNews.setOnClickListener {
            try {
                submitUrl("https://duckduckgo.com/?q=top+news+today")
            } catch (e: Exception) {}
        }

        // Quick Card 1: Sports -> Live cricket score
        binding.cardQuickSports.setOnClickListener {
            try {
                submitUrl("https://duckduckgo.com/?q=T20+IND+vs+WI+live+score")
            } catch (e: Exception) {}
        }

        // Quick Card 2: Weather -> Live weather
        binding.glanceBar.setOnClickListener {
            try {
                submitUrl("https://duckduckgo.com/?q=weather+Chinnamanur")
            } catch (e: Exception) {}
        }

        // Quick Card 3: Sunrise -> Sunrise info
        binding.cardQuickSunrise.setOnClickListener {
            try {
                submitUrl("https://duckduckgo.com/?q=sunrise+sunset+today")
            } catch (e: Exception) {}
        }

        // Initialize Real Discover News Engine & Liquid Segmented Tabs
        setupBearBoxComposeHome()
        setupLiquidSegmentedTabs()
        loadDynamicNewsFeed()
    }

    private fun setupBearBoxComposeHome() {
        val topics = listOf(null, "Technology", "Privacy Cybersecurity", "World", "Artificial Intelligence")
        binding.liquidHomeComposeView.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool,
        )
        binding.liquidHomeComposeView.setContent {
            BearBoxLuminaHome(
                newsItems = composeNewsItems,
                selectedTopicIndex = composeSelectedTopicIndex,
                isLoadingNews = composeIsLoadingNews,
                onSearchSubmit = { query ->
                    try {
                        submitUrl(query)
                    } catch (_: Exception) {
                        triggerSearch(query)
                    }
                },
                onVoiceClicked = { triggerVoiceSearch() },
                onAiChatClicked = {
                    try {
                        context.startActivity(browserNav.openDuckChat(context, duckChatUrl = "https://duck.ai"))
                    } catch (_: Exception) {
                        triggerSearch()
                    }
                },
                onQuickLinkClicked = { url ->
                    try {
                        submitUrl(url)
                    } catch (_: Exception) {}
                },
                onTopicSelected = { index ->
                    composeSelectedTopicIndex = index
                    loadDynamicNewsFeed(topics.getOrNull(index))
                },
                onNewsClicked = { link ->
                    try {
                        submitUrl(link)
                    } catch (_: Exception) {}
                },
            )
        }
    }

    private val newsFeedRepo by lazy { LuminaNewsFeedRepository() }

    private fun setupLiquidSegmentedTabs() {
        val tabs = listOf(
            binding.tabForYou to null,
            binding.tabTech to "Technology",
            binding.tabPrivacy to "Privacy Cybersecurity",
            binding.tabWorld to "World",
            binding.tabAI to "Artificial Intelligence",
        )

        tabs.forEach { (view, topic) ->
            view.applyLiquidPressPhysics(scaleDown = 0.90f)
            view.setOnClickListener {
                tabs.forEach { (otherView, _) ->
                    if (otherView == view) {
                        otherView.setBackgroundResource(R.drawable.bg_liquid_tab_active)
                        otherView.setTextColor(android.graphics.Color.WHITE)
                        otherView.setTypeface(null, android.graphics.Typeface.BOLD)
                    } else {
                        otherView.setBackgroundResource(0)
                        otherView.setTextColor(android.graphics.Color.parseColor("#FF9AA0A6"))
                        otherView.setTypeface(null, android.graphics.Typeface.NORMAL)
                    }
                }
                loadDynamicNewsFeed(topic)
            }
        }
    }

    private fun loadDynamicNewsFeed(topic: String? = null) {
        val owner = findViewTreeLifecycleOwner() ?: return
        composeIsLoadingNews = true
        owner.lifecycleScope.launch {
            try {
                val news = newsFeedRepo.fetchTopNews(topic)
                if (news.isNotEmpty()) {
                    composeNewsItems = news
                    bindNewsFeed(news)
                }
            } catch (e: Exception) {
                logcat(WARN) { "Failed to load dynamic news feed: ${e.asLog()}" }
            } finally {
                composeIsLoadingNews = false
            }
        }
    }

    private fun bindNewsFeed(news: List<LuminaNewsItem>) {
        if (news.isNotEmpty()) {
            val item1 = news[0]
            binding.tvDiscoverTitle1.text = item1.title
            binding.tvDiscoverSource1.text = item1.source
            binding.cardDiscover1.applyLiquidPressPhysics(0.97f)
            binding.cardDiscover1.setOnClickListener {
                try {
                    submitUrl(item1.link)
                } catch (e: Exception) {}
            }
        }
        if (news.size > 1) {
            val item2 = news[1]
            binding.tvDiscoverTitle2.text = item2.title
            binding.tvDiscoverSource2.text = item2.source
            binding.cardDiscover2.applyLiquidPressPhysics(0.97f)
            binding.cardDiscover2.setOnClickListener {
                try {
                    submitUrl(item2.link)
                } catch (e: Exception) {}
            }
        }
        if (news.size > 2) {
            val item3 = news[2]
            binding.tvDiscoverTitle3.text = item3.title
            binding.tvDiscoverSource3.text = item3.source
            binding.cardDiscover3.applyLiquidPressPhysics(0.97f)
            binding.cardDiscover3.setOnClickListener {
                try {
                    submitUrl(item3.link)
                } catch (e: Exception) {}
            }
        }
        if (news.size > 3) {
            val item4 = news[3]
            binding.tvDiscoverTitle4.text = item4.title
            binding.tvDiscoverSource4.text = item4.source
            binding.cardDiscover4.applyLiquidPressPhysics(0.97f)
            binding.cardDiscover4.setOnClickListener {
                try {
                    submitUrl(item4.link)
                } catch (e: Exception) {}
            }
        }
    }

    private fun updateLogoForMode(mode: InputMode) {
        val previous = lastSelectedMode
        if (previous == mode) return

        binding.ddgLogo.playAnimation()
        lastSelectedMode = mode
    }

    private companion object {
        private const val LOGO_ANIMATION_DURATION_MS = 350L
        private const val LOGO_MAX_FRAME = 15
    }

    private fun disableViewStateSaving() {
        findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
            val disableViewStateSaving = withContext(dispatchers.io()) {
                androidBrowserConfig.reduceBrowserTabBundleSize().isEnabled()
            }
            if (disableViewStateSaving) {
                binding.messageCta.disableStateSaving()
            }
        }
    }

    private fun showNextStepsSection() {
        if (binding.nextStepsContainer.childCount == 0) {
            inflateNextStepsSection()
        } else {
            binding.nextStepsContainer.show()
        }
    }

    private fun hideNextStepsSection() {
        nextStepsSectionJob?.cancel()
        nextStepsSectionJob = null
        binding.nextStepsContainer.removeAllViews()
        binding.nextStepsContainer.gone()
    }

    private fun inflateNextStepsSection() {
        if (nextStepsSectionJob?.isActive == true) return
        nextStepsSectionJob = findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
            val section = nextSteps.provideSectionView(context) ?: return@launch
            binding.nextStepsContainer.addView(section)
            binding.nextStepsContainer.show()
        }
    }

    private fun updateLogoMargin(nativeInputEnabled: Boolean) {
        // Space Cat mascot is centered in hero container with optimal layout spacing
    }

    private fun render(viewState: ViewState) {
        logcat { "New Tab: render $viewState" }

        onHasContent?.invoke(viewState.hasContent)

        if (viewState.showFireTabEmptyState) {
            binding.fireTabEmptyState.root.show()
            binding.indonesiaNewTabSectionView.gone()
            binding.appTrackingProtectionStateView.gone()
            binding.ddgLogo.gone()
            binding.messageCta.gone()
            hideNextStepsSection()
            binding.focusedFavourites.gone()
            return
        }
        binding.fireTabEmptyState.root.gone()
        binding.indonesiaNewTabSectionView.show()
        binding.appTrackingProtectionStateView.show()

        if (viewState.shouldShowLogo) {
            homeBackgroundLogo.showLogo()
        } else {
            homeBackgroundLogo.hideLogo()
        }
        if (viewState.showNextSteps) {
            binding.messageCta.gone()
            showNextStepsSection()
        } else if (viewState.message != null && viewState.onboardingComplete) {
            hideNextStepsSection()
            showRemoteMessage(viewState.message, viewState.messageImageFilePath, viewState.newMessage)
        } else {
            hideNextStepsSection()
            binding.messageCta.gone()
            if (viewState.lowPriorityMessage != null) {
                showLowPriorityMessage(viewState.lowPriorityMessage)
            }
        }

        if (viewState.favourites.isNullOrEmpty()) {
            binding.focusedFavourites.gone()
        } else {
            binding.focusedFavourites.show()
        }
    }

    private fun processCommands(command: Command) {
        when (command) {
            is DismissMessage -> {}
            is LaunchAppTPOnboarding -> launchAppTPOnboardingScreen()
            is LaunchDefaultBrowser -> launchDefaultBrowser()
            is LaunchPlayStore -> viewModel.openPlayStore(command.appPackage)
            is LaunchScreen -> launchScreen(command.screen, command.payload)
            is SharePromoLinkRMF -> launchSharePromoRMFPageChooser(command.url, command.shareTitle)
            is SubmitUrl -> submitUrl(command.url)
            is LaunchDefaultCredentialProvider -> launchDefaultCredentialProvider()
            is LaunchAddWidget -> addWidgetLauncher.launchAddWidget(context, command.widgetType)
        }
    }

    private fun launchDefaultBrowser() {
        context.launchDefaultAppActivity()
    }

    @SuppressLint("DenyListedApi")
    private fun launchDefaultCredentialProvider() {
        runCatching {
            val intent = if (appBuildConfig.sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                Intent(Settings.ACTION_CREDENTIAL_PROVIDER).apply {
                    data = android.net.Uri.parse("package:${context.packageName}")
                }
            } else {
                Intent(Settings.ACTION_SETTINGS)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent, null)
        }.onFailure {
            logcat { "RMF: Error launching credential provider / system settings." }
        }
    }

    private fun launchAppTPOnboardingScreen() {
        globalActivityStarter.start(context, AppTrackerOnboardingActivityWithEmptyParamsParams)
    }

    private fun launchSharePromoRMFPageChooser(
        url: String,
        shareTitle: String,
    ) {
        val share = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, url)
            putExtra(Intent.EXTRA_TITLE, shareTitle)
            type = "text/plain"
        }

        val pi = sharePromoLinkIntentFactory.pendingIntent(context)
        try {
            context.startActivity(Intent.createChooser(share, null, pi.intentSender))
        } catch (e: ActivityNotFoundException) {
            logcat(WARN) { "Activity not found: ${e.asLog()}" }
        }
    }

    private fun launchScreen(
        screen: String,
        payload: String,
    ) {
        context?.let {
            globalActivityStarter.start(it, DeeplinkActivityParams(screenName = screen, jsonArguments = payload), null)
        }
    }

    private fun submitUrl(url: String) {
        context.startActivity(browserNav.openInCurrentTab(context, url))
    }

    private fun showRemoteMessage(
        message: RemoteMessage,
        messageImageFilePath: String?,
        newMessage: Boolean,
    ) {
        val parentVisible = (this.parent as? View)?.isVisible ?: false
        val msg = message.asMessage(
            isLightModeEnabled = appTheme.isLightModeEnabled(),
            localImageFilePath = messageImageFilePath,
        )
        val shouldRender = parentVisible && (newMessage || binding.messageCta.isGone)

        if (msg != null && shouldRender) {
            binding.messageCta.onCloseButtonClicked {
                viewModel.onMessageCloseButtonClicked()
            }
            binding.messageCta.onPrimaryActionClicked {
                viewModel.onMessagePrimaryButtonClicked()
            }
            binding.messageCta.onSecondaryActionClicked {
                viewModel.onMessageSecondaryButtonClicked()
            }
            binding.messageCta.onPromoActionClicked {
                viewModel.onMessageActionButtonClicked()
            }
            binding.messageCta.onRemoteImageLoadFailed {
                viewModel.onRemoteImageLoadFailed()
            }
            binding.messageCta.onRemoteImageLoadSuccess {
                viewModel.onRemoteImageLoadSuccess()
            }
            binding.messageCta.setMessage(msg)

            binding.messageCta.show()
            viewModel.onMessageShown()
        }
    }

    private fun showLowPriorityMessage(message: LowPriorityMessage) {
        val parentVisible = (this.parent as? View)?.isVisible ?: false
        val shouldRender = parentVisible && binding.messageCta.isGone

        if (shouldRender) {
            binding.messageCta.setMessage(message.message)
            binding.messageCta.onCloseButtonClicked {
                findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
                    message.onCloseButtonClicked()
                    removeLowPriorityMessage()
                }
            }
            binding.messageCta.onPrimaryActionClicked {
                findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
                    message.onPrimaryButtonClicked()
                    viewModel.onLowPriorityMessagePrimaryButtonClicked()
                    removeLowPriorityMessage()
                }
            }
            binding.messageCta.onSecondaryActionClicked {
                findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
                    message.onSecondaryButtonClicked()
                    removeLowPriorityMessage()
                }
            }
            binding.messageCta.show()
            message.onMessageShown()
        }
    }

    private fun removeLowPriorityMessage() {
        binding.messageCta.gone()
    }
}
