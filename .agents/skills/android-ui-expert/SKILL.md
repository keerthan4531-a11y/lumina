---
name: android-ui-expert
description: Build premium, production-grade Android UI in Jetpack Compose (and XML when required) with a cosmic glassmorphism design system, neon glow, Lottie mascots, spring-physics micro-animations, adaptive layouts, and accessibility baked in. Use this skill whenever the user mentions Android screens, Jetpack Compose, Compose Multiplatform UI, XML layouts, Material 3, a home screen, launcher, browser or search app, Discover-style feed, dashboard, onboarding, dark theme, glassmorphism, neon or glow effects, Lottie, animated cards, or says a screen looks flat, plain, boring, ugly or "not premium", even if they never say "design system".
---

# Android UI Expert

Goal: produce Android screens that look like they shipped from a top-tier design studio, run at 60/120 fps, and work for everyone (TalkBack, large fonts, foldables, one-handed use). Beauty without performance and accessibility is a demo, not a product, so treat all three as one deliverable.

## How to work (follow in order)

1. **Pick the stack.** Default to Jetpack Compose + Material 3. Use XML only if the user's project is XML or they ask for it. If unclear, infer from any code they pasted; do not ask.
2. **Lay down tokens first** (colors, spacing, radii, type, motion). Every component afterwards consumes tokens, never raw hex or magic numbers. This is what keeps a large UI consistent and lets the user re-theme in one file.
3. **Build the shared primitives** (`glassCard`, `neonGlow`, `bouncyClick`, `CosmicBackground`). The screens are then short and readable.
4. **Compose the screen** top to bottom using the layout blueprint below.
5. **Run the quality gate** at the end of this file and fix what fails before replying.

Recommended file layout:

```
ui/theme/      Color.kt  Type.kt  Theme.kt  Dimens.kt
ui/core/       Glass.kt  Glow.kt  Motion.kt  CosmicBackground.kt
ui/components/ SearchPill.kt  GlanceCards.kt  QuickActions.kt  DiscoverCard.kt
ui/home/       HomeScreen.kt  HomeViewModel.kt
```

---

## 1. Design philosophy (why the rules exist)

- **Depth over flatness.** Flat solid boxes read as "default template". Depth comes from layering: dark canvas, translucent glass surface, bright hairline border, soft glow. Each layer must be visible but quiet.
- **One accent per context.** Cyan is the primary signal (interactive, live data). Magenta/violet is for AI, premium, and celebration. Using all accents everywhere makes the UI noisy and destroys hierarchy.
- **Light comes from the top-left.** Border gradients brighten on the top-left edge and fade toward the bottom-right. Consistent light direction is the cheapest way to make glass look real.
- **Motion explains, it does not decorate.** Every animation must communicate something: a press was received, a new item arrived, content is loading. If it communicates nothing, delete it.
- **Be honest about glass.** Android has no cheap backdrop blur of arbitrary content behind a view. Fake frosted glass with translucent gradient + hairline border + optional soft noise. Use `Modifier.blur` only on your own decorative layers (API 31+), never on text containers, and always provide a non-blur fallback.

## 2. Design tokens

### Color (`Color.kt`)

```kotlin
object Cosmos {
    // Canvas
    val Void      = Color(0xFF05070E)
    val Deep      = Color(0xFF070913)
    val Midnight  = Color(0xFF0C1024)
    // Surfaces
    val Glass     = Color(0xFF131936)   // use at 78-92% alpha
    val GlassEdge = Color(0xFF2A3568)
    // Accents
    val Cyan      = Color(0xFF00F0FF)
    val Violet    = Color(0xFF8B5CF6)
    val Magenta   = Color(0xFFE024C3)
    val Amber     = Color(0xFFFFB84D)   // warnings, weather sun, bookmarks
    val Mint      = Color(0xFF34E5A0)   // success, positive deltas
    // Text
    val TextHigh  = Color(0xFFFFFFFF)   // headings
    val TextMid   = Color(0xFFE2E8F0)   // body
    val TextLow   = Color(0xFF94A3B8)   // metadata (>= 6:1 on Glass, passes AA)
}
```

