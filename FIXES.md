# FIXES — adversarial review follow-up

Project: `seeker-mobile-apps` (`com.scanbefore`) · Track 5, Seeker Mobile Apps
Base commit before this pass: `24e3372` ("ScanBefore: scan a Solana token QR, get a plain-English safety read").
Machine: headless Linux VPS, Java 21, Android SDK `/opt/android-sdk` (build-tools 37.0.0) — **no emulator, no physical Android device**.

This file records what was changed, the real command output behind each claim, and what is still unproven.

---

## 1. Status per hard requirement (after this pass)

| # | Hard requirement | Status after fix | Basis |
|---|---|---|---|
| 1 | Scaffolded from `npx solana-mobile@latest create` | **PASS** (unchanged) | Template structure + `TESTS.md` §1. Git history is still one squashed commit, so the scaffold commit is not separately visible. |
| 2 | Native Android (not web/PWA/wrapper) | **PASS** (unchanged) | Kotlin + Compose + CameraX + ML Kit; no WebView, no HTML/JS in the APK. |
| 3 | Wallet connect + sign via MWA works in the APK | **PASS (static) / UNPROVEN (runtime)** | The P0 URI bug that made `connect()` throw is fixed and unit-tested. Actually opening a wallet and approving connect/sign needs a device or emulator + Fake Wallet. |
| 4 | Coingecko key never in the APK | **PASS** | `verify_no_key.py` with the real key in the environment: `nothing found`. Manual dex grep for upstream markers: 0 hits. |
| 5 | Coingecko + GeckoTerminal attribution rendered on screen | **PASS (code) / UNPROVEN (visual)** | `AttributionFooter()` is called on Home and Result; both lines are now clickable links to coingecko.com / geckoterminal.com. Rendering on a real display is not tested. |
| 6 | Coingecko data is the product, not decoration | **PASS** (unchanged) | Five on-chain endpoints drive the five checks, score and verdict in `server/proxy.mjs`. |
| 7 | APK usable by a judge + submission completeness | **PARTIAL / UNPROVEN** | APK builds and installs; the proxy URL can now be changed in-app without a rebuild; README has an honest screenshot section and GitHub Release instructions. **Still missing: a publicly hosted HTTPS proxy for the judging window** (no permanent host is available from this box) and device screenshots/video. |

Manifest check (requirement called out in the task): **INTERNET and CAMERA are both present** in the built APK (aapt2 output in §5). No manifest change was needed for permissions.

---

## 2. P0-1 — MWA `iconUri` was absolute, which makes `connect()` throw

### Proof of the rule (independent re-check of the review)
Disassembled `MobileWalletAdapterClient.class` from `app/libs/mobile-wallet-adapter-clientlib-2.0.8-namespaced.aar`:

```text
28: aload_2
29: ifnull        49
32: aload_2
33: invokevirtual #29  // Method android/net/Uri.isRelative:()Z
36: ifne          49
39: new           #22  // class java/lang/IllegalArgumentException
42: dup
43: ldc           #32  // String If non-null, iconRelativeUri must be a relative Uri
45: invokespecial #26  // Method java/lang/IllegalArgumentException."<init>":(Ljava/lang/String;)V
48: athrow
```

### Fix
- New `app/src/main/java/com/scanbefore/wallet/MwaIdentity.kt`:
  - `IDENTITY_URI = "https://scanbefore.app"` (absolute)
  - `ICON_URI = "icon.png"` (relative, no scheme, no leading slash)
- `WalletRepository.kt` now builds `ConnectionIdentity` from those constants instead of the old
  `Uri.parse("https://scanbefore.app/icon.png")`.
- No other `Uri.parse` of a network URI exists in `app/src` (searched: only the two identity values).

### New test (JVM, no device)
`app/src/test/java/com/scanbefore/wallet/MwaIdentityTest.kt` asserts `icon.png` is **not absolute**, has no scheme/host, does not start with `/`, and that `https://scanbefore.app` **is** an absolute `https` URI.

Real result:

```text
$ ./gradlew testDebugUnitTest --console=plain
> Task :app:testDebugUnitTest
BUILD SUCCESSFUL in 3m 9s

app/build/test-results/testDebugUnitTest/TEST-com.scanbefore.wallet.MwaIdentityTest.xml
<testsuite name="com.scanbefore.wallet.MwaIdentityTest" tests="2" skipped="0" failures="0" errors="0" ...>
  <testcase name="icon uri is relative" .../>
  <testcase name="identity uri stays absolute https" .../>
```

