# Market Pulse — Android command-center home page

Date: 2026-12-20
Status: Approved 2026-12-20

## Intent and why

The user wants the leftmost Android home-screen page to be a market command center, not a general news feed. The page scans crypto pairs, forex pairs, NAS100 and US30. It highlights pairs whose current-session range is at least 3 times their 14-day average daily range (ADR) and whose price is at last week's high or low, or at the monthly high or low. It also shows public market press releases.

The app is for one person on one Android phone. It has no login and no server of our own.

## Decisions already made by the user

- The command center must be a true leftmost home-screen page. This means a home app (launcher).
- Instruments to scan: a wider fixed list of 40 instruments (crypto pairs, forex pairs, NAS100 and US30).
- Signal rule: today's range is at least 3 times the 14-day ADR, and the pair is at last week's or the monthly high or low.
- Monthly levels: the previous completed month.
- News section: market press releases only.
- Personal articles and reports are not in version 1.
- The design was approved on 2026-12-20.

## Goals

1. After the user sets Market Pulse as the default home app, pressing Home opens a normal home page. Swiping right shows the Command Center on the left. Swiping left returns to home.
2. The Command Center shows qualifying signals, all scanned pairs, and market press releases in one place.
3. Every number can be traced: price, current-session range, 14-day ADR, range multiple, and level distances are shown. Stale or missing data is never shown as live.
4. The app refreshes on open and on pull-to-refresh, and shows saved data clearly marked when offline.
5. The phone stays usable as a phone: the home page lists all launchable apps and opens them.
6. A debug APK is built, and the scan math has passing JVM unit tests.

## Non-goals (version 1)

- No buying, selling, accounts, portfolios, alerts, or price charts.
- No personal articles or reports. The user chose to leave them out of version 1.
- No watchlist editor. The watchlist is fixed at 40 instruments in version 1.
- No real-time streaming. Refresh happens while the Command Center is visible or when the user refreshes.
- No background notifications, widgets, tablets, iOS, or web version.
- No financial advice or price forecasts. The app reports facts and flags only.

## Anti-goals

- Never show old data as live. A closed market or cached response must be labelled.
- Never invent a price, high, low, or release.
- Never hide the scan rule. Each signal states why it matched.
- Never leave the user without access to their apps when Market Pulse is the default home app.

## Constraints

- Native Android, Kotlin and Jetpack Compose, single `app` module.
- Min SDK 26 (Android 8.0), compile and target SDK 35. Phone portrait is the primary layout.
- No API keys. Use `biquote.io` for prices and daily bars, and `pressreleasefeed.org` for press releases.
- `NAS100` has no daily bars on the price feed. `USTEC` ("US Tech 100 Index") has the needed bars and is the source symbol. The UI label is "NAS100" and the detail sheet says "Price data: USTEC (US Tech 100)".
- This workspace has no JDK or Android SDK yet. JDK 17 and Android SDK command-line tools must be installed locally to build. There is no emulator or phone here, so the launcher and UI cannot be run here.

## Approaches considered

1. **Custom home launcher with a leftmost page (chosen).** A launcher activity receives the Home intent and owns a two-page horizontal pager: page 0 is the Command Center, page 1 is Home. This is the only way to guarantee a far-left page before the normal home page. Tradeoff: the user must set it as the default home app, and the app must include a real home page so the phone stays usable.
2. **Standalone app plus a widget or shortcut.** Keeps the current launcher and is simpler. Tradeoff: Android cannot place a widget on the far-left page for every launcher, and scrollable widgets have limits. It does not meet the "leftmost page" requirement.
3. **Standalone app only.** Simplest to build and test. Tradeoff: the user must open an app; there is no swipe to the left of home. It does not meet the requirement.

The user chose approach 1. We proceed with it.

## Data sources

### Prices and daily bars

- Base URL: `https://biquote.io`. No key.
- Latest price: `GET /api/latest?symbols=AAA&symbols=BBB...` returns an object keyed by symbol. Use `mid` as the price. Use `marketState` (`open`/`closed`), `stale`, and `lastQuoteAt`.
- Daily bars: `GET /api/{symbol}/ohlc?interval=1d&limit=90` returns `{ symbol, interval, bars }`. Bars are newest first. Each bar has `openTime`, `open`, `high`, `low`, `close`, `isOpen`.
- Rate limit is 15,000 requests per minute per IP. One refresh uses 42 requests: 1 latest batch, 40 daily-bar calls and 1 press-release call.
- The feed's own docs say data is built from mid prices and can be delayed. Label the app accordingly.

### Fixed watchlist (40 instruments)

| Class | UI labels | Count |
|---|---|---|
| Index | NAS100 (source USTEC), US30 | 2 |
| Forex majors | EURUSD, GBPUSD, USDJPY, AUDUSD, USDCAD, USDCHF, NZDUSD | 7 |
| Forex crosses | EURJPY, GBPJPY, EURGBP, EURCHF, EURAUD, EURCAD, EURNZD, GBPCHF, GBPAUD, GBPCAD, GBPNZD, AUDJPY, CADJPY, CHFJPY, NZDJPY, AUDCAD, AUDNZD | 17 |
| Forex exotics | USDMXN, USDZAR, USDTRY, USDCNH, USDSEK, USDNOK, EURPLN | 7 |
| Crypto | BTCUSD, ETHUSD, SOLUSD, XRPUSD, BNBUSD, LTCUSD, BCHUSD | 7 |

