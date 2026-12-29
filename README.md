# Atharva Launcher

A personal, minimal, time-saver Android launcher — built by Atharva, for Atharva's Samsung Galaxy A15.

**Kotlin + Jetpack Compose.** Dark premium theme (near-black glass, violet→cyan accent), clock-first home screen, swipe-up app drawer with instant search, favorites grid + dock, gestures, and accent themes. No ads, no tracking, no backend.

## Features (v1)

- **Home screen:** large live clock (optional seconds), date, greeting, search pill, favorites grid (3–6 columns), optional dock bar
- **App drawer:** swipe up (or tap All apps) — every launchable app, async-loaded, with live search. Long-press any app for: favorite toggle, App info, hide/unhide
- **Gestures:** swipe up = drawer, swipe down = notifications (best-effort on Samsung One UI), double-tap = lock screen (needs Device Admin grant; safe no-op otherwise)
- **Personalization:** 6 accent colors, grid columns (3–6), icon size (80–130%), dock on/off, clock seconds on/off — all persisted locally
- **Hidden apps:** hide junk from the drawer, unhide in Settings
- **Smart seeding:** first run pre-pins sensible favorites (Settings, Messages, Chrome, YouTube, WhatsApp, Gmail, Camera, Photos)
- **Sets itself as Home:** registered with `CATEGORY_HOME` + `singleTask`, requestable via RoleManager / default-apps settings

## Install (on your phone)

1. Download `atharva-launcher-debug.apk` from the [latest release](https://github.com/Atharva2565-glitch/atharva-launcher/releases) (or build below)
2. Open it → **Install** → allow "install unknown apps" for your file manager/Downloads if prompted
3. Open **Atharva Launcher** → tap **Settings → Use as default Home app** → choose Atharva Launcher
4. Press **Home** — you're in. Long-press an app anywhere to favorite/hide it.

> Safety: One UI Launcher stays installed. To switch back anytime: Settings → Apps → Default apps → Home app → One UI Home.

## Build from source

Requires JDK 17+ and Android SDK 34.

```bash
git clone https://github.com/Atharva2565-glitch/atharva-launcher.git
cd atharva-launcher
# create local.properties with sdk.dir=/path/to/android-sdk
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Project structure

```
app/src/main/java/com/atharva/launcher/
├── MainActivity.kt          # root: Home / Drawer / Settings routing, first-run seeding
└── data/
    ├── AppRepository.kt     # PackageManager app loading, icons, launch intents
    ├── PreferencesManager.kt# favorites/hidden/theme settings (SharedPreferences + Flow)
    └── LauncherActions.kt   # notifications expand, HOME role, device-admin lock
└── ui/
    ├── AppIcon.kt           # icon bitmap rendering + fallback monogram
    ├── home/HomeScreen.kt   # clock, search pill, favorites grid, dock, gestures, long-press menu
    ├── drawer/DrawerScreen.kt
    ├── settings/SettingsScreen.kt
    └── theme/Theme.kt       # Material3 dark scheme + accent theming
```

## Notes

- **minSdk 26, targetSdk 34** — runs on the Galaxy A15 (Android 14/15/16) and virtually any modern phone.
- Real third-party home-screen widgets (`AppWidgetHost`) are planned for v2 — v1 ships built-in clock/search instead so it stays fast and crash-proof.

## Author

**Atharva Suryawanshi** — BCA student & developer
Portfolio: https://atharva2565-glitch.github.io/code-with-atharva-portfolio/

## License

MIT — see [LICENSE](LICENSE).
