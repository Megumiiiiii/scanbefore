# Tests — what was actually run

Every block below is real output from this machine (Linux, no emulator, no physical device).
Where something could not be tested, it says so instead of pretending.

> **Note:** this transcript predates the adversarial-review fixes. The current build has 30 JVM
> tests (the extra ones cover the MWA identity URI rule, the watchlist signing payload, and
> `spl-token` parsing) and a new APK hash; see [`FIXES.md`](FIXES.md) for the current evidence.

```
date -u      : Fri Dec 11 16:34:47 UTC 2026
java         : openjdk 21.0.13.1 2026-11-17
node         : v22.22.1
android sdk  : /opt/android-sdk  (platforms: android-36, android-37.0 · build-tools: 36.0.0, 37.0.0)
```

---

## 1. Scaffold came from the official template

```console
$ mkdir _scaffold && cd _scaffold
$ npx --yes solana-mobile@latest create scanbefore --template kotlin-compose-minimal --skip-git --skip-install
...
◇  Installation successful
│  Change to your new directory:  cd ./scanbefore
│  ./gradlew build
```

The scaffold was moved to `seeker-mobile-apps/` and built once **before** any feature code was
written:

```console
BUILD SUCCESSFUL in 5m 39s
36 actionable tasks: 36 executed
```

---

## 2. Proxy — live Coingecko data

Start (the key comes from the environment, never from the repo):

```console
$ set -a; . /home/ubuntu/superteam/.env; set +a
$ PORT=8787 node server/proxy.mjs
[scanbefore] proxy listening on http://0.0.0.0:8787
[scanbefore] Coingecko base: https://pro-api.coingecko.com/api/v3
[scanbefore] key loaded from environment: yes
```

Health check:

```console
$ curl -s http://localhost:8787/health
{"ok":true,"uptimeSec":6,"cacheEntries":0}
```

### `GET /api/token/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263` (BONK)

```console
$ curl -s http://localhost:8787/api/token/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263
```

