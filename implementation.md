# Null Launcher — Architecture & Implementation Guide (`implementation.md`)

> **Target Platform:** Android 12+ (`minSdk = 31`, `targetSdk = 35`, `compileSdk = 36`)  
> **Package ID:** `com.nullos.launcher`  
> **Language & UI:** Kotlin `2.1.20` · Jetpack Compose (BOM `2025.05.00`) · Material 3  

---

## 1. Engineering Approach & Core Principles

1. **System-Native, Zero Hacks:** Null Launcher registers cleanly as a standard Android Home app (`CATEGORY_HOME`, `CATEGORY_DEFAULT`, `ROLE_HOME`), renders directly over the user's own static or live system wallpaper (`FLAG_SHOW_WALLPAPER`), and leaves the device's native Lock Screen & biometric Keyguard untouched (adding only a lightweight `ACTION_USER_PRESENT` ripple entrance animation when entering Home).
2. **120Hz Frame Discipline:** Hot interaction paths — specifically the **Gaussian Wave Alphabet Scrubber**, **Unlock Ripple Canvas**, and **Control Center vertical sliders** — avoid Compose recomposition per pointer event by running transforms strictly in `Modifier.graphicsLayer {}` and Compose `Canvas` draw scopes.
3. **Just-In-Time Permissions:** Zero Day-0 permission walls. Null Launcher works immediately after selecting Default Home and choosing favorites; optional permissions (`Notification Access`, `Weather Location`, `Media Session`, `Modify System Settings`) are requested cleanly through a single flush Bottom Card Sheet only when the user first engages those features.
4. **Offline-First & Deterministic Caching:** Installed app metadata, pinned favorites (max 8), hidden apps, and launch counts live in Room (`NullDatabase`); user preferences live in Jetpack DataStore; real app icons are rendered off the main thread into an in-memory `LruCache<ComponentKey, ImageBitmap>` and tinted monochrome on the GPU.

---

## 2. Tech Stack

| Layer | Technology | Version | Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Kotlin | `2.1.20` | Coroutines, StateFlow, Compose Compiler plugin |
| **Build System** | Gradle + AGP + Version Catalog | Gradle `8.11.1`, AGP `8.9.1` | Multi-module builds on OpenJDK 17 |
| **UI Toolkit** | Jetpack Compose + Material 3 | BOM `2025.05.00` | Declarative UI, `HorizontalPager`, `ModalBottomSheet`, `Canvas`, spring physics |
| **DI** | Dagger Hilt (KSP) | `2.56.1` | Constructor injection across Activity, ViewModels, and Services |
| **Persistence** | Room (KSP) + DataStore Preferences | Room `2.7.1`, DataStore `1.1.4` | Favorites (max 8), hidden apps, usage ranking, quote/clock/browser prefs |
| **System APIs** | `LauncherApps`, `RoleManager`, `NotificationListenerService`, `MediaSessionManager`, `AudioManager`, `CameraManager`, `WallpaperManager` | Android SDK 31–36 | Real installed apps, app shortcuts, notifications, now-playing vinyl, system controls, live wallpaper |
| **Optional Weather** | Open-Meteo REST API (`HttpURLConnection` on `Dispatchers.IO`) | Zero-key | Coarse-location monochrome icon + temperature (`☁ 30°`) |
| **Testing** | JUnit 4 + Kotlin Coroutines Test | JUnit `4.13.2` | Fast JVM verification for `WaveMath`, Alphabet Indexer, Search Ranker, and domain rules |

---

## 3. Multi-Module Project Structure

```text
null-launcher/
├── design.md                        # Canonical Figma v11 design system spec
├── implementation.md                # This engineering & architecture guide
├── settings.gradle.kts              # Multi-module registry (8 modules)
├── gradle/libs.versions.toml        # Centralized version catalog
├── core/
│   ├── domain/                      # Pure Kotlin models, WaveMath, Alphabet Indexer, Search Ranker
│   ├── designsystem/                # NullTheme, OfficialNullSigil, SplitVoidWordmark, Vinyl asset,
│   │                                # NullBottomSheet, MonochromeCircleAppIcon
│   ├── data/                        # Room DB (AppCustomizationEntity) + DataStore (NullPreferencesRepository)
│   └── system/                      # LauncherAppsBridge, AppIconCache, NullNotificationListenerService,
│                                    # MediaSessionBridge, BrowserResolver, UnlockRippleObserver,
│                                    # SystemControlBridge, WeatherRepository
├── feature/
│   ├── onboarding/                  # DefaultHomeStep, StillBreathWelcome (1.5x), PickFavorites (A-Z Max 8)
│   ├── home/                        # HomeScreen, 8 Clock Styles, 50% Real Vinyl Widget, Quote Sheet,
│   │                                # Favorites Waterfall + Hold Quick Card, Wave Scrubber, Hybrid Search,
│   │                                # Browser Picker Sheet, Notification Shade, Tall-Slider Control Center,
│   │                                # Quiet Permissions Sheet, Unlock Ripple Overlay
│   └── settings/                    # NullSettingsScreen (Favorites, Clocks, Quote, Ripple, Browser, Hidden)
└── app/                             # MainActivity (ROLE_HOME), NullLauncherApp, Manifest, Adaptive Sigil Icon
```

---

## 4. End-to-End UX State Machine

