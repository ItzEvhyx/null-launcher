# Null Launcher

> **Null - Launcher, less colors and distraction for your phone.**

A minimal, pure-monochrome Android launcher built in **Kotlin** and **Jetpack Compose** — inspired by Niagara Launcher's one-handed waterfall and concave Gaussian Wave Scrubber, designed around cool-obsidian glass, real circular monochrome-masked app icons, 8 clock styles, a 50%-covered vinyl lyrics widget, flush mobile bottom card sheets, and a calm Unlock Ripple entrance over your own system wallpaper.

## Documentation
- **[design.md](design.md)** — Complete visual design system, color/type tokens, brand identity (`Official Split-Ring Sigil` + `02 · Split-Void "Null"`), and component specifications synced to Figma.
- **[implementation.md](implementation.md)** — Multi-module Kotlin + Compose architecture, Android platform bridges, 120Hz Wave Scrubber math, and build instructions.

## Quick Start
Requires **OpenJDK 17+** and **Android SDK 36** (`minSdk = 31`, Android 12+).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build installable Debug APK
./gradlew assembleDebug

# Install on connected Android device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
