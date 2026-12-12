# ScanBefore

**Scan a token QR, get a plain-English safety read before you buy.**

ScanBefore is a native Android app for Solana. You point the camera at a token QR (or paste a mint),
and three seconds later you get one verdict — *safe*, *caution* or *high risk* — backed by five
checks written in words a human can act on: how much liquidity is behind it, how long the pool has
existed, whether the team can still print or freeze tokens, who owns the supply, and which way the
last 24 hours of trading went. Then you can connect a wallet with Mobile Wallet Adapter to see your
own position and sign the token onto a watchlist.

Submission for **Long Tail — Seeker Mobile Apps (Coingecko API × Superteam / Solana Mobile)**.

---

## Demo

[![ScanBefore demo poster: a token verdict on a Seeker](docs/demo-poster.jpg)](docs/demo.mp4)

▶ **[Watch the 62-second demo](https://megumiiiiii.github.io/scanbefore/)** — filmed on a physical
Solana Seeker: scan a QR, read the five checks, connect the wallet, sign, and land on the watchlist.
Music-free on purpose; the wallet prompts are the real ones.
[Direct video file](docs/demo.mp4) · [Google Drive mirror](https://drive.google.com/open?id=1VOp8HOaV_HZpc9UD67ciBG2e-2jZTclX)

Installable build: **[Releases → v1.0.0](https://github.com/Megumiiiiii/scanbefore/releases/tag/v1.0.0)**
(`scanbefore-1.0-debug.apk`, debug-signed).

## Why this is a phone app, not a website

- **The camera is the product.** The whole flow starts by scanning a QR in the real world — a
  sticker, a poster, a screenshot on someone else's screen. There is no desktop equivalent.
- **The wallet is on the phone.** Mobile Wallet Adapter can only be reached from a native app on
  the same device as the wallet app. A web page cannot do this handshake.
- **The decision happens at the moment of purchase.** You are standing in front of a token, not
  sitting at a desk with a browser.

Nothing in the app is a wrapped website: it is Kotlin + Jetpack Compose, built from the official
Solana Mobile template, and every screen is native.

|  |  |
|---|---|
| Package | `com.scanbefore` |
| minSdk / targetSdk | 26 / 37 |
| Language / UI | Kotlin 2.4, Jetpack Compose (Material 3) |
| Wallet | Mobile Wallet Adapter 2.0.8 (`com.solanamobile:mobile-wallet-adapter-clientlib-ktx`) |
| QR | CameraX 1.7 + ML Kit barcode scanning (on-device) |
| Data | Coingecko On-chain API via our own Node proxy |

**Prebuilt APK (debug):** `dist/scanbefore-1.0-debug.apk` — 34,673,636 bytes, sha256
`d5b0d8b0a07592c2cc70b56702820af207add29befa4fc3984f8cf2bb395967a`, built with
`-Pscanbefore.proxyUrl=https://seeker.trademeg.xyz` so it works on a physical phone out of the box.
The launcher icon comes from `branding/` (scan brackets around a shield, adaptive icon + monochrome).
Grab it from the [v1.0.0 release](https://github.com/Megumiiiiii/scanbefore/releases/tag/v1.0.0) if you
just want to install it.

The APK is a local build artefact and is **gitignored** (a judge should not have to clone 32 MB of
binary to read the source). For the submission, attach it to a GitHub Release and link the release
asset here:

```bash
gh release create v1.0.0 dist/scanbefore-1.0-debug.apk \
  --title "ScanBefore v1.0" \
  --notes "Debug APK for the Seeker Mobile Apps track. sha256 d5b0d8b0a07592c2cc70b56702820af207add29befa4fc3984f8cf2bb395967a"
```

(or upload the file by hand under **Releases → Draft a new release → Attach binaries**). Then replace
the path above with `https://github.com/<owner>/<repo>/releases/download/v1.0.0/scanbefore-1.0-debug.apk`.

---

## Quick start

### 1. Run the backend (holds the Coingecko key)

```bash
cp .env.example .env          # then put your key in COINGECKO_API_KEY
set -a; . ./.env; set +a
node server/proxy.mjs         # http://localhost:8787
```

Check it:

```bash
curl -s http://localhost:8787/api/token/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263 | head -c 400
```

There is also a browser preview of the card at <http://localhost:8787/> (design review only — the
product is the APK).

### 2. Build the APK

```bash
export ANDROID_HOME=/opt/android-sdk     # or your own SDK path
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk
./gradlew verifyNoCoingeckoKey           # fails if any key material reached the APK
```

The default debug build points at `http://10.0.2.2:8787`, which is how an Android emulator reaches the
host machine. For a physical phone on the same Wi-Fi, build with your machine's LAN address:

```bash
./gradlew assembleDebug -Pscanbefore.proxyUrl=http://192.168.1.20:8787
```

You can also change the server URL inside the app at any time: tap **Server · …** at the bottom of
the home screen to open **Settings**, type the URL, **Test connection**, **Save**. The value is
stored in `SharedPreferences` and survives restarts, so a judge can repoint a released APK without
rebuilding it. (The current build needs plain HTTP for local development, so the manifest sets
`usesCleartextTraffic="true"`; a production deployment should be an HTTPS origin.)

For a physical phone without a LAN address to spare, a throwaway tunnel works:

```bash
cloudflared tunnel --url http://localhost:8787     # prints https://<random>.trycloudflare.com
./gradlew assembleDebug -Pscanbefore.proxyUrl=https://<random>.trycloudflare.com
```

### 3. Run the wallet flow

Install the APK, then:

1. Install a wallet that speaks Mobile Wallet Adapter — Phantom, Solflare, Seeker Wallet, or the
   [Solana Mobile Fake Wallet](https://github.com/solana-mobile/mobile-wallet-adapter/releases)
   (any Android device or emulator; no real funds needed).
2. Open ScanBefore → **BONK** (or scan [`docs/qr-bonk.png`](docs/qr-bonk.png) /
   [`docs/qr-solana-pay.png`](docs/qr-solana-pay.png) from another screen) → **Connect wallet** →
   approve in the wallet.
3. Tap **Sign to add to watchlist** → approve the signature request.
4. The card now shows the connected address, your balance of that token, and the base58 signature.

The signature is over this message (no transaction, no fee):

```
ScanBefore watchlist
Token: <SYMBOL> (<MINT>)
Verdict at scan time: <verdict> · score <n>/100
Issued: <ISO-8601 timestamp>
Signing proves you control this wallet. No transaction, no fee.
```

---

## How the Coingecko API is used

All calls are made **by the proxy**, with the key in the server environment. The app only ever sees
summarised JSON from our own endpoint.

| Coingecko endpoint | What we take from it | Where it shows up |
|---|---|---|
| `/onchain/networks/solana/tokens/{mint}/info` | name, symbol, logo, GT score, holder count, holder distribution, **mint & freeze authority** | token header, "Mint & freeze power", "Holder concentration", raw drawer |
| `/onchain/networks/solana/tokens/{mint}/top_holders` | the ranked holder list with percentages | top-10 concentration, raw drawer |
| `/onchain/networks/solana/tokens/{mint}?include=top_pools` | total reserve in USD, pool names, `pool_created_at`, `transactions.h24` buy/sell counters, 24h volume | "Liquidity", "Pool age", "24h sell pressure" |
| `/onchain/networks/solana/tokens/{mint}/trades` | recent trades (`kind`, `volume_in_usd`) — fallback when a token has no attributable pool | sell pressure fallback, raw drawer |
| `/onchain/simple/networks/solana/token_price/{mint}` | price, 24h change, market cap | price + change in the header |

Base URL `https://pro-api.coingecko.com/api/v3`, header `x-cg-pro-api-key`, network `solana`.

The proxy caches each token for 45 seconds and rate-limits politely (500 requests/minute overall,
120/minute per client), so a demo loop or a room full of judges never burns the API quota. The app
talks to one endpoint only: `GET /api/token/{mint}`.

**Attribution** — "Data provided by Coingecko" and "On-chain data provided by GeckoTerminal" are
printed on the home screen and on every result screen, directly under the data.

### The verdict engine

The proxy turns the raw numbers into five checks, each with a status, a headline and a sentence of
plain English:

| Check | Good | Caution | High risk |
|---|---|---|---|
| Liquidity | ≥ $250k in pools | $50k – $250k | < $50k |
| Pool age | ≥ 30 days | 7 – 30 days | < 7 days |
| Mint & freeze authority | both revoked | freeze authority live | mint authority live |
| Holder concentration | top 10 ≤ 25% | 25 – 50% | > 50% |
| 24h sell pressure | sells ≤ 50% of trades | 50 – 65% | > 65% |

Scoring starts at 100 and subtracts each check's weight by severity (30/20/30/20/20). Any *high risk*
check, or a score under 45, makes the verdict **danger**; any *caution*, or a score under 80, makes
it **caution**; otherwise **safe**.

Two honesty rules are built in:

- **Pools must belong to the token.** `top_pools` can list other tokens' pools (a SOL-quoted pair
  shows up under SOL). We only score pools whose base side matches this token's symbol or name, and
  say "pool age unknown" rather than inventing an age.
- **Huge holder bases are different.** Above 50,000 holders, top-10 concentration is dominated by
  exchanges and protocols, so it can never be worse than *caution* — and the copy says why.

---

## How Solana Mobile is used

**Template provenance.** The project was created with the official CLI:

```bash
npx solana-mobile@latest create scanbefore --template kotlin-compose-minimal
```

(`kotlin-compose-minimal`, listed at <https://templates.solanamobile.com> — Kotlin + Compose +
Seeker Connect.) The scaffold, Gradle setup, theme files and package structure are the template's;
everything on top of it — scanner, proxy client, verdict UI, wallet flow, tests — is this project.

**Mobile Wallet Adapter.** `wallet/WalletRepository.kt` wraps MWA 2.0:

- `ActivityResultSender` is registered in `MainActivity.onCreate`, before the activity reaches
  `STARTED`, which is what MWA requires.
- `connect()` → `adapter.transact(sender) { auth -> ... }` returns the authorized account; we keep
  the 32-byte public key and its base58 form. The authorization sheet's identity is built in
  `wallet/MwaIdentity.kt`: `identityUri` is absolute (`https://scanbefore.app`) while `iconUri` is
  **relative** (`icon.png`) because MWA 2.0 rejects a non-relative icon URI before opening the
  wallet.
- `signWatchlistMessage()` → the same `transact` block, calling `signMessagesDetached(...)` with the
  UTF-8 bytes of `wallet/WatchlistMessage.kt`; the wallet shows the message and returns a 64-byte
  signature, which we display in base58.
- `disconnect()` calls `adapter.disconnect(sender)` and clears the MWA auth token, so the next
  connect starts a fresh authorization.
- `AndroidManifest.xml` declares `<queries>` for the `solana-wallet` scheme so Android 11+ can see
  the wallet app, plus `INTERNET` and `CAMERA` permissions.

**One build note.** MWA 2.0.8 publishes `clientlib` and `clientlib-ktx` with the *same* manifest
namespace, which AGP 9 refuses to merge. `tools/patch-mwa-aar.sh` re-packages `clientlib` with a
distinct namespace (bytecode untouched); `app/build.gradle.kts` uses that file and restates the two
dependencies it would otherwise lose. Run the script again if you bump the MWA version.

**Testing without a Seeker.** The Fake Wallet from
<https://github.com/solana-mobile/mobile-wallet-adapter/releases> implements the wallet side of the
protocol: install it next to ScanBefore, and connect/sign work exactly as they do with Phantom.

---

## The Coingecko key is not in the APK

Rules for this track: *anything inside an APK can be extracted, so the key must live in a backend.*
This project follows that literally:

- `COINGECKO_API_KEY` is read only by `server/proxy.mjs`, from the environment. `.env` is gitignored.
- The Android module has no `BuildConfig` field, `strings.xml` entry, asset, or Gradle property
  containing a key. It only knows a **URL**.
- The proxy adds the `x-cg-pro-api-key` header server-side; the app never sees it.
- `./gradlew verifyNoCoingeckoKey` scans every entry of the built APK for the header names **and**
  for the literal key value from the environment, and fails the build on a hit.

Verification (see [`TESTS.md`](TESTS.md) for the full transcript):

```bash
unzip -p app/build/outputs/apk/debug/app-debug.apk classes*.dex | strings | grep -iE "x-cg-pro|cg-pro-api-key|COINGECKO_API_KEY"
# no output
```

---

## Demo script (3 minutes)

| Time | What to show |
|---|---|
| 0:00–0:15 | Home screen. "Token safety checks start with a QR you saw somewhere — a sticker, a Dexscreener page, a friend's screen." |
| 0:15–0:40 | Tap **Scan a QR code**, point at a token QR. Camera → loading → verdict card. |
| 0:40–1:30 | Walk the card: score and verdict, then the five checks in order (liquidity, pool age, mint/freeze, holders, sell pressure). Expand **Raw data & sources** to show the pools, holders and the five Coingecko endpoints. |
| 1:30–2:15 | **Connect wallet** → wallet app opens → approve → address + balance appear. Tap **Sign to add to watchlist** → approve → signature appears. "This is Mobile Wallet Adapter, on the phone, no seed phrase ever leaves the wallet." |
| 2:15–2:45 | Paste a *bad* token (or a fresh launch) and show the verdict flip to high risk, with the reason in one sentence. |
| 2:45–3:00 | Close on: "Numeric forensics are a desktop job. The decision to buy happens with a phone in your hand." |

---

## Screenshots

The first real device capture is checked in: `docs/device-seeker-result.png` — a physical Solana
Seeker running the debug APK, wallet `CONNECTED`, message `Signed ✓`, and the BONK verdict on screen
with both attribution lines. Details in [`TESTS.md`](TESTS.md) §7.

![ScanBefore on a Solana Seeker: BONK verdict with a connected, signed wallet](docs/device-seeker-result.png)

This project was built on a headless Linux VPS, so everything else below is still device work. What
*is* verified here is in [`TESTS.md`](TESTS.md) and [`FIXES.md`](FIXES.md): the APK builds, the unit
tests pass, the proxy answers real Coingecko data, and the APK contains no key material.

A judge or maintainer with a device should capture the remaining shots, save them under `docs/`, and
embed them here:

| # | Screen | How to get it |
|---|---|---|
| 1 | Home | Launch the app on the default screen. |
| 2 | Camera / scanner | Tap **Scan a QR code**, grant the camera permission, point at [`docs/qr-bonk.png`](docs/qr-bonk.png) on a second screen. |
| 3 | Verdict card | Let the scan resolve to the result screen (BONK is a good demo token). |
| 4 | Wallet connected + signed | **Connect wallet** with Phantom / Seeker Wallet / the [Fake Wallet](https://github.com/solana-mobile/mobile-wallet-adapter/releases), then **Sign to add to watchlist**. |

The 3-minute demo video is likewise device work and is not included in the repo; the script is in
[Demo script](#demo-script-3-minutes) above.

A browser rendering of the same card (same colours, spacing and copy) is served by the proxy at
<http://localhost:8787/> — useful for design review, but it is **not** the app.

`docs/qr-bonk.png` (raw mint) and `docs/qr-solana-pay.png` (`solana:<mint>?amount=1`) are generated
test codes for the camera — open one on a second screen and scan it.

---

## Project structure

```
app/src/main/java/com/scanbefore/
├── MainActivity.kt              # activity, MWA result sender, screen router
├── ScanViewModel.kt             # app + wallet state, proxy calls, watchlist signing
├── data/
│   ├── ApiClient.kt             # OkHttp client for our proxy
│   ├── ChainClient.kt           # read-only Solana RPC (token balance)
│   └── TokenReportParser.kt     # JSON -> UI model, tolerant of missing fields
├── model/TokenReport.kt
├── solana/
│   ├── Base58.kt                # dependency-free codec (unit tested)
│   └── TokenAddressExtractor.kt # QR / URL / Solana Pay -> mint (unit tested)
├── ui/                          # Compose screens: home, scanner, result, states
└── wallet/WalletRepository.kt   # Mobile Wallet Adapter connect + sign
server/
├── proxy.mjs                    # Coingecko proxy + verdict engine
└── public/preview.html          # browser preview of the card
tools/patch-mwa-aar.sh           # MWA namespace workaround (see above)
```

## Tests

```bash
./gradlew testDebugUnitTest      # 30 JVM tests, no device needed
```

Covers base58 round-trips against a real mint, QR/URL/Solana-Pay extraction (including rejects for
WiFi QRs and truncated addresses), parsing a captured BONK response, null-field tolerance, and the
display formatters.

## Limitations / honest notes

- **Debug APK, not release-signed.** `app-debug.apk` is signed with the Android debug keystore. It
  installs and runs, but it is not a Play/dApp Store artefact. A release build needs your own
  keystore (`./gradlew assembleRelease` + signing config).
- **The backend must be reachable.** The app is a client; the Coingecko key stays on the server by
  design. The APK ships with the build-time default (`http://10.0.2.2:8787`, emulator-only) and an
  in-app **Settings** screen to change it without rebuilding. A judge on a physical phone needs a
  publicly reachable HTTPS proxy: until one is hosted for the judging window, this is the main
  unproven submission requirement.
- **targetSdk 37.** The project compiles against Android 17 (preview). It installs and runs on
  minSdk 26+, but a release submission should be re-tested on a production Android version and
  probably pinned to a stable targetSdk.
- **Public RPC for balances.** The balance read uses `api.mainnet-beta.solana.com` (falling back to
  `solana-rpc.publicnode.com`). Under heavy load it can rate-limit; the card then says the balance is
  not readable instead of guessing.
- **No camera test on this machine.** The scan path is standard CameraX + ML Kit and compiles into
  the APK, but the first real camera run has to happen on a device.