And the rebuilt APK no longer contains the absolute URL:

```text
$ unzip classes*.dex && grep -a -c 'scanbefore.app/icon.png' classes*.dex
classes.dex:0 ... classes13.dex:0          # every dex: 0 hits
$ grep -a -l 'icon.png' classes*.dex
classes5.dex
```

**Still unproven:** the wallet app actually opening and returning an account (needs device/Fake Wallet).

---

## 3. P0-2 — default proxy URL was emulator-only

### Fix (two layers)
1. **Build-time default kept:** `app/build.gradle.kts` still writes `BuildConfig.PROXY_BASE_URL` from
   `-Pscanbefore.proxyUrl`, defaulting to `http://10.0.2.2:8787`.
2. **In-app Settings screen:** new `ui/SettingsScreen.kt` (route `SETTINGS`), opened by tapping
   `Server · … · tap to change` on Home. It has an editable URL field, **Test connection**,
   **Reset to default**, **Save**. `ScanViewModel.setProxyUrl()` persists it in `SharedPreferences`
   (`scanbefore` / `proxy_url`), so it survives restarts and needs no rebuild. The old dialog was
   replaced by this screen.

Also hardened the test path (P1-1): `ApiClient.isReachable()` now rejects values without
`http://`/`https://` before calling OkHttp and catches `Exception`, so a typo can no longer crash the
app (`IllegalArgumentException` was previously uncaught).

### Honest limit
The shipped default is still the emulator address. **A judge on a physical phone can only use the APK once a publicly reachable HTTPS proxy exists** (and they point Settings at it). No permanent host is available from this VPS, and a temporary cloudflared URL would expire, so none was baked into the APK. This remains **UNPROVEN** and is the main open submission blocker.

---

## 4. P0-3 / P1 / P2 fixes

- **P0-3 README:** the empty `TODO` screenshot section is replaced by an honest section: no runtime
  screenshots were captured (headless VPS), plus a table of the four shots to take, where to save
  them (`docs/`), how to reproduce each, and a note that the demo video is device work. Added real
  `gh release create` instructions for the APK instead of committing the binary.
- **P0-3 APK in git:** `dist/scanbefore-1.0-debug.apk` was removed from the index (`git rm --cached`)
  and `.gitignore` no longer re-includes `dist/*.apk`. The old file is preserved on disk as
  `dist/scanbefore-1.0-debug.pre-fix.apk` (sha256 `f7ab28b2…29746f`); the new build sits at
  `dist/scanbefore-1.0-debug.apk`.
- **P1 sign flow:** the signed payload is now `wallet/WatchlistMessage.kt`, built from the actual
  report (symbol, mint, verdict, score, timestamp) and passed as UTF-8 bytes to
  `signMessagesDetached(...)`. New `WatchlistMessageTest` asserts it is non-empty and contains the
  token, address, verdict and score.
- **P1 no-wallet handling:** `connect()`/`signWatchlistMessage()` map `TransactionResult.NoWalletFound`
  to a readable `WalletException` (already present, verified in code); the UI shows `wallet.error`.
- **P1-2 disconnect:** `WalletRepository.disconnect()` calls `adapter.disconnect(sender)` and clears
  `authToken`; `disconnectWallet()` invokes it. `MainActivity.onDestroy()` drops the
  `ActivityResultSender` reference when the activity is really finishing.
- **P1 attribution:** `AttributionFooter` no longer takes an unused parameter and both lines are
  clickable links (Coingecko / GeckoTerminal).
- **P2-1 Solana Pay `spl-token`:** the mint in `spl-token=` is preferred over the recipient wallet
  (two new unit tests).
- **P2-2 SOL balance:** `solBalance()` now loops over both RPC endpoints like `tokenBalance()`.
- **P2-3 README weights:** corrected to `30/20/30/20/20`.
- **P2-6 typo:** `tools/patch-mwa-aar.sh` echo now matches the namespace actually written.
- **Not done / still open:** P1-3 (cleartext traffic and `targetSdk 37` left as-is; `assembleRelease`
  + R8 was not tested), P2-5 (preview.html banner). Both are documented in README limitations.

