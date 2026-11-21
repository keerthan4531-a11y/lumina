/*
 * Copyright (c) 2026 DuckDuckGo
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

package com.duckduckgo.app.browser

import android.content.Context
import android.webkit.WebView
import com.duckduckgo.app.global.model.Site
import com.duckduckgo.browser.api.JsInjectorPlugin
import com.duckduckgo.di.scopes.AppScope
import com.duckduckgo.feature.toggles.api.Toggle
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.SingleIn
import javax.inject.Inject

@SingleIn(AppScope::class)
@ContributesIntoSet(AppScope::class)
class LuminaBrandingJsInjectorPlugin @Inject constructor(
    private val context: Context,
) : JsInjectorPlugin {

    // Cache the lottie library as base64 for injection
    private val lottieJsContent: String by lazy {
        try {
            context.assets.open("lottie_light.min.js").bufferedReader().readText()
        } catch (e: Exception) { "" }
    }

    // Cache raw JSON for animation data
    private val workAtHomeJsonRaw: String by lazy {
        try {
            context.assets.open("work_at_home.json").bufferedReader().readText()
        } catch (e: Exception) { "{}" }
    }

    private val cardJsonRaw: String by lazy {
        try {
            context.assets.open("Card.json").bufferedReader().readText()
        } catch (e: Exception) { "{}" }
    }

    override fun onPageStarted(
        webView: WebView,
        url: String?,
        isDesktopMode: Boolean?,
        activeExperiments: List<Toggle>,
    ) {
        injectLuminaScript(webView, url)
    }

    override fun onPageFinished(
        webView: WebView,
        url: String?,
        site: Site?,
    ) {
        injectLuminaScript(webView, url)
    }

    private fun injectLuminaScript(webView: WebView, url: String?) {
        val pageUrl = url ?: webView.url ?: ""
        if (pageUrl.isNotEmpty() && !pageUrl.contains("duck.ai") && !pageUrl.contains("duckduckgo.com") && !pageUrl.contains("duck")) return

        // Step 1: Inject lottie-web library (only once)
        injectLottieLibrary(webView)

        // Step 2: Inject animation data as globals (only once)
        injectAnimationData(webView)

        // Step 3: Inject the branding script
        injectBrandingScript(webView)
    }

    private fun injectLottieLibrary(webView: WebView) {
        if (lottieJsContent.isEmpty()) return
        val loaderScript = """
            (function() {
                if (window.lottie) return;
                try {
                    $lottieJsContent
                } catch(e) { console.log('Lumina lottie load error:', e); }
            })();
        """.trimIndent()
        webView.evaluateJavascript(loaderScript, null)
    }

    private fun injectAnimationData(webView: WebView) {
        // Inject work_at_home.json as a global
        val mascotScript = """
            (function() {
                if (window.__luminaMascotData) return;
                try {
                    window.__luminaMascotData = $workAtHomeJsonRaw;
                } catch(e) { console.log('Lumina mascot data error:', e); }
            })();
        """.trimIndent()
        webView.evaluateJavascript(mascotScript, null)

        // Inject Card.json as a global
        val cardScript = """
            (function() {
                if (window.__luminaCardData) return;
                try {
                    window.__luminaCardData = $cardJsonRaw;
                } catch(e) { console.log('Lumina card data error:', e); }
            })();
        """.trimIndent()
        webView.evaluateJavascript(cardScript, null)
    }

    private fun injectBrandingScript(webView: WebView) {
        val miniStarSvg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" width="18" height="18" class="lumina-chip-icon-svg"><defs><linearGradient id="chipNeon" x1="0%" y1="0%" x2="100%" y2="100%"><stop offset="0%" stop-color="#00f0ff"/><stop offset="100%" stop-color="#ec4899"/></linearGradient></defs><circle cx="10" cy="10" r="9" fill="#13172e" stroke="url(#chipNeon)" stroke-width="1.5"/><path d="M10 4 L11.2 8.8 L16 10 L11.2 11.2 L10 16 L8.8 11.2 L4 10 L8.8 8.8 Z" fill="#00f0ff"/><circle cx="10" cy="10" r="1.5" fill="#ffffff"/></svg>"""

        val script = """
            (function() {
                var miniStarSvg = '${miniStarSvg.replace("'", "\\'")}';

                function createLottieContainer(id, width, height, animData) {
                    var container = document.createElement('div');
                    container.id = id;
                    container.style.cssText = 'width:' + width + 'px;height:' + height + 'px;margin:0 auto;display:flex;align-items:center;justify-content:center;';
                    if (window.lottie && animData) {
                        try {
                            window.lottie.loadAnimation({
                                container: container,
                                renderer: 'svg',
                                loop: true,
                                autoplay: true,
                                animationData: animData
                            });
                        } catch(e) { console.log('Lumina lottie render error:', e); }
                    }
                    return container;
                }

                function applyLuminaBranding() {
                    try {
                        if (!document.head && !document.documentElement) return;

                        if (!document.getElementById('lumina-override-style')) {
                            var style = document.createElement('style');
                            style.id = 'lumina-override-style';
                            style.textContent = [
                                'svg.m2sbplDrGPJc_L2Hfl0Y,',
                                '.RM8cPgCF1NymxEVCc19D > svg:not(.lumina-chip-icon-svg),',
                                '[class*="RM8cPgCF"] > svg:not(.lumina-chip-icon-svg),',
                                '.BXf8VCyyOfjab0CgSDlg > div > svg:not(.lumina-chip-icon-svg),',
                                '.sk-lockup,',
                                '[class*="lockup"] svg:not(.lumina-chip-icon-svg),',
                                '[class*="EmptyState"] svg:not(.lumina-chip-icon-svg),',
                                '[class*="emptyState"] svg:not(.lumina-chip-icon-svg),',
                                'button[id*="how-duckai-works"] svg:not(.lumina-chip-icon-svg),',
                                'button[data-testid*="how-duckai-works"] svg:not(.lumina-chip-icon-svg),',
                                '.pyXYikPPbzPcmILFlzUA svg:not(.lumina-chip-icon-svg),',
                                'li.NESepbvCIyRydpGot5G_ svg:not(.lumina-chip-icon-svg) {',
                                '  display: none !important;',
                                '  visibility: hidden !important;',
                                '  opacity: 0 !important;',
                                '  width: 0 !important;',
                                '  height: 0 !important;',
                                '}',
                                '',
                                '#lumina-lottie-mascot {',
                                '  display: flex !important;',
                                '  justify-content: center !important;',
                                '  align-items: center !important;',
                                '  margin: 0 auto 16px auto !important;',
                                '}',
                                '',
                                '#lumina-lottie-search {',
                                '  display: flex !important;',
                                '  justify-content: center !important;',
                                '  align-items: center !important;',
                                '  margin: 12px auto !important;',
                                '}',
                                '',
                                '.lumina-chip-icon-wrapper {',
                                '  display: inline-flex !important;',
                                '  align-items: center !important;',
                                '  justify-content: center !important;',
                                '  margin-right: 8px !important;',
                                '  vertical-align: middle !important;',
                                '}',
                                '',
                                '/* ===== LUMINA LIQUID GLASS SERP OVERHAUL ===== */',
                                'body, html {',
                                '  background: #04060b !important;',
                                '  color: #e2e8f0 !important;',
                                '  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif !important;',
                                '}',
                                '',
                                '/* Top Header Glassmorphism */',
                                '#header, header, .header-wrap, .header--aside {',
                                '  background: rgba(4, 6, 11, 0.82) !important;',
                                '  backdrop-filter: blur(24px) saturate(180%) !important;',
                                '  -webkit-backdrop-filter: blur(24px) saturate(180%) !important;',
                                '  border-bottom: 1px solid rgba(255, 255, 255, 0.10) !important;',
                                '  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.4) !important;',
                                '}',
                                '',
                                '/* Search Bar Pill */',
                                '#search_form, .search--header, .search-wrap--header {',
                                '  background: transparent !important;',
                                '}',
                                '#search_form_input, input[name="q"], input[type="text"] {',
                                '  background: rgba(19, 25, 54, 0.65) !important;',
                                '  border: 1px solid rgba(255, 255, 255, 0.18) !important;',
                                '  border-radius: 9999px !important;',
                                '  color: #ffffff !important;',
                                '  box-shadow: inset 0 1px 1px rgba(255, 255, 255, 0.1), 0 2px 10px rgba(0, 0, 0, 0.3) !important;',
                                '  padding: 10px 20px !important;',
                                '}',
                                '',
                                '/* Liquid Glass Result Cards */',
                                'article[data-testid="result"], .result, .nrn-react-div, .module--carousel {',
                                '  background: rgba(19, 25, 54, 0.45) !important;',
                                '  backdrop-filter: blur(18px) saturate(160%) !important;',
                                '  -webkit-backdrop-filter: blur(18px) saturate(160%) !important;',
                                '  border: 1px solid rgba(255, 255, 255, 0.08) !important;',
                                '  border-top: 1px solid rgba(255, 255, 255, 0.22) !important;',
                                '  border-radius: 20px !important;',
                                '  padding: 18px 22px !important;',
                                '  margin-bottom: 16px !important;',
                                '  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.35), inset 0 1px 0 rgba(255, 255, 255, 0.12) !important;',
                                '  transition: transform 0.25s cubic-bezier(0.34, 1.56, 0.64, 1), border-color 0.2s ease, box-shadow 0.2s ease !important;',
                                '}',
                                '',
                                'article[data-testid="result"]:hover, .result:hover {',
                                '  transform: translateY(-2px) scale(1.008) !important;',
                                '  border-color: rgba(0, 240, 255, 0.35) !important;',
                                '  box-shadow: 0 12px 35px rgba(0, 240, 255, 0.12), inset 0 1px 0 rgba(255, 255, 255, 0.3) !important;',
                                '}',
                                '',
                                '/* Result Title: Lumina Neon Cyan */',
                                'a[data-testid="result-title-a"], .result__title a, .result__a {',
                                '  color: #00f0ff !important;',
                                '  font-size: 19px !important;',
                                '  font-weight: 600 !important;',
                                '  text-decoration: none !important;',
                                '  letter-spacing: -0.2px !important;',
                                '}',
                                'a[data-testid="result-title-a"]:hover, .result__title a:hover {',
                                '  text-decoration: underline !important;',
                                '  color: #55f7ff !important;',
                                '}',
                                '',
                                '/* Result Snippet: Smooth High-Contrast Slate */',
                                '[data-result="snippet"], .result__snippet, [class*="snippet"] {',
                                '  color: #cbd5e1 !important;',
                                '  font-size: 14.5px !important;',
                                '  line-height: 1.65 !important;',
                                '  margin-top: 6px !important;',
                                '}',
                                '',
                                '/* URL and Badges: Frosted Glass Capsule */',
                                '[data-testid="result-extras"], .result__url, [class*="domain"] {',
                                '  background: rgba(255, 255, 255, 0.07) !important;',
                                '  border: 1px solid rgba(255, 255, 255, 0.1) !important;',
                                '  border-radius: 9999px !important;',
                                '  padding: 3px 10px !important;',
                                '  color: #94a3b8 !important;',
                                '  font-size: 12px !important;',
                                '  display: inline-flex !important;',
                                '  align-items: center !important;',
                                '  margin-bottom: 8px !important;',
                                '}',
                                '',
                                '/* DuckBar Navigation Pills */',
                                '.duckbar__tab, .zcm__link, [data-testid="duckbar-tab"] {',
                                '  color: #94a3b8 !important;',
                                '  border-radius: 9999px !important;',
                                '  padding: 6px 14px !important;',
                                '  transition: background 0.2s, color 0.2s !important;',
                                '}',
                                '.duckbar__tab.is-active, .zcm__link.is-active {',
                                '  background: rgba(0, 240, 255, 0.15) !important;',
                                '  color: #00f0ff !important;',
                                '  border: 1px solid rgba(0, 240, 255, 0.3) !important;',
                                '}',
                                '',
                                '/* ===== LUMINA AI INSTANT ANSWER HUD ===== */',
                                '.module--about, .zci, [data-testid="instant-answer"], [class*="instantAnswer"] {',
                                '  background: linear-gradient(135deg, rgba(20, 28, 62, 0.75) 0%, rgba(13, 17, 38, 0.85) 100%) !important;',
                                '  backdrop-filter: blur(22px) saturate(180%) !important;',
                                '  -webkit-backdrop-filter: blur(22px) saturate(180%) !important;',
                                '  border: 1.5px solid rgba(0, 240, 255, 0.35) !important;',
                                '  border-radius: 24px !important;',
                                '  box-shadow: 0 10px 40px rgba(0, 240, 255, 0.12), inset 0 1px 0 rgba(255, 255, 255, 0.3) !important;',
                                '  padding: 22px 26px !important;',
                                '  margin-bottom: 22px !important;',
                                '}',
                                '.module--about::before, .zci::before {',
                                '  content: "✦ LUMINA AI INSTANT ANSWER" !important;',
                                '  display: block !important;',
                                '  color: #00f0ff !important;',
                                '  font-size: 12px !important;',
                                '  font-weight: 700 !important;',
                                '  letter-spacing: 1px !important;',
                                '  margin-bottom: 12px !important;',
                                '}'
                            ].join('\n');
                            (document.head || document.documentElement).appendChild(style);
                        }

                        // 1. Replace center Duck logo with Work-at-Home Lottie
                        var headings = document.querySelectorAll('h1, h2, [class*="FjZGR6sx"]');
                        for (var i = 0; i < headings.length; i++) {
                            var h = headings[i];
                            var text = (h.textContent || '').trim();
                            if (text.indexOf('Lumina AI') !== -1 || text.indexOf('Duck.ai') !== -1 || text.indexOf('All chats are') !== -1) {
                                var container = h.parentElement;
                                if (container) {
                                    var duckSvgs = container.querySelectorAll('svg:not(.lumina-chip-icon-svg)');
                                    for (var d = 0; d < duckSvgs.length; d++) {
                                        if (!duckSvgs[d].closest('#lumina-lottie-mascot')) {
                                            duckSvgs[d].style.setProperty('display', 'none', 'important');
                                            duckSvgs[d].style.setProperty('visibility', 'hidden', 'important');
                                        }
                                    }
                                    if (!container.querySelector('#lumina-lottie-mascot') && window.__luminaMascotData) {
                                        var lottieDiv = createLottieContainer('lumina-lottie-mascot', 160, 160, window.__luminaMascotData);
                                        container.insertBefore(lottieDiv, h);
                                    }
                                }
                            }
                        }

                        // 2. Fallback hero container
                        var heroContainers = document.querySelectorAll('.RM8cPgCF1NymxEVCc19D, [class*="RM8cPgCF"]');
                        for (var hc = 0; hc < heroContainers.length; hc++) {
                            var hCont = heroContainers[hc];
                            var existingDuck = hCont.querySelectorAll('svg:not(.lumina-chip-icon-svg)');
                            for (var ed = 0; ed < existingDuck.length; ed++) {
                                if (!existingDuck[ed].closest('#lumina-lottie-mascot')) {
                                    existingDuck[ed].style.setProperty('display', 'none', 'important');
                                }
                            }
                            if (!hCont.querySelector('#lumina-lottie-mascot') && window.__luminaMascotData) {
                                var mDiv = createLottieContainer('lumina-lottie-mascot', 160, 160, window.__luminaMascotData);
                                hCont.insertBefore(mDiv, hCont.firstChild);
                            }
                        }

                        // 3. Replace duck icon in chips
                        var chips = document.querySelectorAll('button, li, [role="tab"]');
                        for (var k = 0; k < chips.length; k++) {
                            var c = chips[k];
                            var cText = c.textContent || '';
                            if (cText.indexOf('How Lumina AI Works') !== -1 || cText.indexOf('How Duck.ai Works') !== -1) {
                                var dIcon = c.querySelector('svg:not(.lumina-chip-icon-svg)');
                                if (dIcon) {
                                    dIcon.style.setProperty('display', 'none', 'important');
                                    if (!c.querySelector('.lumina-chip-icon-wrapper')) {
                                        var badge = document.createElement('span');
                                        badge.className = 'lumina-chip-icon-wrapper';
                                        badge.innerHTML = miniStarSvg;
                                        c.insertBefore(badge, dIcon);
                                    }
                                }
                            }
                        }

                        // 4. Hide any SVG matching Duck colors
                        var allSvgs = document.querySelectorAll('svg:not(.lumina-chip-icon-svg)');
                        for (var s = 0; s < allSvgs.length; s++) {
                            var svgEl = allSvgs[s];
                            if (svgEl.closest('#lumina-lottie-mascot') || svgEl.closest('#lumina-lottie-search')) continue;
                            var html = svgEl.outerHTML || '';
                            var isDuck = (
                                html.indexOf('F05F2B') !== -1 || html.indexOf('f05f2b') !== -1 ||
                                html.indexOf('de5833') !== -1 || html.indexOf('DE5833') !== -1 ||
                                html.indexOf('M63.44') !== -1 || html.indexOf('m2sbplDrGPJc_L2Hfl0Y') !== -1 ||
                                html.indexOf('M18.396 8.835') !== -1 || html.indexOf('23c6.075') !== -1
                            );
                            if (isDuck) {
                                svgEl.style.setProperty('display', 'none', 'important');
                                svgEl.style.setProperty('visibility', 'hidden', 'important');
                            }
                        }

                        // 5. Web Search Animation (Card.json)
                        var searchIndicators = document.querySelectorAll(
                            '[class*="searching"], [class*="Searching"], [data-testid*="search"], [class*="tool"]'
                        );
                        for (var si = 0; si < searchIndicators.length; si++) {
                            var searchEl = searchIndicators[si];
                            var searchText = (searchEl.textContent || '').toLowerCase();
                            if (searchText.indexOf('searching') !== -1 || searchText.indexOf('search the web') !== -1) {
                                if (!searchEl.querySelector('#lumina-lottie-search') && window.__luminaCardData) {
                                    var existingIcons = searchEl.querySelectorAll('svg, img, .spinner');
                                    for (var ei = 0; ei < existingIcons.length; ei++) {
                                        if (!existingIcons[ei].closest('#lumina-lottie-search')) {
                                            existingIcons[ei].style.setProperty('display', 'none', 'important');
                                        }
                                    }
                                    var searchLottie = createLottieContainer('lumina-lottie-search', 120, 100, window.__luminaCardData);
                                    searchEl.insertBefore(searchLottie, searchEl.firstChild);
                                }
                            }
                        }

                        var toolContainers = document.querySelectorAll('[class*="ToolUse"], [class*="tool_use"], [class*="toolUse"]');
                        for (var tc = 0; tc < toolContainers.length; tc++) {
                            var toolEl = toolContainers[tc];
                            var toolText = (toolEl.textContent || '').toLowerCase();
                            if (toolText.indexOf('search') !== -1 && !toolEl.querySelector('#lumina-lottie-search') && window.__luminaCardData) {
                                var existingToolIcons = toolEl.querySelectorAll('svg:not(.lumina-chip-icon-svg)');
                                for (var eti = 0; eti < existingToolIcons.length; eti++) {
                                    if (!existingToolIcons[eti].closest('#lumina-lottie-search')) {
                                        existingToolIcons[eti].style.setProperty('display', 'none', 'important');
                                    }
                                }
                                var toolSearchLottie = createLottieContainer('lumina-lottie-search', 120, 100, window.__luminaCardData);
                                toolEl.insertBefore(toolSearchLottie, toolEl.firstChild);
                            }
                        }

                        // 6. Replace text references
                        var walker = document.createTreeWalker(document.body || document.documentElement, NodeFilter.SHOW_TEXT, null, false);
                        var node;
                        while ((node = walker.nextNode())) {
                            if (node.nodeValue) {
                                if (node.nodeValue.indexOf('Duck.ai') !== -1) {
                                    node.nodeValue = node.nodeValue.replace(/Duck\.ai/g, 'Lumina AI');
                                }
                                if (node.nodeValue.indexOf('DuckDuckGo') !== -1) {
                                    node.nodeValue = node.nodeValue.replace(/DuckDuckGo/g, 'Lumina');
                                }
                            }
                        }

                        if (document.title && document.title.indexOf('Duck') !== -1) {
                            document.title = document.title.replace(/Duck\.ai/g, 'Lumina AI').replace(/DuckDuckGo/g, 'Lumina');
                        }
                    } catch (e) { console.log('Lumina branding error:', e); }
                }

                // Wait for lottie to be available, then apply
                function waitAndApply() {
                    if (window.lottie) {
                        applyLuminaBranding();
                        if (window.MutationObserver && !window.__luminaObserverActive) {
                            window.__luminaObserverActive = true;
                            var debounceTimer;
                            var obs = new MutationObserver(function() {
                                clearTimeout(debounceTimer);
                                debounceTimer = setTimeout(applyLuminaBranding, 200);
                            });
                            obs.observe(document.documentElement, { childList: true, subtree: true, characterData: true });
                        }
                    } else {
                        setTimeout(waitAndApply, 150);
                    }
                }
                waitAndApply();
            })();
        """.trimIndent()

        webView.evaluateJavascript(script, null)
    }

    /**
     * Converts a Kotlin string to a JavaScript string literal, properly escaping
     * all special characters for safe injection via evaluateJavascript.
     */
    private fun kotlinStringToJsLiteral(input: String): String {
        val escaped = input
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
            .replace("\u0000", "")
        return "\"$escaped\""
    }
}