```json
{
    "address": "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
    "token": {
        "name": "Bonk",
        "symbol": "Bonk",
        "imageUrl": "https://coin-images.coingecko.com/coins/images/28600/large/bonk.jpg?1696527587",
        "priceUsd": 1.8576099031225604e-06,
        "change24h": -1.0551781134492906,
        "marketCapUsd": 163458997.29496065,
        "volume24hUsd": 375989.798446202,
        "holders": 1015336,
        "gtScore": 54.51208441558442,
        "decimals": 5
    },
    "security": {
        "score": 82,
        "verdict": "caution",
        "headline": "Trade with care",
        "summary": "Nothing screams scam, but at least one signal deserves a second look before you buy.",
        "action": "Watch out: top 10 wallets hold 40%.",
        "checks": [
            {
                "id": "liquidity",
                "label": "Liquidity",
                "status": "good",
                "headline": "Deep enough to trade",
                "detail": "About $1,300,801 sits in the pools. A normal-size buy or sell will not move the price much.",
                "weight": 30
            },
            {
                "id": "pool_age",
                "label": "Pool age",
                "status": "good",
                "headline": "Pool is 224 days old",
                "detail": "Bonk / SOL has survived its first month. Most rug pulls die in the first week.",
                "weight": 20
            },
            {
                "id": "authority",
                "label": "Mint & freeze power",
                "status": "good",
                "headline": "Nobody can print or freeze",
                "detail": "Mint authority and freeze authority are both revoked. Supply is fixed and your wallet cannot be frozen.",
                "weight": 30
            },
            {
                "id": "holders",
                "label": "Holder concentration",
                "status": "warn",
                "headline": "Top 10 wallets hold 40%",
                "detail": "A handful of wallets control 40% of supply. One of them selling is a big red candle.",
                "weight": 20
            },
            {
                "id": "sell_pressure",
                "label": "24h sell pressure",
                "status": "warn",
                "headline": "Sellers are ahead (53% sells)",
                "detail": "Sells are slightly heavier than buys across 11,497 trades in the last 24 hours.",
                "weight": 20
            }
        ],
        "liquidityUsd": 1300801.3602714317,
        "primaryPool": "Bonk / USDC",
        "oldestPool": "Bonk / SOL",
        "dedicatedPool": true,
        "poolCreatedAt": "2026-05-01T00:00:04Z",
        "poolAgeDays": 224.6907930787037,
        "mintAuthority": false,
        "freezeAuthority": false,
        "top10HolderPct": 40.4018,
        "topHolderPct": 10.6207,
        "sellPressure24hPct": 52.93554840393146,
        "buys24h": 5411,
        "sells24h": 6086,
        "sellPressureSample": "24h",
        "buyVolume24hUsd": null,
        "sellVolume24hUsd": null,
        "trades24h": 11497
    },
    "raw": {
        "poolCount": 3,
        "topPools": [
            {
                "name": "Bonk / SOL",
                "address": "5zpyutJu9ee6jFymDGoK7F6S5Kczqtc9FomP3ueKuyA9",
                "reserveUsd": 179245.719,
                "createdAt": "2026-05-01T00:00:04Z"
            },
            {
                "name": "Bonk / USDC",
                "address": "31p1hptjhFo6ZD8oBqkfutNXQKGGPyi7YcEAfsyKW777",
                "reserveUsd": 187327.8538,
                "createdAt": "2026-05-01T01:08:20Z"
            },
            {
                "name": "Bonk / USDC",
                "address": "5Dp922oSaj9rdLHTxZzq1B7QV7KmwY7U7K1JNCRhc45J",
                "reserveUsd": 56842.5555,
                "createdAt": "2026-06-16T19:28:58Z"
            }
        ],
        "topHolders": [
            {
                "rank": 1,
                "address": "51yZyDSnec4xnUv7XLRVYcDyV4x3wUtzrDcRaYbmQU5j",
                "label": null,
                "percentage": 10.6207
            },
            {
                "rank": 2,
                "address": "9WzDXwBbmkg8ZTbNMqUxvQRAyrZzDsGYdLVL9zYtAWWM",
                "label": "Wallet 3",
                "percentage": 9.4858
            },
            {
                "rank": 3,
                "address": "5LnceirzvTMr1Knv2gnw71iM96q35PEGeRZ7iRiXYzA7",
                "label": null,
                "percentage": 6.0996
            },
            {
                "rank": 4,
                "address": "3B7XAQrLoEMDEGvX8569F9GRb9PcXXocJmj5wvhhei9z",
                "label": null,
                "percentage": 3.0554
            },
            {
                "rank": 5,
                "address": "8Mm46CsqxiyAputDUp2cXHg41HE3BfynTeMBDwzrMZQH",
                "label": null,
                "percentage": 2.9537
            },
            {
                "rank": 6,
                "address": "7Uc3WjHJrx39jFXLoAj4xSJZvHnwdFuaPocp4Me8YvYG",
                "label": null,
                "percentage": 2.2244
            },
            {
                "rank": 7,
                "address": "2Ejnns2Fd5gsZdFJbnkZmQEwbrgoiMc2ikKcS2z2Ps3e",
                "label": null,
                "percentage": 1.7768
            },
            {
                "rank": 8,
                "address": "AVPKzX2QZ8E23SWR728yhMTnnqr9UjAZdgemfaE3qHg5",
                "label": null,
                "percentage": 1.485
            },
            {
                "rank": 9,
                "address": "Am8MAEorCMAKxphqjAz3Ff59NEwPm4W2eS3DQLi2B4hg",
                "label": null,
                "percentage": 1.4572
            },
            {
                "rank": 10,
                "address": "1tjoQzWg21ceMAhyLVs4s2Zc1Pm27mLTcJ9EfEFu7km",
                "label": null,
                "percentage": 1.2432
            }
        ],
        "holdersFromInfo": {
            "count": 1015336,
            "distribution_percentage": {
                "top_10": "40.4018",
                "11_20": "9.7656",
                "21_40": "11.5747",
                "rest": "38.2579"
            },
            "last_updated": "2026-12-11T16:33:05Z"
        },
        "gtScoreDetails": {
            "pool": 62.857,
            "transaction": 64,
            "creation": 100,
            "info": 100,
            "holders": 68.75
        },
        "isHoneypot": "unknown",
        "timestamp": "2026-12-11T16:34:48.523Z"
    },
    "sources": [
        {
            "name": "Coingecko",
            "label": "Token info, holders, price",
            "provider": "Coingecko API"
        },
        {
            "name": "GeckoTerminal",
            "label": "Pools, liquidity, trades",
            "provider": "On-chain data provided by GeckoTerminal"
        }
    ],
    "attribution": "Data provided by Coingecko \u00b7 On-chain data provided by GeckoTerminal"
}
```

### Second token, to prove it is not hard-coded