---

## 5. Build and binary evidence (real output)

### Build

```text
$ ANDROID_HOME=/opt/android-sdk ./gradlew assembleDebug --console=plain
...
> Task :app:packageDebug
> Task :app:assembleDebug
BUILD SUCCESSFUL in 44s
38 actionable tasks: 4 executed, 34 up-to-date

$ ls -la app/build/outputs/apk/debug/
-rw-rw-r-- 1 ubuntu ubuntu 33850813 Dec 12 02:12 app-debug.apk
-rw-rw-r-- 1 ubuntu ubuntu      396 Dec 12 02:12 output-metadata.json

$ sha256sum app/build/outputs/apk/debug/app-debug.apk
9fc10128fe6f770309fd1099b47802ffcaa14a0a01b9948bf08bc5f9cfcb330b  app/build/outputs/apk/debug/app-debug.apk
```

### aapt2 (package, SDK, permissions, launcher)

```text
$ /opt/android-sdk/build-tools/37.0.0/aapt2 dump badging app-debug.apk
package: name='com.scanbefore' versionCode='1' versionName='1.0' ... compileSdkVersion='37'
targetSdkVersion:'37'
uses-permission: name='android.permission.INTERNET'
uses-permission: name='android.permission.CAMERA'
uses-permission: name='android.permission.ACCESS_NETWORK_STATE'
uses-permission: name='android.permission.REORDER_TASKS'
application-label:'ScanBefore'
launchable-activity: name='com.scanbefore.MainActivity'  label='ScanBefore'
```

`minSdkVersion` is `26` (from `app/build.gradle.kts`; aapt2 badging prints only `targetSdkVersion` for this package form). **INTERNET ✓ CAMERA ✓ launchable activity ✓.**

### Key scan (with the real key loaded into the environment; the key itself is never printed)

```text
$ set -a; . /home/ubuntu/superteam/.env; set +a
$ python3 tools/verify_no_key.py app/build/outputs/apk/debug/app-debug.apk
OK: scanned app/build/outputs/apk/debug/app-debug.apk (32.3 MB) for [x-cg-pro-api-key, x-cg-demo-api-key, COINGECKO_API_KEY, key value] — nothing found
```

Manual dex grep for upstream markers (`x-cg-pro`, `cg-pro-api-key`, `pro-api.coingecko`,
`coingecko.com/api`): **0 hits in all 13 dex files**.

### Live proxy (started locally on port 18787, then stopped)

```text
$ curl -s http://127.0.0.1:18787/health
{"ok":true,"uptimeSec":9,"cacheEntries":0}                       -> 200

$ curl ... /api/token/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263
BONK -> 200 in 0.980428s
symbol=Bonk verdict=caution score=82
checks: liquidity=good "Deep enough to trade"; pool_age=good "Pool is 224 days old";
        authority=good "Nobody can print or freeze"; holders=warn "Top 10 wallets hold 40%";
        sell_pressure=warn "Sellers are ahead (55% sells)"
liquidityUsd=1296639.98  top10HolderPct=40.397  sellPressure24hPct=54.71

$ curl ... /api/token/not-a-valid-mint
{"error":"invalid_address","message":"That does not look like a Solana token mint (base58, 32-44 characters)."}
invalid mint -> 400
```

---

## 6. Remaining work (needs a device, a wallet, or a public host)

1. Host `server/proxy.mjs` on a stable public HTTPS origin (Fly.io / Railway / Render / VPS + Caddy)
   with `COINGECKO_API_KEY` in the server environment, and verify `curl https://<host>/health` from
   outside. Until then, hard requirement 7 is not met for a phone judge.
2. Install the APK on an Android device/emulator with the Solana Mobile Fake Wallet (or Phantom /
   Seeker Wallet) and test: connect, sign, reject, no-wallet-installed, disconnect → reconnect.
3. Test CameraX + ML Kit with a real camera (permission allow/deny, BONK and Solana Pay QRs, a
   non-Solana QR).
4. Capture the four screenshots and the ≤3 min demo video; upload the video publicly.
5. Test `assembleRelease` with a real keystore and R8, then re-run the wallet/camera checks.
6. Confirm layout on a small phone and on Seeker; check the attribution footer is not clipped.