NAS100 uses USTEC price data because the NAS100 source symbol returns no bars. All 40 source symbols returned recent 90+ daily bars and a latest quote during the check on 2026-12-20. Crypto symbols such as DOGEUSD were left out because the latest-quote endpoint did not return them.

### Press releases

- Base URL: `https://pressreleasefeed.org`. No key. Metadata is public; full text is not needed.
- Request: `GET /api/v1/releases?companies=listed&topic=finance&language=en&exclude=class,action,investor,counsel,deadline,lawsuit,rosen,alert&per_page=50`.
- The `exclude` parameter accepts at most 10 terms after it splits on spaces and commas, so the client sends eight terms. It also drops releases whose title or summary still look like legal or promotional notices (for example, "class action", "investor counsel", "shareholder alert", "law firm", "fiduciary duty", "investigation", firm names such as Rosen).
- The client removes image-credit boilerplate from `company` names (text from "Featured Image:" onward).
- Keep at most 20 unique releases, newest first, keyed by `id`.
- Card fields: `title`, `company`, `tickers`, `summary`, `published_at`, `url` (fall back to `page_url`). Open the link in the browser. Show "Source: Press Release Feed".

## Scan rules (exact)

All timestamps use UTC. Bars are sorted ascending by `openTime` after download.

1. **Current session** = the bar with the latest `openTime`. This is the current open bar for a live market, or the last session bar when the market is closed.
2. **ADR(14)** = the mean of `high - low` over the 14 bars immediately before the current session. The current session is not part of its own ADR. If there are fewer than 14 prior bars, or ADR is 0 or less, the pair cannot signal.
3. **Range multiple** = `(current.high - current.low) / ADR(14)`.
4. **Last week's levels** = maximum high and minimum low of bars whose `openTime` falls in the previous completed week. Weeks run from Monday 00:00 UTC through Sunday 23:59:59 UTC. The previous week is the week before the week that contains the current session date.
5. **Monthly levels** = maximum high and minimum low of bars in the previous completed calendar month (UTC). The previous month is the month before the month that contains the current session date. The user confirmed this rule.
6. **Latest price** = `mid` from `/api/latest`. If the feed omits the symbol, use the current session bar's `close`.
7. **At a level** = `abs(latest price - level) <= 0.25 * ADR(14)`. The tolerance is a fixed default in version 1.
8. **Signal** = range multiple >= 3.0 AND at least one of the four levels is "at". Record every matched level: `Last week high`, `Last week low`, `Last month high`, `Last month low`.
9. **Closed market** = still scan the last session, but label it "Market closed · last session" and do not call it live.
10. **Display** = range multiple to one decimal place (for example, `3.4× ADR`). Prices and ADR use per-instrument decimal places (indices 2, JPY pairs 3, other forex 5, crypto 2). The card shows both the raw values and the badges.

Example: current session high 110, low 104, ADR(14) 2.0 gives 3.0× ADR. If the latest price is 111.2 and last week's high is 110.5, the distance is 0.7 <= 0.5, so it does not match. If the latest price is 110.8, the distance is 0.3 <= 0.5, so it matches "Last week high".

## Screens and behavior

### Visual direction

Dark charcoal/navy surface with high-contrast text. Green marks highs or positive change, coral red marks lows or negative change, amber marks ADR emphasis. Rounded cards, clear type, and tabular/monospace numbers. Material 3 components. No generated pictures.

### Page 0 — Command Center (leftmost)

- **Header:** app name, "Command Center", current local time, refresh button, and a status line. The status line shows live/closed state count and last successful update time. Offline or cached data says "Offline · saved 10:42".
- **Tabs:** `Signals`, `Pairs`, `Releases`. The selected tab is remembered while the app is open.
- **Signals tab:**
  - Summary strip: number of active signals and a one-line rule reminder ("Range ≥ 3× 14-day ADR at a key level").
  - Signal cards sorted by range multiple, highest first. Each card shows UI symbol, class, quote, range multiple, current-session high and low, ADR, and level badges. A small bar shows the current range against the 3× ADR target.
  - Tap a card to open a detail sheet with all numbers, level distances, the previous week and previous month ranges, market state, quote time, and the USTEC note for NAS100.
  - Empty state: "No 3× ADR signals at key levels right now", plus the nearest non-qualifying pairs and the last update time.
  - Footer: "Data may be delayed. Not financial advice."
- **Pairs tab:**
  - All 40 instruments, sorted by range multiple, highest first. Each row shows symbol, price, day change if the market is open, range multiple, and the nearest level with its distance. Rows that pass the full rule carry a "Signal" mark; near misses show their multiple and distance.
  - A failed instrument shows "No data" with the reason. Other instruments still render.