Never put `TextLow` on a Cyan or Magenta fill. Use `Void` text on Cyan fills (contrast above 12:1).

### Spacing, radius, elevation (`Dimens.kt`)

| Token | Value | Use |
|---|---|---|
| `space1..7` | 4, 8, 12, 16, 20, 24, 32 dp | Everything sits on a 4dp grid |
| `screenPadding` | 20 dp | Horizontal screen margin |
| `cardGap` | 14 dp | Vertical gap between feed cards |
| `radiusSm / Md / Lg / Pill` | 12 / 18 / 24 / 28 dp | Chips, cards, hero cards, search pill |
| `touchMin` | 48 dp | Minimum interactive size |

Elevation is expressed by **tone, not shadow**: surface0 = canvas, surface1 = glass at 78%, surface2 = glass at 92% with brighter border, surface3 (sheets, dialogs) = glass at 96% plus scrim. Colored glow is the only "shadow" allowed, and only on interactive or live elements.

### Typography (`Type.kt`)

Bundle fonts in `res/font` (more reliable offline than downloadable fonts). Suggested pairing: **Space Grotesk** for display and headings, **Inter** for body and labels.

| Role | Size / Line | Weight | Tracking | Color |
|---|---|---|---|---|
| Display | 34 / 40 sp | Bold | -0.5 sp | TextHigh |
| Headline | 24 / 30 sp | SemiBold | -0.25 sp | TextHigh |
| Title | 18 / 24 sp | SemiBold | 0 | TextHigh |
| Body | 15 / 22 sp | Regular | 0.1 sp | TextMid |
| Label (pills, caps) | 12 / 16 sp | Medium | 0.8 sp | TextLow or accent |

Always use `sp` for text so system font scaling works. Never clip text to fixed-height containers; use `heightIn(min = ...)`.

### Theme wiring (`Theme.kt`)

This look is dark-first and brand-driven, so do not enable dynamic color by default (it would replace the palette). Force dark and keep system bar icons light.

```kotlin
private val CosmicScheme = darkColorScheme(
    primary = Cosmos.Cyan, onPrimary = Cosmos.Void,
    secondary = Cosmos.Violet, tertiary = Cosmos.Magenta,
    background = Cosmos.Deep, onBackground = Cosmos.TextMid,
    surface = Cosmos.Glass, onSurface = Cosmos.TextMid,
    outline = Cosmos.GlassEdge, error = Color(0xFFFF5C7A)
)

@Composable
fun CosmicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CosmicScheme, typography = CosmicTypography, content = content)
}
```

In `MainActivity.onCreate`, call `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))` before `setContent`.

---

## 3. Core primitives (write these once)

### Glass surface

```kotlin
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(24.dp),
    accent: Color = Cosmos.Cyan,
    strength: Float = 0.85f,
): Modifier = this
    .clip(shape)
    .background(Cosmos.Glass.copy(alpha = strength))
    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.14f), Color.Transparent)))
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.50f), Cosmos.GlassEdge, Color.Transparent)),
        shape = shape,
    )
```

The 14% accent wash in the top-left plus a border that fades out is what sells the "light hitting glass" effect.

### Neon glow

```kotlin
fun Modifier.neonGlow(
    color: Color = Cosmos.Cyan,
    radius: Dp = 16.dp,
    corner: Dp = 24.dp,
    alpha: Float = 0.30f,
): Modifier = drawBehind {
    drawIntoCanvas { canvas ->
        val paint = Paint().also {
            it.asFrameworkPaint().apply {
                isAntiAlias = true
                this.color = android.graphics.Color.TRANSPARENT
                setShadowLayer(radius.toPx(), 0f, 0f, color.copy(alpha = alpha).toArgb())
            }
        }
        canvas.drawRoundRect(0f, 0f, size.width, size.height, corner.toPx(), corner.toPx(), paint)
    }
}
```