```mermaid
stateDiagram-v2
    [*] --> DefaultHomePrompt : First Install (Not ROLE_HOME)
    DefaultHomePrompt --> StillBreathWelcome : Set Null as Default Home
    StillBreathWelcome --> PickFavoritesAZ : 2.4s Still Breath (1.5x) / Tap Continue
    PickFavoritesAZ --> HomeIdle : Enter Null (up to 8) / Skip

    HomeIdle --> EditQuoteSheet : Tap "Edit your quote here"
    HomeIdle --> ClockStylesSheet : Hold Clock (8 Styles)
    HomeIdle --> VinylWidget : Swipe Top Widget (Dot 2)
    HomeIdle --> WaveScrubber : Touch/Drag Right Edge A-Z
    HomeIdle --> ActiveSearch : Tap Bottom Search Bar
    ActiveSearch --> BrowserPickerSheet : Tap "Web ↵" (First Time)
    HomeIdle --> HoldAppQuickCard : Long-Press Favorite Row
    HomeIdle --> NotificationShade : Swipe Down Left
    NotificationShade --> NotificationsCleared : Tap "Clear all"
    HomeIdle --> ControlCenter : Swipe Down Right
    NotificationShade --> QuietPermissionsSheet : First-Time Feature Prompt
    HomeIdle --> NullSettings : Hold Empty Wallpaper / Search "Null"
    NativeLockScreen --> UnlockRippleOverlay : ACTION_USER_PRESENT
    UnlockRippleOverlay --> HomeIdle : 420ms Concentric Ripple
```

---

## 5. Key Technical Mechanics

### 5.1 Live User Wallpaper & Contrast Safety
- `MainActivity` applies `@style/Theme.NullLauncher` with `android:windowShowWallpaper="true"`, `android:windowBackground="@android:color/transparent"`, and `enableEdgeToEdge()`.
- The root Compose surface sits transparently over the live system wallpaper with a gentle cool-obsidian readability scrim (`#0B0F13` @ `0.38f` idle, `0.68f` during search/shades).

### 5.2 Real Circular Monochrome App Icons
- `AppIconCache` extracts each `LauncherActivityInfo.getBadgedIcon(0)` on `Dispatchers.Default`, draws it into a `128×128` ARGB `Bitmap`, and stores it in an `LruCache`.
- `MonochromeCircleAppIcon` renders the real `ImageBitmap` clipped to `CircleShape` with:
  ```kotlin
  val monochromeFilter = ColorFilter.colorMatrix(
      ColorMatrix().apply { setToSaturation(0f) }
  )
  ```
  plus a `1.dp` `Color.White.copy(alpha = 0.22f)` rim stroke — keeping Facebook, Instagram, TikTok, Chrome, Camera, Phone, Messages, and every other installed app instantly recognizable while unified in pure black & white.

### 5.3 120Hz Gaussian Wave Scrubber (`WaveMath`)
Given pointer `touchY` and cached letter center `itemCenterY`:
```kotlin
val d = abs(touchY - itemCenterY)
val influence = exp(-(d * d) / (2f * sigmaPx * sigmaPx)) * engagement
val translationX = -maxShiftPx * influence
val scale = 1f + (maxScale - 1f) * influence
```
Executed exclusively inside `Modifier.graphicsLayer {}` so dragging across `A–Z` produces zero layout passes and emits `HapticFeedbackConstants.CLOCK_TICK` strictly when the active letter index changes.

### 5.4 Hybrid App + Web Search & First-Time Browser Picker
- Typing in the full-width bottom Search Bar filters local apps in real time via `SearchAppsUseCase`.
- Submitting a web query (`Web ↵`) checks `NullPreferences.defaultBrowserPackage`:
  - If unset, opens the flush `BrowserPickerBottomSheet` listing all installed browsers queried via `PackageManager.queryIntentActivities(Intent(ACTION_VIEW, Uri.parse("https://example.com")))` with **`Just once`** and **`Always`** actions.
  - Once set (`Always`), launches `https://www.google.com/search?q=<encoded>` directly into the chosen browser package (changeable anytime in Null Settings).

### 5.5 Control Center Hardware Bridge (3-Tier Strategy)
- **Tier 1 (Direct Native SDK):** Media Volume & Ringer Mode (`AudioManager`), Flashlight (`CameraManager.setTorchMode`), Do Not Disturb (`NotificationManager.setInterruptionFilter`), Active Media Playback (`MediaController`), Battery level (`BatteryManager`).
- **Tier 2 (`WRITE_SETTINGS`):** System Screen Brightness (`Settings.System.SCREEN_BRIGHTNESS`) — prompts system Write Settings toggle cleanly if not yet granted.
- **Tier 3 (System Panels / Future Shizuku Adapter):** Wi-Fi, Bluetooth, Mobile Data, Cast, and Location read live state and open Android's native `Settings.Panel` / settings sheets cleanly on unrooted devices (with an isolated `SystemControlBridge` interface ready for optional Shizuku 1-tap toggles in Phase 2).

---

## 6. Build & Verification Commands

```bash
# Run all JVM unit tests (WaveMath, Alphabet Indexer, Search Ranker, Quote & Max-8 logic)
./gradlew testDebugUnitTest

# Build full debug APK (app/build/outputs/apk/debug/app-debug.apk)
./gradlew assembleDebug

# Install onto a connected Android 12+ device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