- **Releases tab:**
  - Release cards newest first: headline, company, ticker chips, a short summary, published time, and an "Open release" action.
  - Pull-to-refresh and a refresh button work on all tabs. Price data is reused for 5 minutes; releases for 10 minutes. A manual refresh forces both.
  - If releases fail, show cached releases with a warning, or an error card. Release failures never block the signal list.
- **Offline:** the last successful data is saved on the device. If a refresh fails, the page shows the saved data with a warning and its timestamp. If there is no saved data, show an error state with a retry button.

### Page 1 — Home (to the right of Command Center)

- Large local time and date at the top.
- A visible hint or small button: "Swipe right for Command Center". Swiping right from this page reveals page 0.
- Scrollable 4-column grid of all launchable apps, sorted by name. Tap launches the app. Icons come from the installed packages.
- If Market Pulse is not the current default home app, show a setup banner: "Set Market Pulse as your home app to keep this page beside your home screen" with a button that opens the system Home settings.
- Pressing the system Home button or Back from the Command Center returns to page 1. On page 1, Back does nothing (standard launcher behavior).
- The app is a valid Home intent target, so it appears in the Android home-app chooser.

### Launcher behavior and manifest

- `MainActivity` is the launcher entry point: `MAIN` + `HOME` + `DEFAULT` intent filter, `exported=true`, launch mode `singleTask`.
- `<queries>` declares the launcher intent so installed apps can be listed on Android 11+ without a broad package permission.
- Permissions: `INTERNET` and `ACCESS_NETWORK_STATE` only.
- On a Home intent while already running, return to page 1.
- The app uses a two-page horizontal pager with page 1 as the initial page.

## Architecture

- Package: `com.marketpulse.launcher`.
- `domain/`: pure Kotlin models (`Instrument`, `DailyBar`, `LevelHit`, `Signal`, `PairReport`) and `ScanCalculator`. No Android imports, so it is JVM-testable.
- `data/`: `BiquoteClient` (latest + daily bars), `PressReleaseClient`, `MarketRepository` (parallel fetches, per-pair failure handling, filtering, cache), and a small JSON cache in `SharedPreferences`.
- `ui/`: `MainActivity`, `LauncherScreen` (pager + home page), `CommandCenterScreen` (tabs, cards, detail sheet, releases), theme and reusable pieces.
- Networking: `HttpURLConnection` plus `org.json` on `Dispatchers.IO`. No third-party HTTP or JSON library is needed. One refresh at a time; a second request while refreshing is ignored.
- State: a `ViewModel` exposes one UI state through `StateFlow`: loading, refreshing, data, cache flag, error message, last update time. Data is cached after each successful fetch.
- Refresh only while the Command Center page is visible or after a manual refresh. No background jobs.

## Error handling

- Per-instrument failure: that row shows "No data"; the rest of the scan continues.
- Whole price refresh failure: keep cached reports, show an offline/error banner with the cache time.
- Release failure: keep cached releases or show an error card.
- HTTP 429 or 503: read `Retry-After` if present and show a short wait message instead of retrying in a loop.
- Unexpected JSON shape or missing fields: skip that item, log the reason, and never crash the launcher.

## Testing and verification

- JVM unit tests for `ScanCalculator`:
  - ADR uses only the 14 prior bars and excludes the current session.
  - A 3.0× multiple exactly hits the threshold; 2.99× does not.
  - The 0.25 × ADR "at a level" boundary is inclusive.
  - Previous-week boundaries use Monday–Sunday UTC.
  - Previous-month boundaries use calendar months UTC.
  - Input bars in newest-first order give the same result as ascending order.
  - A pair near both a high and a low records both hits.
  - Fewer than 14 prior bars or ADR of zero gives no signal.
  - Fallback to the current bar close when the latest quote is missing.
  - A closed-market session is still scanned and flagged.
- Build check: `./gradlew testDebugUnitTest assembleDebug`.
- The debug APK uses a project-local debug signing key (`keystore/marketpulse-debug.jks`, ignored by Git) because the shared debug keystore in this environment was unreadable. This key is only for sideloading this debug build.
- Data check: call the live endpoints for all 40 symbols and the release feed before build; report any change.
- Not possible here: running the launcher on an emulator or phone, checking swipe feel, app-icon loading, the Home chooser, or how the UI looks on a real screen. These must be checked on the user's phone after installing the debug APK. Any unverified UI will be reported as unverified.

## What is left to the builder

- Install JDK 17 and Android SDK command-line tools locally, accept SDK licenses, and pick compatible Gradle, Android Gradle Plugin, Kotlin and Compose versions available on Maven.
- Create the project, implement the data, domain and UI layers, add the adaptive vector icon, and build the APK.
- Write and run the unit tests, then build the debug APK and report the exact path and install steps.
- Keep exact copy, spacing, and color values consistent with the visual direction; choose these while implementing.

## Calls made by the agent (confirmed or accepted)

- Monthly levels use the previous completed calendar month; the user confirmed this.
- The watchlist contains 40 fixed instruments; the user chose the wider list, and NAS100 is shown with USTEC price data.
- Personal articles are left out of version 1; the user confirmed this.
- "At a level" means within 0.25 × ADR(14) of the latest price.
- App name is a working name: "Market Pulse".