Glow needs room to render. Give the parent at least `radius` of padding, and avoid `clipToPadding`/`clip` on ancestors. Keep alpha at 0.18 to 0.35; stronger glow looks like a cheap neon sign. Apply `neonGlow` **before** `glassCard` in the modifier chain so the glow sits behind the clipped card.

### Press feedback

```kotlin
@Composable
fun Modifier.bouncyClick(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "pressScale",
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }   // no recomposition while animating
        .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
}
```

Use `graphicsLayer` for all transform/alpha animation: it runs in the draw phase and avoids recomposing the subtree 60 times a second.

### Cosmic background

```kotlin
@Composable
fun CosmicBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cosmos.Deep, Cosmos.Midnight, Cosmos.Void)))
            .drawBehind {                       // nebula blooms
                drawCircle(
                    Brush.radialGradient(listOf(Cosmos.Violet.copy(0.20f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.08f), radius = size.width * 0.7f),
                    radius = size.width * 0.7f, center = Offset(size.width * 0.9f, size.height * 0.08f))
                drawCircle(
                    Brush.radialGradient(listOf(Cosmos.Cyan.copy(0.10f), Color.Transparent),
                        center = Offset(size.width * 0.05f, size.height * 0.75f), radius = size.width * 0.6f),
                    radius = size.width * 0.6f, center = Offset(size.width * 0.05f, size.height * 0.75f))
            }
    ) {
        StarField()
        content()
    }
}

private data class Star(val x: Float, val y: Float, val r: Float, val phase: Float)

@Composable
fun StarField(count: Int = 90) {
    val reduce = rememberReduceMotion()
    val stars = remember { val rnd = Random(42); List(count) { Star(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat() * 1.2f + 0.4f, rnd.nextFloat()) } }
    val t by rememberInfiniteTransition(label = "twinkle")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Reverse), label = "t")
    Canvas(Modifier.fillMaxSize()) {
        stars.forEach { s ->
            val a = if (reduce) 0.6f else 0.25f + 0.75f * abs(sin((t + s.phase) * Math.PI.toFloat()))
            drawCircle(Color.White.copy(alpha = a * 0.8f), s.r.dp.toPx(), Offset(s.x * size.width, s.y * size.height))
        }
    }
}
```

Seed the random generator so stars do not jump on recomposition. Reading `t` inside the `Canvas` lambda keeps the twinkle in the draw phase only.

### Respect reduced motion

```kotlin
@Composable
fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
```

When true: skip infinite loops, parallax, and staggers; keep simple fades.

### Staggered entrance and shimmer

```kotlin
@Composable
fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(index * 60L); visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400)) + slideInVertically(tween(450, easing = FastOutSlowInEasing)) { it / 6 },
    ) { content() }
}

fun Modifier.shimmer(): Modifier = composed {
    val x by rememberInfiniteTransition(label = "shimmer")
        .animateFloat(-1f, 2f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "x")
    drawBehind {
        val w = size.width
        drawRect(Brush.linearGradient(
            listOf(Cosmos.Glass, Cosmos.GlassEdge.copy(0.6f), Cosmos.Glass),
            start = Offset(w * x, 0f), end = Offset(w * x + w * 0.6f, size.height)))
    }
}
```

Use skeleton placeholders with `shimmer()` that match final card dimensions, so content never shifts layout when it loads.

### Motion spec

| Interaction | Spec |
|---|---|
| Press | spring, damping 0.5 (medium bouncy), scale 0.96 |
| Enter | 400 to 450 ms, `FastOutSlowInEasing`, 16 dp rise, 60 ms stagger (cap at 8 items) |
| Exit | 200 ms, linear-out-slow-in, no bounce |
| Shared element / expand | `SharedTransitionLayout` with spring, not tween |
| Ambient (float, twinkle) | 3 to 6 s, ease-in-out, pause when off-screen |

