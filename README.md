# ![Null Launcher — pure monochrome Android launcher hero banner with split-ring sigil, split-void wordmark, wave scrubber curve, and obsidian smartphone preview](assets/readme/null-hero-banner.webp)

<p align="center">
  <strong>Null — less colors and distraction for your phone.</strong><br>
  A pure-monochrome, 120Hz Android launcher built with Kotlin and Jetpack Compose.
</p>

<p align="center">
  <strong>Latest stable release: v1.0.0</strong>
</p>

<p align="center">
  <a href="#about">About</a> ·
  <a href="#showcase">Showcase</a> ·
  <a href="#features">Features</a> ·
  <a href="#system-requirements">Requirements</a> ·
  <a href="#installation">Install APK</a> ·
  <a href="#permissions">Permissions</a> ·
  <a href="#build-from-source">Build</a> ·
  <a href="#privacy">Privacy</a>
</p>

---

## About

**Null Launcher** is a minimal, pure-monochrome Android home replacement engineered in **Kotlin** and **Jetpack Compose** around one-handed speed and visual calm. Inspired by Niagara Launcher's waterfall flow and concave alphabet wave scrubber, Null replaces visual noise with obsidian-and-white glass surfaces, grayscale-masked circular icons over your own system wallpaper, a swipeable top widget stack (8 clock styles, spinning vinyl lyrics, and a GitHub contributions heatmap), and unified Notification and Control shades.

![Null Launcher architecture pillars: One-Handed 120Hz Flow, Monochrome Glass Shell, and Lean & Zero Telemetry](assets/readme/null-monochrome-pillars.svg)

## Showcase

### Home screen & swipeable top widgets

<table>
  <tr>
    <td width="33%" valign="top">
      <img src="assets/readme/null-home-clock.png" alt="Null Launcher Home screen with Swiss Tall clock, date, weather, serif quote, 6 monochrome favorites, edge alphabet rail, and bottom search pill" />
      <p><strong>Clock, Quote &amp; Favorites</strong><br>Enlarged clock and live weather above your editable Times serif quote and up to 6 hold-and-drag reorderable favorites.</p>
    </td>
    <td width="33%" valign="top">
      <img src="assets/readme/null-home-vinyl.jpg" alt="Null Launcher Home screen switched to the Vinyl Music Player widget showing a 50% cropped monochrome album sleeve, grooved vinyl disc, and synced song lyrics" />
      <p><strong>Vinyl Music &amp; Synced Lyrics</strong><br>Swipe the top widget to reveal a spinning vinyl disc, monochrome cover sleeve, and live synced lyrics for active playback.</p>
    </td>
    <td width="33%" valign="top">
      <img src="assets/readme/null-home-github.jpg" alt="Null Launcher Home screen switched to the monochrome GitHub Contributions heatmap widget showing total annual contributions" />
      <p><strong>GitHub Contributions</strong><br>Dense monochrome commit heatmap with live contribution count. Tap to open GitHub or long-press to link your username.</p>
    </td>
  </tr>
</table>

### One-handed wave navigation & hybrid search

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/readme/null-wave-scrubber.png" alt="Null Launcher concave Gaussian Wave Scrubber overlay with uncontained Pinned Apps row, dashed divider, active letter A, and curved A to Z rail" />
      <p><strong>Concave Wave Scrubber &amp; Pinned Apps</strong><br>Touch or drag the right-edge A–Z rail to glide through every installed app at 120Hz, with quick uncontained Pinned Apps (Camera, Gallery, Phone, Messages) pinned right above the active letter.</p>
    </td>
    <td width="50%" valign="top">
      <img src="assets/readme/null-hybrid-search.png" alt="Null Launcher Hybrid Search overlay showing live Wikipedia summary and search suggestions routed to Chrome" />
      <p><strong>Hybrid App &amp; Web Search</strong><br>Tap the bottom search pill to filter apps instantly or search the web with live summary previews, suggestions, and a first-run default browser picker.</p>
    </td>
  </tr>
</table>

### Unified shades & clean settings

