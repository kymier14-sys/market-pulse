# Market Pulse

A native Android home app (launcher) whose leftmost page is a market command center for crypto, forex, NAS100 and US30.

- **Home page (page 1):** clock, a Command Center entry card, and your installed apps. Market Pulse is the default home app.
- **Command Center (swipe right):** 3× ADR radar over 40 instruments, last week and last month key levels, and market press releases.

## Signal rule

A pair shows a **SIGNAL** when both are true:

1. Current-session high–low range is at least 3.0× its 14-day average daily range (ADR).
2. Latest price is within 0.25× ADR of last week's or last month's high or low.

- Last week = previous Monday–Sunday UTC.
- Last month = previous completed calendar month UTC.

## Watchlist (40 instruments)

- 2 indices: NAS100 (price data from source symbol `USTEC`), US30
- 24 major and cross forex pairs
- 7 exotic forex pairs
- 7 crypto pairs

## Data sources

- Prices and daily bars: [biquote.io](https://biquote.io) (no API key)
- Press releases: [pressreleasefeed.org](https://pressreleasefeed.org) (no API key; finance releases from listed companies in English, legal notices filtered out)

Data may be delayed. Not financial advice.

## Install

Download `dist/market-pulse-1.0-release.apk` (Android 8.0 or newer) and open it on your phone. If a debug build is installed, uninstall it first.

After install: Settings → Apps → Default apps → Home app → Market Pulse.

## Project layout

```
app/                         Android app (Kotlin + Jetpack Compose)
  src/main/java/...          UI, view model, data clients, scan logic
  src/test/java/...          11 unit tests for the scan rules
  src/main/res/              App icon, theme, strings
docs/superpowers/specs/      Design document
preview/                     Browser mockups of the UI (index.html) and screenshots
dist/                        Built APKs (release and debug)
keystore/                    Signing keys (not in version control)
```

## Build

Needs JDK 17 and the Android SDK (compile/target SDK 35).

```
./gradlew --no-daemon testDebugUnitTest assembleDebug
./gradlew --no-daemon assembleRelease
```

The release build is signed with the key in `keystore/marketpulse-release.jks`. Its passwords are read from `keystore/keystore.properties`. Both files are excluded from git. Keep a safe backup of both: updates need the same key.

## Screen previews

Open `preview/index.html` in a browser for an interactive mockup built from a live scan snapshot. Real Android screenshots from an Android 15 emulator are in `preview/shots/` (`real-*.png`).

## App icon

Adaptive icon with a navy gradient, radar rings, a mint pulse line and an amber dot. It also has a monochrome layer for Android 13+ themed icons and PNG fallbacks for all densities.