Add haptics on meaningful confirmations only (toggle, bookmark): `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.LongPress)`.

---

## 4. Screen blueprint (Home)

Vertical order, top to bottom. Wrap each block in `StaggerIn(index)`.

### 4.1 Hero

- Branded emblem + animated Lottie mascot (astronaut cat or hologram), 96 to 120 dp, looping, paused when the screen is not resumed.
- Time-aware greeting (Display style) with a muted subtitle (Body, `TextLow`).

```kotlin
fun greeting(hour: Int = LocalTime.now().hour) = when (hour) {
    in 5..11  -> "Good morning, Commander"
    in 12..16 -> "Good afternoon, Commander"
    in 17..21 -> "Good evening, Commander"
    else      -> "Night watch, Commander"
}

@Composable
fun Mascot(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.astro_cat))
    LottieAnimation(composition, iterations = LottieConstants.IterateForever, modifier = modifier.size(112.dp))
}
```

`java.time` needs minSdk 26 or core library desugaring. Provide a static first-frame fallback in case the composition fails to load.

### 4.2 Floating search pill

56 dp tall, 28 dp corners, full width, gradient hairline border (cyan to violet to magenta), soft cyan glow at 22% alpha. Left: search icon. Right: voice mic and AI rocket, each a real 48 dp target.

```kotlin
@Composable
fun CosmicSearchPill(onSearch: () -> Unit, onVoice: () -> Unit, onAi: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier
            .fillMaxWidth().height(56.dp)
            .neonGlow(Cosmos.Cyan, radius = 18.dp, corner = 28.dp, alpha = 0.22f)
            .clip(shape)
            .background(Cosmos.Glass.copy(alpha = 0.92f))
            .border(1.dp, Brush.horizontalGradient(listOf(Cosmos.Cyan, Cosmos.Violet, Cosmos.Magenta)), shape)
            .clickable(role = Role.Button, onClickLabel = "Open search", onClick = onSearch)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_search), null, tint = Cosmos.TextLow,
            modifier = Modifier.padding(start = 14.dp).size(22.dp))
        Text("Search the cosmos…", color = Cosmos.TextLow, style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton(onVoice) { Icon(painterResource(R.drawable.ic_mic), "Voice search", tint = Cosmos.Cyan) }
        IconButton(onAi)    { Icon(painterResource(R.drawable.ic_rocket), "Ask AI", tint = Cosmos.Magenta) }
    }
}
```

On scroll, collapse the hero and let the pill dock under the status bar using `TopAppBarDefaults.exitUntilCollapsedScrollBehavior` or a custom `NestedScrollConnection`.

### 4.3 Glanceable row (Weather + Trending)

Two glass cards, weights 1.1 : 0.9, equal height via `IntrinsicSize.Min`. Weather: condition vector with gradient fill, large temperature (Headline), city and feels-like in muted text. Trending: 3 topics, each with a flame or sparkle accent and rank number. Weather accent is Amber/Cyan; Trending accent is Magenta.

```kotlin
Row(Modifier.height(IntrinsicSize.Min).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
    WeatherCard(Modifier.weight(1.1f).fillMaxHeight())
    TrendingCard(Modifier.weight(0.9f).fillMaxHeight())
}
```

### 4.4 Quick actions

A row/grid of 4 to 5 squircle buttons (56 dp visual, 72 dp including label, 48 dp minimum touch). Each has an accent-tinted glass fill, a vector icon, a neon glow at 20% alpha, and a one-line label (Label style, no wrapping beyond two lines). Use `bouncyClick`.

### 4.5 Discover feed

Use `LazyColumn` with stable `key = { it.id }` and `contentType`. Never put a feed inside a scrollable parent.