<table>
  <tr>
    <td width="33%" valign="top">
      <img src="assets/readme/null-control-center.jpg" alt="Null Launcher Control Center with standalone vertical liquid brightness and volume sliders, connectivity circles, Focus mode, daily mobile data preview, and vinyl media card" />
      <p><strong>Control Center</strong><br>Swipe down on the right half for standalone liquid brightness and volume sliders, connectivity toggles, Focus mode (keeps music playing), live daily MB usage, QR scanner, screen recorder, and vinyl media controls.</p>
    </td>
    <td width="33%" valign="top">
      <img src="assets/readme/null-notifications.jpg" alt="Null Launcher Notification Center showing active notifications, bold Silent group, inline expand chevrons, and Clear all pill" />
      <p><strong>Notification Center</strong><br>Swipe down on the left half for mirrored system alerts, inline actions and replies, rich previews, and hold-swipe force-close for any notification and its app.</p>
    </td>
    <td width="33%" valign="top">
      <img src="assets/readme/null-settings.png" alt="Null Launcher Settings screen with split-ring sigil, Split-Void Null wordmark, favorites counter, clock style picker, and monochrome switches" />
      <p><strong>Null Settings</strong><br>Customize favorites, clock styles, 12/24-hour format, GitHub handle, home quote, top-swipe override, unlock ripple, default browser, music app, and permissions.</p>
    </td>
  </tr>
</table>

## Features

- **Pure monochrome visual system** — Obsidian glass surfaces, stark white ink, and real circular grayscale-masked app icons that preserve each app's original shape over your own system wallpaper.
- **120Hz concave Wave Scrubber** — Press or slide the right-edge alphabet column to deflect letters along a Gaussian wave curve with crisp haptics and instant app filtering.
- **Uncontained Pinned Apps row** — Automatically resolves your device's Camera, Gallery/Photos, Phone, and Messages apps above the Wave Scrubber and Search overlays across Samsung, Pixel, Xiaomi, OnePlus, OPPO, Nothing, and TECNO devices.
- **Swipeable top widget stack** — Switch between **8 customizable clock styles** (with live weather and date), a **spinning vinyl & synced lyrics widget** (Spotify, YouTube Music, Apple Music, and any standard Android `MediaSession`), and a **monochrome GitHub contributions heatmap**.
- **6-app favorites waterfall** — Strict icon-only tap targets to prevent accidental launches, hold-and-drag vertical reordering directly on Home, and long-press quick shortcuts.
- **Hybrid Search with live previews** — Fuzzy local app search paired with instant web summaries, search suggestions, and a first-use default browser picker.
- **Unified Notifications & Control Center** — Smooth horizontal pager between Notifications and Controls, standalone vertical liquid brightness/volume sliders, live daily mobile data counter (in MB), built-in ML Kit QR scanner, built-in `MediaProjection` screen recorder, and **Focus Mode** that blocks distractions while keeping background music, alarms, and system audio unmuted.
- **Hold-and-swipe force-close** — Hold and slide any notification (including ongoing timers or persistent alerts) left or right to dismiss the notification and force-close its app.
- **Calm entrance & fast transitions** — Zero-delay hardware-composited app launches, clean swipe-up Home return, a **Still Breath** welcome sequence on first launch, and an optional **Unlock Ripple** on screen wake.

## System Requirements

| Requirement | Minimum / Supported | Notes |
| --- | --- | --- |
| **Android Version** | **Android 12 (API 31) or higher** | Tested up to **Android 15 / 16** (`targetSdk = 35`, `compileSdk = 36`). |
| **CPU Architecture** | **Universal** (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) | Single universal release APK works on all modern Android phones. |
| **APK Size / Storage** | **~5.1 MB download** (~20 MB installed) | R8-minified and resource-shrunk release build. |
| **Display Refresh Rate** | **60Hz · 90Hz · 120Hz LTPO** | Native touch frame-rate boost without forced hardware modesets. |
| **Google Play Services** | **Optional** | Used for the built-in ML Kit QR code scanner (falls back to Camera automatically). |
| **Shizuku** | **Optional** | Enables silent 1-tap toggles for Android-restricted radios (Wi-Fi, Mobile Data, Airplane Mode, Battery Saver, Hotspot, Location) and `am force-stop` on hold-swipe notifications. |

## Installation

