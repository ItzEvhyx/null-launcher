# Null Launcher — Design System (`design.md`)

> **Canonical Design Reference:** [Null-launcher Figma File (v11)](https://www.figma.com/design/5ZzdVKdGPwcE0PKOM0YKs4/Null-launcher?node-id=58-470)  
> **Brand Ethos:** *"Null - Launcher, less colors and distraction for your phone."*

---

## 1. Visual Philosophy — Pure Neutral Dark Glass Monochrome

Null Launcher strips away visual noise, matte blue tints, saturated icon grids, and cluttered labels so the user's phone feels calm, focused, and legible with one thumb.

- **Zero Chromatic Accents (No Blue Tint):** Pure neutral monochrome scale from jet black (`#000000` / `#060606`) through translucent charcoal glass (`#121212` / `#1C1C1C`) to pure white (`#FFFFFF`).
- **Live User Wallpaper + Native Blur:** Null Launcher **never forces a bundled wallpaper**. It renders transparently over whatever static or live wallpaper the user sets via Android `FLAG_SHOW_WALLPAPER`, and applies a `24dp` Android 12+ `RenderEffect` blur + window background blur behind overlays so Home text never bleeds through All Apps, Search, or Control Center.
- **Single-Handed Ergonomics:** Upper third holds glanceable ambient widgets (Clock / Vinyl); lower two-thirds anchor the editorial quote, pinned favorites waterfall, right-edge Wave Scrubber, bottom Search Bar, and flush mobile Bottom Card Sheets.

---

## 2. Official Brand Identity

| Asset | Specification | Source / Usage |
| :--- | :--- | :--- |
| **App Sigil** | **Official Split-Ring Needle Sigil** — Pure flat geometric split-ring with razor-tapered vertical needle spine, fused left ring, detached right crescent, and inner concentric hairline echo arcs. | Adaptive launcher icon (`ic_launcher_foreground`), splash/welcome animation (`4` independently animated vector paths), Settings header, Default Home picker. |
| **Wordmark** | **`02 · Split-Void "Null"`** — High-contrast monochrome inkblade `"Null"` featuring surgical vertical void slits slicing `N` and `u` with fine double-line inner echoes. | Welcome animation lockup, Default Home splash, Settings brand header. |
| **Welcome Cinema** | **`08 · Still Breath Aperture` @ `1.5×` speed (`~2.4s`)** — Meditative radial breathing aperture gently resolving the Sigil, `Null` wordmark, and copy: *"Null - Launcher, less colors and distraction for your phone."* | Played once immediately after selecting Null as Default Home, and replayable anytime in Null Settings. |

---

## 3. Color Tokens (Synced with Figma `Null Primitives` & `Null Semantic`)

### 3.1 Primitives (`Obsidian Glass`)

| Token | Hex / RGBA | Usage |
| :--- | :--- | :--- |
| `obsidian/950` | `#060606` | Deepest OLED neutral black background / inverse ink |
| `obsidian/900` | `#0C0C0C` | Full-screen onboarding & settings canvas |
| `obsidian/850` | `rgba(18, 18, 18, 0.85)` | Elevated translucent dark glass cards & dropdowns |
| `obsidian/800` | `rgba(24, 24, 24, 0.72)` | Standard frosted neutral glass containers |
| `obsidian/750` | `rgba(34, 34, 34, 0.55)` | Subtle pills & inactive rows |
| `obsidian/sheet` | `rgba(17, 17, 17, 0.96)` | Flush mobile Bottom Card Sheets |
| `obsidian/matte` | `rgba(28, 28, 28, 0.80)` | Top-anchored Control Center translucent tiles |
| `obsidian/scrim` | `rgba(0, 0, 0, 0.72)` | Dimmed overlay scrim behind shades & sheets |
| `ink/100` | `#F5F5F5` | Primary text & active icons |
| `ink/72` | `#A8A8A8` | Secondary metadata, dates, quotes |
| `ink/48` | `#6E6E6E` | Tertiary captions, inactive scrubber letters |
| `ink/24` | `rgba(255, 255, 255, 0.24)` | Strong glass border / focus stroke |
| `ink/14` | `rgba(255, 255, 255, 0.14)` | Standard hairline glass border (`1.dp`) |
| `ink/08` | `rgba(255, 255, 255, 0.08)` | Subtle divider & inactive pill fill |
| `accent/active` | `#FFFFFF` | Pure white active toggles, slider fills, CTAs |
| `accent/ice` | `#D8DEE6` | Soft cool silver secondary highlight |

### 3.2 Semantic Mapping (`NullColors`)

| Semantic Token | Value | Android Compose Role |
| :--- | :--- | :--- |
| `surfaceGlass` | `obsidian/800` | Search bar, quick option cards, notification cards |
| `surfaceGlassElevated` | `obsidian/850` | Active cards, focused bottom search bar |
| `surfaceBottomSheet` | `obsidian/sheet` | All mobile bottom sheets (`ModalBottomSheet`) |
| `surfaceControlMatte` | `obsidian/matte` | Control Center capsules & connectivity circles |
| `surfaceScrim` | `obsidian/scrim` | Modal & shade backdrop scrim |
| `textPrimary` | `ink/100` | Clock, app names, sheet titles |
| `textSecondary` | `ink/72` | Date, quote, subtitles, descriptions |
| `textTertiary` | `ink/48` | Micro-labels, inactive letters, counters |
| `textInverse` | `obsidian/950` | Text/icons rendered inside pure `#FFFFFF` active pills |
| `borderGlass` | `ink/14` | `1.dp` hairline stroke on cards & sheets |
| `borderGlassStrong` | `ink/24` | Active focus & selected border |

---

## 4. Typography Scale

| Role | Typeface | Weight | Size / Line Height | Tracking | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Clock Display** | `Geist` (Sans-serif) | Light (`300`) | `68.sp` / `72.sp` | `-4%` | Tabular numerals (`tnum`) |
| **Swiss Tall Clock** | `Big Shoulders Display` | Bold (`700`) | `76.sp` / `76.sp` | `-1%` | Style `05 · Swiss Tall` & Split-Flap digits |
| **Section Title** | `Geist` | SemiBold (`600`) | `18.sp` / `24.sp` | `-1%` | Bottom sheet headers & screen titles |
| **Home App Label** | `Geist` | Medium (`500`) | `19.sp` / `24.sp` | `-0.5%` | Scaled up for effortless reading & tapping |
| **Picker App Label** | `Geist` | Medium (`500`) | `16.5.sp` / `22.sp` | `-0.5%` | Favorites A–Z checklist rows |
| **Editorial Quote** | `Tinos` / `Times New Roman` | Regular (`400`) | `18.5.sp` / `24.sp` | `0%` | Always surrounded by `“...”`, upright, 2 rows max (72 chars) |
| **Date & Weather** | `Geist` | Medium (`500`) | `14.sp` / `20.sp` | `0%` | Weather shows monochrome icon + temp only (`☁ 30°`) |
| **Micro Mono / Tags** | `JetBrains Mono` | Medium (`500`) | `10.5.sp` / `14.sp` | `+6%` | Eyebrows, counters (`6 / 8`), scrubber rail |
| **Scrubber Active** | `JetBrains Mono` | Bold (`700`) | `24.sp` / `28.sp` | `0%` | Active letter inside Gaussian wave halo |

---

## 5. Spacing, Radii & Elevation

- **Spacing Grid (`dp`):** `4`, `8`, `12`, `16`, `20`, `24`, `26` (Home favorites vertical rhythm).
- **Corner Radii:**
  - `radius/sm`: `12.dp` (input fields, quick action buttons)
  - `radius/md`: `18.dp` (notification cards, clock style tiles)
  - `radius/lg`: `24.dp` (media player card, hold-app morphed card)
  - `radius/sheet`: `28.dp` top-left & top-right, `0.dp` bottom (flush mobile Bottom Card Sheets)
  - `radius/pill`: `999.dp` (search bar, CTAs, slider capsules, circular app icons)
- **Glass Blur:** `24.dp` standard cards (`Glass Blur 24`), `40.dp` full-screen shades (`Glass Blur 40` via `FLAG_BLUR_BEHIND` on API 31+ with dim scrim fallback).

---

## 6. Core Component Specifications

### 6.1 Circular Monochrome-Masked Real App Icons
- **Rule:** Never replace user app icons with generic drawings. Load each installed app's real launcher icon via `LauncherApps`, clip it cleanly to `CircleShape`, and apply a monochrome grayscale+contrast `ColorMatrix` filter (`setToSaturation(0f)`) plus a `1.dp` `rgba(255,255,255,0.22)` rim border.
- **Sizing:**
  - **Favorites Picker (`UX-03`):** `34.dp` circle + `16.5.sp` label + `24.dp` circular checkmark toggle (`10.dp` row vertical padding, `8.dp` row spacing).
  - **Home Idle (`UX-04`, `UX-06B`, `UX-07`, `UX-12`) & Wave Scrubber (`UX-08A`):** `36.dp` circle + `19.sp` label + **`26.dp`** vertical spacing between rows.

### 6.2 Unified Flush Mobile Bottom Card Sheets
All modals (`Select Default Home`, `Edit Home Quote`, `8 Clock Styles Picker`, `Web Search Browser Picker`, `Just-In-Time Quiet Permissions`) follow one mobile bottom-sheet pattern:
- Anchored flush to the bottom screen edge (`fillMaxWidth()`, `navigationBarsPadding()`).
- Top corners `28.dp`, bottom corners `0.dp`, `#13171C` @ 98% fill, `1.dp` top glass border.
- Centered `42.dp × 4.dp` pill grab handle (`rgba(255,255,255,0.28)`).
- Slides up from bottom (`300ms` Ease-Out) and dismisses smoothly downward on scrim tap, swipe-down, or CTA completion.

### 6.3 Top Widget Stack (Clock Styles + 50%-Covered Real Vinyl)
- **Dot-only pagination indicator** below the widget (zero "swipe for..." text label).
- **Page 1 — 8 Clock Styles (long-press opens Bottom Card Sheet):**
  1. `01 · Minimal` (Geist Light `08:48` + `Thu, Dec 24 · ☁ 30°`)
  2. `02 · Split-Flap` (Dual mechanical flip tiles + `THU · DEC 24 · ☁ 30°`)
  3. `03 · Dot Matrix` (Glowing 5×7 LED pixel matrix + date/weather)
  4. `04 · Editorial` (Serif word clock `"eight 48"` + Thursday/Dec 24/weather)
  5. `05 · Swiss Tall` (Ultra-condensed `Big Shoulders Display` + tabular calendar/weather)
  6. `06 · Radial Dial` (Minimal tick ring + centered digital time/date/weather)
  7. `07 · Serif Stack` (Stacked hours/minutes in serif + vertical calendar/weather)
  8. `08 · Week Strip` (Inline `M T W [T] F S` pill bar highlighting today + clock/weather)
- **Page 2 — Real Vinyl & Live Lyrics:**
  - `120.dp × 120.dp` circular glossy black grooved vinyl record positioned so the `46.dp × 120.dp` cropped album sleeve covers **exact left 50%** of the disc (leaving the exact right semicircle + white center label/spindle hole exposed), paired with right-side `Tinos` lyrics / track metadata.

### 6.4 Top-Anchored Compact Control Center
- Starts directly below the segmented `Notifications | Control Center` switcher:
  - **Top-Left:** Two **full-height `84.dp × 180.dp` matte capsules** housing **`156.dp` tall vertical rising liquid-white fill sliders** for **Brightness (`☀`)** and **Media Volume (`♪`)**.
  - **Top-Right:** `2×2` `84.dp` matte circular toggles (`Wi-Fi`, `Bluetooth`, `Battery Saver`, `Flashlight`) — pure white `#FFFFFF` = ON, matte charcoal `#222529` = OFF.
  - **Mid-Left:** `Focus Mode` pill (`180.dp × 68.dp`) above two `84.dp` circular toggles for **Moon (Do Not Disturb)** and **Volume (Sound Mode)**.
  - **Mid-Right:** `180.dp × 164.dp` rounded `2×2` utility folder (`Mobile Data`, `Cast`, `Null Settings ⚙`, `Location`).
  - **Bottom:** Compact monochrome media player card with progress track & prev/play/next controls.

### 6.5 Motion Signature
- **Welcome Animation:** `08 · Still Breath Aperture` @ `1.5×` speed (`~2.4s`) — smooth radial breathing glow gently resolving Sigil, `Null` wordmark, and copy.
- **Unlock Ripple Entrance:** `420ms` ease-out monochrome shockwave of 4 concentric circles radiating outward from the bottom fingerprint/unlock origin (`y = 80%`) on `ACTION_USER_PRESENT`, lifting Clock, Quote, and Favorites with subtle staggered translation (`16.dp → 0.dp`).
- **Wave Scrubber:** Pure GPU `Modifier.graphicsLayer` Gaussian curve (`σ = 72.dp`, max leftward displacement `62.dp`, active scale `1.8×`) with discrete `CLOCK_TICK` haptics on letter changes.