```kotlin
@Composable
fun DiscoverCard(story: Story, onOpen: () -> Unit, onBookmark: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().glassCard(shape).bouncyClick(onOpen)) {
        Box {
            AsyncImage(
                model = story.imageUrl, contentDescription = null,   // decorative; headline carries the meaning
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                listOf(Color.Transparent, Cosmos.Void.copy(0.85f)), startY = 120f)))   // scrim for legibility
            CategoryPill(story.category, Modifier.align(Alignment.TopStart).padding(12.dp))
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(story.title, style = MaterialTheme.typography.titleMedium, color = Cosmos.TextHigh, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${story.source} · ${story.timeAgo}", color = Cosmos.TextLow, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                BookmarkButton(story.saved, onBookmark)
            }
        }
    }
}
```

Bookmark toggle: animate the icon with a spring scale-pop (1.0 → 1.25 → 1.0) and fire a haptic. Category pill: Label style, accent text on 16% accent fill, 1 dp accent border at 40%, 8 dp vertical / 12 dp horizontal padding. Images load through Coil with `crossfade(true)`, a shimmer placeholder, and size hints so decoding stays small.

---

## 5. Adaptive and platform behavior

- **Edge-to-edge always.** Draw behind system bars and apply `WindowInsets.safeDrawing` (or `statusBarsPadding()` / `navigationBarsPadding()`) to content. Check gesture-navigation bottom insets so the last feed item is never hidden.
- **Window size classes.** Compact: single column. Medium: 2-column feed grid (`LazyVerticalStaggeredGrid`). Expanded / foldable: navigation rail + list-detail pane. Never stretch a phone layout to a tablet.
- **Max content width** of 640 dp for text-heavy columns on large screens.
- **Predictive back** and shared-element transitions for feed-to-detail.
- **Orientation and process death:** hoist state to a `ViewModel`, use `rememberSaveable` for scroll and input state.
- **Splash:** use the `androidx.core:core-splashscreen` API with the void background and the emblem so cold start flows into the cosmic canvas without a white flash.
- **Home-screen widgets:** use Glance; widgets cannot do blur or glow, so use solid `Glass` with a 1 dp border and rounded corners via `GlanceModifier.cornerRadius`.

## 6. Performance rules (premium means smooth)

- Animate with `graphicsLayer`, `drawBehind`, or `Animatable` read in the draw phase. Do not drive `Modifier.size/padding` from per-frame animation.
- Cap simultaneous infinite animations at 3 on screen. Pause Lottie when the lifecycle is below `RESUMED`.
- Heavy `shadowLayer` glow on 20+ list items janks on mid-range devices. Glow only hero, search pill, quick actions, and the pressed/focused card. Feed cards use the gradient border only.
- `LazyColumn`: always supply `key` and `contentType`; use `remember` and `derivedStateOf` for computed values; keep UI models `@Immutable` or `@Stable`; pass lambdas that reference stable state.
- Provide a **Baseline Profile** and verify with Macrobenchmark (target: no frame over 16 ms during feed scroll on a mid-range device).
- Prefer vector drawables for icons. Rasterized images only for photos; WebP/AVIF, sized to display size.
- On low-end devices (`ActivityManager.isLowRamDevice`), disable the star twinkle and glow radius above 12 dp.

## 7. Accessibility (non-negotiable)

- Touch targets at least **48 × 48 dp**, with at least 8 dp between adjacent targets.
- Text contrast at least 4.5:1 (3:1 for 18 sp+ or bold 14 sp+). Verify muted text on glass over bright nebula regions, not just on the base color.
- Every icon button has a meaningful `contentDescription`; purely decorative images get `null`. Merge related semantics (`Modifier.semantics(mergeDescendants = true)`) so a story card reads as one TalkBack item: "Title, category, source, time" with a custom action "Bookmark".
- Never rely on color alone (use icon + label for state). Focus rings must be visible for keyboard / D-pad users.
- Support font scale up to 200% and display size changes without clipping or overlap.
- Honor `ANIMATOR_DURATION_SCALE = 0` (reduce motion), and avoid flashing content more than 3 times per second.
- Test every screen once with TalkBack on and once at largest font size.