Prebuilt universal release APKs are published on [GitHub Releases](https://github.com/ItzEvhyx/null-launcher/releases) — no Android Studio, SDK, or computer required.

### Download APK directly on Android (recommended)

| Package | Direct download | Details |
| --- | --- | --- |
| **Android Universal APK** (`v1.0.0`) | [**Null-Launcher-v1.0.0.apk**](https://github.com/ItzEvhyx/null-launcher/releases/latest/download/Null-Launcher-v1.0.0.apk) | Universal R8 release APK (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) for Android 12+. Signed with APK Signature Scheme v2. |
| **Checksums** | [**SHA256SUMS.txt**](https://github.com/ItzEvhyx/null-launcher/releases/latest/download/SHA256SUMS.txt) | SHA-256 hash to verify the downloaded APK before installing. |

#### Step-by-step setup on your phone

1. Download [**Null-Launcher-v1.0.0.apk**](https://github.com/ItzEvhyx/null-launcher/releases/latest/download/Null-Launcher-v1.0.0.apk) on your Android device.
2. Tap the downloaded APK in your browser or file manager. If prompted, allow **Install unknown apps** for that app and tap **Install**.
3. Open **Null** and complete the quick onboarding:
   - Set **Null** as your **Default Home app**.
   - Watch the **Still Breath** welcome intro.
   - Pick up to **6 favorite apps** for your Home screen.
4. *(Optional)* Long-press empty wallpaper space (or tap the Null sigil on the right of the search pill) to open **Null Settings → Permissions** and grant only the features you want to use (Notifications, Brightness/Auto-Rotate, Focus Mode, Weather, Daily Mobile Data, or Shizuku).

### Install via ADB (optional — with AOT speed optimization)

If your Android phone is connected over USB with USB Debugging enabled:

```bash
# Install the release APK
adb install -r Null-Launcher-v1.0.0.apk

# Optional: pre-compile with ART speed profile for instant cold/warm launches
adb shell cmd package compile -m speed -f com.nullos.launcher
```

## Permissions

Null Launcher requests permissions **only when you opt into the feature that needs them** — never on first launch.

| Permission | Used For | Required? |
| --- | --- | --- |
| `QUERY_ALL_PACKAGES` | Listing, searching, and launching installed apps as a Home launcher. | Core launcher |
| **Notification Access** | Mirroring system notifications, inline actions/replies, and media album artwork. | Optional |
| **Modify System Settings** (`WRITE_SETTINGS`) | Control Center brightness slider and Auto-Rotate toggle. | Optional |
| **Do Not Disturb Access** | 1-tap Focus Mode toggle (explicitly keeps media, alarms, and system audio active). | Optional |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | Live daily mobile data usage (in MB) in Control Center. | Optional |
| **Approximate Location** | Live local weather icon and temperature on the Home clock widget. | Optional |
| **Bluetooth / Phone State** | Direct Bluetooth scan/toggle and dual-SIM carrier labels in the Mobile Data sheet. | Optional |
| **Shizuku** *(third-party)* | Silent 1-tap toggles for Wi-Fi, Mobile Data, Airplane Mode, Battery Saver, Hotspot, Location, and OS-level `am force-stop` on hold-swipe notifications. Without Shizuku, Null uses Android's native quick-toggle panels and `killBackgroundProcesses` automatically. | Optional |

## Build from Source

Requires **OpenJDK 17+** and **Android SDK 36** (`minSdk = 31`, `targetSdk = 35`).

```bash
git clone https://github.com/ItzEvhyx/null-launcher.git
cd null-launcher

# Run unit tests
./gradlew testDebugUnitTest

# Build R8-minified & resource-shrunk Release APK
./gradlew :app:assembleRelease
```

The built APK is output to `app/build/outputs/apk/release/app-release.apk`.

## Documentation

- **[design.md](design.md)** — Design system, obsidian/white color tokens, typography scale, brand identity (`Official Split-Ring Sigil` + `02 · Split-Void "Null"`), and component specifications.
- **[implementation.md](implementation.md)** — Multi-module Kotlin + Compose architecture (`:app`, `:core:domain`, `:core:designsystem`, `:core:data`, `:core:system`, `:feature:onboarding`, `:feature:home`, `:feature:settings`) and Android platform bridge details.

## Privacy

Null Launcher is **100% local-first** with zero analytics, zero crash telemetry, zero ads, and zero account requirements.

- Favorites, custom quotes, clock style, browser/music defaults, and GitHub heatmap cache are stored strictly on-device in Room and Jetpack DataStore.
- Network requests are only made when you opt in to live weather (Open-Meteo), live lyrics lookup (LRCLIB), GitHub public contribution calendar fetching for your linked username, or live web search previews (Wikipedia / DuckDuckGo suggestions).