```console
$ curl -s http://localhost:8787/api/token/EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm
$WIF · caution · 91
  Liquidity            good   Deep enough to trade
  Pool age             good   Pool is 1116 days old
  Mint & freeze power  good   Nobody can print or freeze
  Holder concentration warn   Top 10 wallets hold 45%
  24h sell pressure    good   Buyers are in control (48% sells)
```

### Wrapped SOL — the pool-attribution guard

`top_pools` for SOL lists *other* tokens' pools (`MONERO / SOL`), which would produce a nonsense
verdict. The proxy only trusts pools whose base side matches the token, so it reports what it knows
and marks the rest unknown:

```console
$ curl -s http://localhost:8787/api/token/So11111111111111111111111111111111111111112
SOL · caution · 86 · dedicatedPool=false
  Liquidity            good     Deep enough to trade
  Pool age             unknown  Pool age unknown
  Mint & freeze power  good     Nobody can print or freeze
  Holder concentration warn     Top 10 wallets hold 60%
  24h sell pressure    good     Buyers are in control (46% sells)
```

### Error paths

```console
$ curl -s -o /dev/null -w "%{http_code}" http://localhost:8787/api/token/notanaddress
400
$ cat  -> {"error":"invalid_address","message":"That does not look like a Solana token mint (base58, 32-44 characters)."}

$ curl -s -o /dev/null -w "%{http_code}" http://localhost:8787/api/token/So11111111111111111111111111111111111111113
404
$ cat  -> {"error":"token_not_found","message":"Token not found on Coingecko"}
```

Caching (45s TTL) is visible in a response header:

```console
$ curl -s -D - -o /dev/null http://localhost:8787/api/token/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263 | grep -i x-cache
x-cache: miss
```

---

## 3. Unit tests — 25 tests, 0 failures

```console
$ ./gradlew testDebugUnitTest --console=plain
> Task :app:testDebugUnitTest
BUILD SUCCESSFUL
```

```console
com.scanbefore.data.TokenReportParserTest          tests=4   failures=0
com.scanbefore.solana.TokenAddressExtractorTest    tests=10  failures=0
com.scanbefore.solana.Base58Test                   tests=5   failures=0
com.scanbefore.ui.FormatTest                       tests=6   failures=0
total 25 · failures 0 · skipped 0
```

What they cover:

| Test | Proves |
|---|---|
| `Base58Test` | encode/decode against the Bitcoin vector, a real mint round-trips to exactly 32 bytes, invalid characters and wrong lengths rejected |
| `TokenAddressExtractorTest` | raw mint, `solana:` pay link, swap deep link, token page path, `?mint=` parameter, whitespace; rejects WiFi QR, plain site, truncated address, empty input |
| `TokenReportParserTest` | parses a captured BONK response (verdict, five checks, authorities, raw lines, attribution), survives `{}` and explicit nulls |
| `FormatTest` | USD compaction, sub-cent prices without scientific notation, signed percentages, address shortening, pool age, token amounts |

---

## 4. APK build

```console
$ export ANDROID_HOME=/opt/android-sdk
$ ./gradlew assembleDebug --console=plain
> Task :app:packageDebug
> Task :app:assembleDebug
BUILD SUCCESSFUL in 1m 53s
39 actionable tasks: 1 executed, 38 up-to-date
```

```console
$ ls -la app/build/outputs/apk/debug/app-debug.apk
-rw-rw-r-- 1 ubuntu ubuntu 33938403 Dec 11 23:40 app/build/outputs/apk/debug/app-debug.apk

$ sha256sum app/build/outputs/apk/debug/app-debug.apk
f7ab28b2b3f17eeb9ee4c9c50b8b3a56447235f83dbfcfd60bd752dee729746f
```

- **32.4 MB**, debug-signed: installs on a device, but is not a store-signed release.
- Signature is present and verifiable (debug keystore, so it installs via `adb install` / a file
  manager, but it cannot be published as a store release):

```console
$ apksigner verify --print-certs app-debug.apk
V2 Signer: certificate DN: C=US, O=Android, CN=Android Debug
V2 Signer: certificate SHA-256 digest: 2db649e947ccf8a0a58d412ee422538c16546922e5c76771de39b1e11a07a22c
```

- `aapt dump badging`:

```console
package: name='com.scanbefore' versionCode='1' versionName='1.0' compileSdkVersion='37'
sdkVersion:'26'
targetSdkVersion:'37'
uses-permission: name='android.permission.INTERNET'
uses-permission: name='android.permission.CAMERA'
application-label:'ScanBefore'
```

- Mobile Wallet Adapter classes are really inside the artefact, not just in the source:

```console
$ unzip -p app-debug.apk "classes*.dex" | strings | grep -oE "Lcom/solana/mobilewalletadapter/clientlib/[A-Za-z]+;" | sort -u | head -8
Lcom/solana/mobilewalletadapter/clientlib/ActivityResultSender;
Lcom/solana/mobilewalletadapter/clientlib/AdapterOperations;
Lcom/solana/mobilewalletadapter/clientlib/AssociationDetails;
Lcom/solana/mobilewalletadapter/clientlib/AssociationScenarioProvider;
Lcom/solana/mobilewalletadapter/clientlib/Blockchain;
Lcom/solana/mobilewalletadapter/clientlib/ConnectionIdentity;
Lcom/solana/mobilewalletadapter/clientlib/DataModelsKt;
Lcom/solana/mobilewalletadapter/clientlib/DefaultTransactionParams;
```

- The sign-flow message is compiled in too:

```console
$ unzip -p app-debug.apk "classes*.dex" | strings | grep -E "ScanBefore watchlist|Signing proves you control"
ScanBefore watchlist
Signing proves you control this wallet. No transaction, no fee.
```

---

## 5. The Coingecko key is not in the APK

Two independent checks: a marker scan for the header names, and a byte scan for the **literal key
value** taken from the environment.

```console
$ ./gradlew verifyNoCoingeckoKey
> Task :app:verifyNoCoingeckoKey
OK: scanned app/build/outputs/apk/debug/app-debug.apk (32.4 MB) for
    [x-cg-pro-api-key, x-cg-demo-api-key, COINGECKO_API_KEY, key value] — nothing found
```

```console
$ unzip -p app/build/outputs/apk/debug/app-debug.apk "classes*.dex" | strings | grep -iE "x-cg-pro|cg-pro-api-key|COINGECKO_API_KEY"
(no output)
```

Independent Python scan over **every one of the 555 APK entries**:

```console
entries scanned: 555
hits: NONE
key bytes found in: NONE      # literal COINGECKO_API_KEY value from the environment
```

`verifyNoCoingeckoKey` exits non-zero (and fails the build) if either scan finds a hit.

---

## 6. Not tested on this machine (honest gaps)

| Gap | Why | What is verified instead |
|---|---|---|
| No runtime screenshots taken here | No emulator or Android device on this machine (no AVD, no KVM, `adb devices` empty) | APK builds, manifest/badging is valid, all logic covered by unit tests; a real device run was done separately — see §7 |
| Camera scan not exercised on this machine | Same | CameraX + ML Kit compiles into the APK; QR parsing is unit tested; real QR scans on a Seeker are recorded in §7 |
| Wallet connect/sign not executed here | Needs a wallet app on an Android device | MWA client compiles, its classes are in the APK; real connect + sign on a Seeker are recorded in §7 |
| Balance RPC not executed here | Needs a connected wallet | Standard `getTokenAccountsByOwner` call; failures render as "balance not readable" instead of crashing |

---

## 7. Device run on a real Seeker (12 Dec 2026)

Debug APK built against the hosted proxy `https://seeker.trademeg.xyz` (not the emulator default),
installed on a physical Solana Seeker. Screenshot: `docs/device-seeker-result.png`.

| Check | Result | Observed on the device |
|---|---|---|
| Wallet connect via MWA | **PASS** | Wallet panel shows `CONNECTED`, address `Ew4z...8RG7`, with a `Disconnect` action |
| Message sign (`signMessagesDetached`) | **PASS** | `Signed ✓ 3VQSjLzA...MAh6hHNq` plus the app's copy: "The signature proves you own this wallet — no transaction, no fee." |
| Token data through the proxy | **PASS** | BONK: liquidity $1,297,028, pool age 225 days, mint + freeze authority revoked, top-10 wallets 40% (amber), 24h sell pressure 57% across 9,803 trades (amber) |
| Attribution on screen | **PASS** | Footer renders "Data provided by Coingecko" and "On-chain data provided by GeckoTerminal" |
| Camera QR — raw mint | **PASS** | Opened BONK |
| Camera QR — `solana:` URI with `spl-token=` | **PASS** | Opened BONK |
| Camera QR — URL with `?mint=` | **PASS** | Opened BONK |
| Camera QR — non-token content | **PASS** | Rejected with "That is not a Solana token..."; no verdict was produced |

Still unproven after this run: the in-app Settings screen repointing the proxy URL at runtime,
Disconnect → reconnect, `assembleRelease` with R8 shrinking, and behaviour with a wallet app other
than the one used here.