## 8. XML equivalent (only when the project is View-based)

**colors.xml**: mirror `Cosmos` exactly (`cosmos_void`, `cosmos_cyan`, ...). Use 8-digit `#AARRGGBB` for alpha (85% = `D9`, 92% = `EB`).

**Gradient-border pill** (XML strokes cannot be gradients, so stack two shapes):

```xml
<!-- bg_search_pill.xml -->
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape>
            <gradient android:angle="0" android:startColor="#00F0FF"
                      android:centerColor="#8B5CF6" android:endColor="#E024C3"/>
            <corners android:radius="28dp"/>
        </shape>
    </item>
    <item android:left="1dp" android:top="1dp" android:right="1dp" android:bottom="1dp">
        <shape>
            <solid android:color="#EB131936"/>
            <corners android:radius="27dp"/>
        </shape>
    </item>
</layer-list>
```

**Glass card**: `MaterialCardView` with `cardBackgroundColor="#D9131936"`, `strokeColor="#2A3568"`, `strokeWidth="1dp"`, `cardCornerRadius="24dp"`, `cardElevation="0dp"`. Colored glow on API 28+: set `android:elevation="12dp"` with `android:outlineSpotShadowColor` and `android:outlineAmbientShadowColor` to the accent color at about 40% alpha.

**Lists:** use `RecyclerView` with `ListAdapter` + `DiffUtil` for the feed. Do **not** nest a `RecyclerView` inside a `NestedScrollView` (it disables recycling and tanks performance). Put hero, search, glance, and quick actions in the adapter as header view types, or use `CoordinatorLayout` + `AppBarLayout` with collapsing behavior. Use `NestedScrollView` with `overScrollMode="never"` only for short, non-list screens.

**Animation:** `MotionLayout` for hero collapse, `SpringAnimation` (androidx.dynamicanimation) for press bounce, `ViewPropertyAnimator` with `withLayer()` for entrances.

**Insets:** `WindowCompat.setDecorFitsSystemWindows(window, false)` + `ViewCompat.setOnApplyWindowInsetsListener`.

---

## 9. Anti-patterns (reject on sight)

- Emoji used as icons, or low-quality PNG icons. Use precise vector drawables (Material Symbols or custom SVG converted) in a consistent 24 dp grid and stroke weight.
- Pure `#000000` backgrounds with pure `#FFFFFF` body text (harsh, causes halation). Use the canvas and `TextMid` tones.
- Glow on everything, rainbow gradients on text, more than two accent hues in one card.
- Fixed `dp` heights on text containers; hardcoded hex or dp inside screens; duplicated card styling instead of `glassCard`.
- Linear tween on press feedback (feels dead); spring it.
- Animations that block interaction or run when the screen is not visible.
- Layout shift when images or data arrive.
- Text over images without a scrim.

## 10. Quality gate (verify before replying)

- [ ] All colors, spacing, radii, and type come from tokens; no stray hex or magic numbers in screens
- [ ] Every interactive element is at least 48 × 48 dp with a `contentDescription` or label
- [ ] Text contrast meets AA over the busiest background region
- [ ] Glass, border gradient, and glow are applied consistently with light from the top-left
- [ ] Press feedback is spring-based; entrances are staggered and capped; reduced-motion is honored
- [ ] Feed uses `LazyColumn` (or `RecyclerView`) with stable keys; no nested scroll of same direction
- [ ] Edge-to-edge insets are correct on gesture and 3-button navigation
- [ ] Layout holds at compact, medium, and expanded widths and at 200% font scale
- [ ] Loading, empty, and error states exist and match the visual language
- [ ] Imports and dependencies are listed (Compose BOM, Material 3, Coil, Lottie-Compose, WindowSizeClass, SplashScreen) using the latest stable versions

When delivering code, give complete, compilable files in the layout above, list the dependencies, and mention any asset the user must supply (Lottie JSON, vector icons, fonts) with exact resource names used in the code.