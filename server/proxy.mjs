#!/usr/bin/env node
/**
 * ScanBefore — Coingecko proxy + verdict engine.
 *
 * The Android app never sees the Coingecko key. It calls this service, which:
 *   1. fetches the five Coingecko endpoints we need for a token,
 *   2. reduces them to a small, stable JSON contract,
 *   3. turns the numbers into a human verdict (safe / caution / danger).
 *
 * Run:  COINGECKO_API_KEY=... node server/proxy.mjs
 */

import http from 'node:http';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const PORT = Number(process.env.PORT || 8787);
const HOST = process.env.HOST || '0.0.0.0';
const API_KEY = process.env.COINGECKO_API_KEY || '';
const BASE = process.env.COINGECKO_BASE || 'https://pro-api.coingecko.com/api/v3';
const CACHE_TTL_MS = Number(process.env.CACHE_TTL_MS || 45_000);
const RATE_LIMIT_PER_MIN = Number(process.env.RATE_LIMIT_PER_MIN || 500);

if (!API_KEY) {
  console.error('[scanbefore] COINGECKO_API_KEY is not set. Export it before starting (see .env.example).');
  process.exit(1);
}

/* ------------------------------------------------------------------ */
/* tiny cache + polite rate limiting                                   */
/* ------------------------------------------------------------------ */

const cache = new Map(); // address -> { expires, body }
const rateBuckets = new Map(); // ip -> { windowStart, count }
let globalWindow = { start: Date.now(), count: 0 };

function rateLimited(ip) {
  const now = Date.now();
  if (now - globalWindow.start >= 60_000) globalWindow = { start: now, count: 0 };
  if (globalWindow.count >= RATE_LIMIT_PER_MIN) return true;
  globalWindow.count += 1;

  const bucket = rateBuckets.get(ip) || { start: now, count: 0 };
  if (now - bucket.start >= 60_000) {
    bucket.start = now;
    bucket.count = 0;
  }
  bucket.count += 1;
  rateBuckets.set(ip, bucket);
  return bucket.count > 120; // one client may not starve the rest
}

/* ------------------------------------------------------------------ */
/* Coingecko calls                                                     */
/* ------------------------------------------------------------------ */

class UpstreamError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function cg(pathname) {
  const url = `${BASE}${pathname}`;
  let res;
  try {
    res = await fetch(url, {
      headers: { 'x-cg-pro-api-key': API_KEY, accept: 'application/json' },
      signal: AbortSignal.timeout(15_000),
    });
  } catch (err) {
    throw new UpstreamError(504, `Coingecko unreachable: ${err.name}`);
  }
  if (res.status === 401 || res.status === 403) throw new UpstreamError(502, 'Coingecko rejected the server key');
  if (res.status === 404) throw new UpstreamError(404, 'Token not found on Coingecko');
  if (res.status === 429) throw new UpstreamError(429, 'Coingecko rate limit reached, try again in a minute');
  if (!res.ok) throw new UpstreamError(502, `Coingecko returned ${res.status}`);
  return res.json();
}

const num = (v) => {
  const n = typeof v === 'number' ? v : parseFloat(v);
  return Number.isFinite(n) ? n : null;
};

/** Oldest pool = the pool that actually bootstrapped liquidity. */
function pickPrimaryPool(pools) {
  const usable = (pools || []).filter((p) => p && p.attributes);
  if (!usable.length) return null;
  return usable
    .slice()
    .sort((a, b) => num(b.attributes.reserve_in_usd || 0) - num(a.attributes.reserve_in_usd || 0))[0];
}

function pickOldestPool(pools) {
  const usable = (pools || []).filter((p) => p?.attributes?.pool_created_at);
  if (!usable.length) return null;
  return usable
    .slice()
    .sort((a, b) => Date.parse(a.attributes.pool_created_at) - Date.parse(b.attributes.pool_created_at))[0];
}

const normalise = (value) => String(value || '').toLowerCase().replace(/[^a-z0-9]/g, '');

/**
 * A token's `top_pools` are pools it trades in — which, for a heavily quoted
 * asset like SOL, are other tokens' pools (e.g. "MONERO / SOL"). Judging those
 * as if they were this token's own market produces nonsense, so we only trust
 * pools whose base side is this token.
 */
function ownPools(pools, symbol, name) {
  const wanted = new Set([normalise(symbol), normalise(name)].filter(Boolean));
  return (pools || []).filter((p) => {
    const base = normalise(String(p?.attributes?.name || '').split('/')[0]);
    return wanted.has(base);
  });
}

function ageInDays(iso) {
  if (!iso) return null;
  const t = Date.parse(iso);
  if (!Number.isFinite(t)) return null;
  return Math.max(0, (Date.now() - t) / 86_400_000);
}

/**
 * 24h buy/sell pressure.
 *
 * Primary source: the pool `transactions.h24` counters that come back with
 * `?include=top_pools` — these cover the full 24 hours for every pool.
 * Fallback: tally the latest trades page (300 trades, may cover < 24h).
 */
function sellPressure(pools, trades, nowMs) {
  let buys = 0;
  let sells = 0;
  let buyVol = 0;
  let sellVol = 0;
  let fromPools = false;

  for (const p of pools || []) {
    const tx = p?.attributes?.transactions?.h24;
    if (!tx) continue;
    buys += num(tx.buys) ?? 0;
    sells += num(tx.sells) ?? 0;
    buyVol += num(p.attributes.volume_usd?.h24) ?? 0; // total pool volume, direction unknown
    fromPools = true;
  }

  let counted = 0;
  if (!fromPools) {
    for (const t of trades || []) {
      const a = t?.attributes;
      if (!a) continue;
      const ts = Date.parse(a.block_timestamp || '');
      if (!Number.isFinite(ts) || nowMs - ts > 86_400_000) continue;
      const v = num(a.volume_in_usd) ?? 0;
      if (a.kind === 'buy') {
        buys += 1;
        buyVol += v;
      } else if (a.kind === 'sell') {
        sells += 1;
        sellVol += v;
      }
      counted += 1;
    }
  }

  const total = buys + sells;
  return {
    buys,
    sells,
    tradeCount: total,
    buyVolumeUsd: fromPools ? null : buyVol,
    sellVolumeUsd: fromPools ? null : sellVol,
    sample: fromPools ? '24h' : 'last-300-trades',
    sellSharePct: total > 0 ? (sells / total) * 100 : null,
  };
}

/* ------------------------------------------------------------------ */
/* verdict engine                                                      */
/* ------------------------------------------------------------------ */

const GOOD = 'good';
const WARN = 'warn';
const BAD = 'bad';
const UNKNOWN = 'unknown';

function check(id, label, status, headline, detail, weight) {
  return { id, label, status, headline, detail, weight };
}

function buildVerdict(input) {
  const {
    liquidityUsd,
    poolAgeDays,
    poolName,
    hasOwnPool,
    mintAuthority,
    freezeAuthority,
    top10Pct,
    topHolderPct,
    holders,
    sell,
    priceChange24h,
  } = input;

  const checks = [];

  // 1. Liquidity -------------------------------------------------------
  let liqStatus = UNKNOWN;
  let liqHeadline = 'No pool data';
  let liqDetail = 'Coingecko has no pool for this mint, so nobody may be able to trade it.';
  if (liquidityUsd != null) {
    if (liquidityUsd >= 250_000) {
      liqStatus = GOOD;
      liqHeadline = 'Deep enough to trade';
      liqDetail = `About $${Math.round(liquidityUsd).toLocaleString('en-US')} sits in the pools. A normal-size buy or sell will not move the price much.`;
    } else if (liquidityUsd >= 50_000) {
      liqStatus = WARN;
      liqHeadline = 'Thin, but tradable';
      liqDetail = `Only about $${Math.round(liquidityUsd).toLocaleString('en-US')} of liquidity. Size your order carefully — a few thousand dollars can swing the price.`;
    } else {
      liqStatus = BAD;
      liqHeadline = 'Almost no liquidity';
      liqDetail = `About $${Math.round(liquidityUsd).toLocaleString('en-US')} in total. You may not be able to sell what you buy.`;
    }
  }
  checks.push(check('liquidity', 'Liquidity', liqStatus, liqHeadline, liqDetail, 30));

  // 2. Pool age --------------------------------------------------------
  let ageStatus = UNKNOWN;
  let ageHeadline = 'Pool age unknown';
  let ageDetail = hasOwnPool === false
    ? 'Coingecko lists no pool where this token is the base asset, so we cannot vouch for its market.'
    : 'Coingecko did not return a creation date for the main pool.';
  if (poolAgeDays != null) {
    const days = Math.floor(poolAgeDays);
    if (poolAgeDays >= 30) {
      ageStatus = GOOD;
      ageHeadline = `Pool is ${days} days old`;
      ageDetail = `${poolName || 'The main pool'} has survived its first month. Most rug pulls die in the first week.`;
    } else if (poolAgeDays >= 7) {
      ageStatus = WARN;
      ageHeadline = `Pool is only ${days} days old`;
      ageDetail = 'Young pool. Early liquidity can still be pulled by the deployer.';
    } else {
      ageStatus = BAD;
      ageHeadline = `Pool is ${Math.max(1, days)} day${days === 1 ? '' : 's'} old`;
      ageDetail = 'Brand new pool. This is the shape of most rug pulls — wait for it to age.';
    }
  }
  checks.push(check('pool_age', 'Pool age', ageStatus, ageHeadline, ageDetail, 20));

  // 3. Mint / freeze power --------------------------------------------
  let authStatus = UNKNOWN;
  let authHeadline = 'Contract powers unknown';
  let authDetail = 'Coingecko did not report mint and freeze authority for this mint.';
  if (mintAuthority != null || freezeAuthority != null) {
    const canMint = mintAuthority === true;
    const canFreeze = freezeAuthority === true;
    if (!canMint && !canFreeze) {
      authStatus = GOOD;
      authHeadline = 'Nobody can print or freeze';
      authDetail = 'Mint authority and freeze authority are both revoked. Supply is fixed and your wallet cannot be frozen.';
    } else if (canMint && canFreeze) {
      authStatus = BAD;
      authHeadline = 'Team can print and freeze';
      authDetail = 'The deployer can mint unlimited new tokens (diluting you) and freeze your wallet so you cannot sell.';
    } else if (canMint) {
      authStatus = BAD;
      authHeadline = 'Team can still print tokens';
      authDetail = 'Mint authority is live: the deployer can create more supply at any moment and dump it on you.';
    } else {
      authStatus = WARN;
      authHeadline = 'Team can freeze wallets';
      authDetail = 'Freeze authority is live: the deployer can block specific wallets from selling.';
    }
  }
  checks.push(check('authority', 'Mint & freeze power', authStatus, authHeadline, authDetail, 30));

  // 4. Holder concentration -------------------------------------------
  let holdStatus = UNKNOWN;
  let holdHeadline = 'Holder spread unknown';
  let holdDetail = 'Coingecko did not return holder distribution for this mint.';
  if (top10Pct != null) {
    const pct = Math.round(top10Pct);
    if (top10Pct <= 25) {
      holdStatus = GOOD;
      holdHeadline = `Top 10 wallets hold ${pct}%`;
      holdDetail = 'Ownership is spread out. No small group can dump on you in one go.';
    } else if (top10Pct <= 50) {
      holdStatus = WARN;
      holdHeadline = `Top 10 wallets hold ${pct}%`;
      holdDetail = `A handful of wallets control ${pct}% of supply. One of them selling is a big red candle.`;
    } else {
      holdStatus = BAD;
      holdHeadline = `Top 10 wallets hold ${pct}%`;
      holdDetail = 'Most of the supply sits in just 10 wallets. They can exit into your buy.';
    }
    if (topHolderPct != null && topHolderPct >= 15) {
      holdDetail += ` The largest single wallet holds ${Math.round(topHolderPct)}%.`;
      if (holdStatus === GOOD) holdStatus = WARN;
    }
    // Hundreds of thousands of holders concentrate in exchange and protocol
    // wallets. That is a different risk from ten friends holding 60%.
    if (holders != null && holders >= 50_000 && holdStatus === BAD) {
      holdStatus = WARN;
      holdDetail += ' With this many holders, most of those wallets are exchanges and protocols rather than one team.';
    }
  }
  checks.push(check('holders', 'Holder concentration', holdStatus, holdHeadline, holdDetail, 20));

  // 5. Sell pressure ---------------------------------------------------
  let sellStatus = UNKNOWN;
  let sellHeadline = 'Sell pressure unknown';
  let sellDetail = 'No trades were reported in the last 24 hours, so there is nothing to compare.';
  if (sell?.sellSharePct != null) {
    const pct = Math.round(sell.sellSharePct);
    const sample = sell.tradeCount;
    const window = sell.sample === '24h' ? 'the last 24 hours' : 'the last 300 trades';
    if (pct <= 50) {
      sellStatus = GOOD;
      sellHeadline = `Buyers are in control (${pct}% sells)`;
      sellDetail = `Across ${sample.toLocaleString('en-US')} trades in ${window}, buys outnumbered sells.`;
    } else if (pct <= 65) {
      sellStatus = WARN;
      sellHeadline = `Sellers are ahead (${pct}% sells)`;
      sellDetail = `Sells are slightly heavier than buys across ${sample.toLocaleString('en-US')} trades in ${window}.`;
    } else {
      sellStatus = BAD;
      sellHeadline = `Heavy selling (${pct}% sells)`;
      sellDetail = `${pct}% of ${sample.toLocaleString('en-US')} trades in ${window} were sells. Holders are exiting faster than buyers arrive.`;
    }
    if (priceChange24h != null && priceChange24h <= -20) {
      sellDetail += ` Price is down ${Math.abs(Math.round(priceChange24h))}% in 24h.`;
      if (sellStatus === GOOD) sellStatus = WARN;
    }
  }
  checks.push(check('sell_pressure', '24h sell pressure', sellStatus, sellHeadline, sellDetail, 20));

  // Score: start at 100, remove each check's weight by severity.
  let score = 100;
  for (const c of checks) {
    if (c.status === BAD) score -= c.weight;
    else if (c.status === WARN) score -= c.weight * 0.45;
    else if (c.status === UNKNOWN) score -= c.weight * 0.25;
  }
  score = Math.max(0, Math.min(100, Math.round(score)));

  let verdict = 'safe';
  if (checks.some((c) => c.status === BAD) || score < 45) verdict = 'danger';
  else if (checks.some((c) => c.status === WARN) || score < 80) verdict = 'caution';

  const headline =
    verdict === 'safe'
      ? 'Looks safe to trade'
      : verdict === 'caution'
        ? 'Trade with care'
        : 'High risk — walk away';

  const summary =
    verdict === 'safe'
      ? 'Liquidity, ownership and contract powers all check out. Still do your own research.'
      : verdict === 'caution'
        ? 'Nothing screams scam, but at least one signal deserves a second look before you buy.'
        : 'At least one signal matches a known rug-pull pattern. Do not ape in.';

  // Human "what to do" line, based on the worst signal.
  const worst = checks.find((c) => c.status === BAD) || checks.find((c) => c.status === WARN);
  const action =
    worst == null
      ? 'You can size a normal position. Keep a stop in mind.'
      : worst.status === BAD
        ? `Biggest problem: ${worst.headline.toLowerCase()}.`
        : `Watch out: ${worst.headline.toLowerCase()}.`;

  return { score, verdict, headline, summary, action, checks };
}

/* ------------------------------------------------------------------ */
/* data assembly                                                       */
/* ------------------------------------------------------------------ */

const BASE58 = /^[1-9A-HJ-NP-Za-km-z]{32,44}$/;

async function buildTokenPayload(address) {
  const [info, token, holders, price, trades] = await Promise.all([
    cg(`/onchain/networks/solana/tokens/${address}/info`),
    cg(`/onchain/networks/solana/tokens/${address}?include=top_pools`),
    cg(`/onchain/networks/solana/tokens/${address}/top_holders`).catch(() => null),
    cg(`/onchain/simple/networks/solana/token_price/${address}?include_24hr_price_change=true&include_market_cap=true`).catch(
      () => null,
    ),
    cg(`/onchain/networks/solana/tokens/${address}/trades?trade_volume_in_usd_greater_than=0`).catch(() => null),
  ]);

  const ia = info?.data?.attributes || {};
  const ta = token?.data?.attributes || {};
  const allPools = (token?.included || []).filter((i) => i.type === 'pool');
  const pools = ownPools(allPools, ia.symbol || ta.symbol, ia.name || ta.name);
  const primary = pickPrimaryPool(pools);
  const oldest = pickOldestPool(pools);

  const poolAgeDays = ageInDays(oldest?.attributes?.pool_created_at);
  const liquidityUsd = num(ta.total_reserve_in_usd) ?? num(primary?.attributes?.reserve_in_usd);

  // Sell pressure window anchored on the newest trade, not the local clock.
  const tradeList = trades?.data || [];
  const newest = tradeList.reduce((acc, t) => {
    const ts = Date.parse(t?.attributes?.block_timestamp || '');
    return Number.isFinite(ts) && ts > acc ? ts : acc;
  }, 0);
  const sell = sellPressure(pools, tradeList, newest || Date.now());

  // Holder concentration: prefer the top_holders list, fall back to info distribution.
  const holderRows = holders?.data?.attributes?.holders || [];
  let top10Pct = null;
  let topHolderPct = null;
  if (holderRows.length) {
    top10Pct = holderRows.slice(0, 10).reduce((s, h) => s + (num(h.percentage) ?? 0), 0);
    topHolderPct = num(holderRows[0]?.percentage);
  }
  if (top10Pct == null) top10Pct = num(ia?.holders?.distribution_percentage?.top_10);
  if (topHolderPct == null && holderRows.length === 0) {
    topHolderPct = num(ia?.holders?.distribution_percentage?.top_1);
  }

  const priceAttrs = price?.data?.attributes || {};
  const priceUsd = num(priceAttrs.token_prices?.[address]) ?? num(ta.price_usd);
  const change24h =
    num(priceAttrs.h24_price_change_percentage?.[address]) ??
    num(primary?.attributes?.price_change_percentage?.h24);

  const mintAuthority = ia.mint_authority == null ? null : ia.mint_authority !== 'no';
  const freezeAuthority = ia.freeze_authority == null ? null : ia.freeze_authority !== 'no';

  const verdict = buildVerdict({
    liquidityUsd,
    poolAgeDays,
    poolName: oldest?.attributes?.name || primary?.attributes?.name,
    hasOwnPool: pools.length > 0,
    mintAuthority,
    freezeAuthority,
    top10Pct,
    topHolderPct,
    holders: ia?.holders?.count,
    sell,
    priceChange24h: change24h,
  });

  return {
    address,
    token: {
      name: ia.name || ta.name || 'Unknown token',
      symbol: ia.symbol || ta.symbol || '???',
      imageUrl: ia.image_url || ta.image_url || null,
      priceUsd,
      change24h,
      marketCapUsd: num(priceAttrs.market_cap_usd?.[address]) ?? num(ta.market_cap_usd),
      volume24hUsd: num(ta.volume_usd?.h24),
      holders: ia?.holders?.count ?? null,
      gtScore: num(ia.gt_score),
      decimals: ia.decimals ?? ta.decimals ?? null,
    },
    security: {
      ...verdict,
      liquidityUsd,
      primaryPool: primary?.attributes?.name || null,
      oldestPool: oldest?.attributes?.name || null,
      dedicatedPool: pools.length > 0,
      poolCreatedAt: oldest?.attributes?.pool_created_at || null,
      poolAgeDays,
      mintAuthority,
      freezeAuthority,
      top10HolderPct: top10Pct,
      topHolderPct,
      sellPressure24hPct: sell.sellSharePct,
      buys24h: sell.buys,
      sells24h: sell.sells,
      sellPressureSample: sell.sample,
      buyVolume24hUsd: sell.buyVolumeUsd,
      sellVolume24hUsd: sell.sellVolumeUsd,
      trades24h: sell.tradeCount,
    },
    raw: {
      poolCount: allPools.length,
      topPools: pools.slice(0, 3).map((p) => ({
        name: p.attributes?.name,
        address: p.attributes?.address,
        reserveUsd: num(p.attributes?.reserve_in_usd),
        createdAt: p.attributes?.pool_created_at,
      })),
      topHolders: holderRows.slice(0, 10).map((h) => ({
        rank: h.rank,
        address: h.address,
        label: h.label,
        percentage: num(h.percentage),
      })),
      holdersFromInfo: ia?.holders || null,
      gtScoreDetails: ia?.gt_score_details || null,
      isHoneypot: ia?.is_honeypot ?? null,
      timestamp: new Date().toISOString(),
    },
    sources: [
      { name: 'Coingecko', label: 'Token info, holders, price', provider: 'Coingecko API' },
      { name: 'GeckoTerminal', label: 'Pools, liquidity, trades', provider: 'On-chain data provided by GeckoTerminal' },
    ],
    attribution: 'Data provided by Coingecko · On-chain data provided by GeckoTerminal',
  };
}

async function getToken(address) {
  const hit = cache.get(address);
  if (hit && hit.expires > Date.now()) return { body: hit.body, cached: true };
  const body = await buildTokenPayload(address);
  cache.set(address, { body, expires: Date.now() + CACHE_TTL_MS });
  return { body, cached: false };
}

/* ------------------------------------------------------------------ */
/* HTTP                                                                */
/* ------------------------------------------------------------------ */

const here = path.dirname(fileURLToPath(import.meta.url));

function send(res, status, body, headers = {}) {
  const payload = typeof body === 'string' ? body : JSON.stringify(body);
  res.writeHead(status, {
    'content-type': typeof body === 'string' ? 'text/html; charset=utf-8' : 'application/json; charset=utf-8',
    'cache-control': 'no-store',
    'access-control-allow-origin': '*',
    ...headers,
  });
  res.end(payload);
}

const server = http.createServer(async (req, res) => {
  const ip = req.socket.remoteAddress || 'unknown';
  const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);

  if (req.method === 'OPTIONS') return send(res, 204, '');

  if (rateLimited(ip)) {
    return send(res, 429, { error: 'rate_limited', message: 'Too many requests. Slow down a little.' });
  }

  if (url.pathname === '/health') {
    return send(res, 200, { ok: true, uptimeSec: Math.round(process.uptime()), cacheEntries: cache.size });
  }

  const match = url.pathname.match(/^\/api\/token\/([^/]+)$/);
  if (match) {
    const address = decodeURIComponent(match[1]).trim();
    if (!BASE58.test(address)) {
      return send(res, 400, {
        error: 'invalid_address',
        message: 'That does not look like a Solana token mint (base58, 32-44 characters).',
      });
    }
    try {
      const { body, cached } = await getToken(address);
      return send(res, 200, body, { 'x-cache': cached ? 'hit' : 'miss' });
    } catch (err) {
      const status = err instanceof UpstreamError ? err.status : 500;
      return send(res, status, {
        error: status === 404 ? 'token_not_found' : 'upstream_error',
        message: err.message || 'Could not read this token right now.',
      });
    }
  }

  if (url.pathname === '/' || url.pathname === '/preview') {
    try {
      const html = await readFile(path.join(here, 'public', 'preview.html'), 'utf8');
      return send(res, 200, html);
    } catch {
      return send(res, 200, '<h1>ScanBefore proxy</h1><p>GET /api/token/&lt;mint&gt;</p>');
    }
  }

  return send(res, 404, { error: 'not_found' });
});

server.listen(PORT, HOST, () => {
  console.log(`[scanbefore] proxy listening on http://${HOST}:${PORT}`);
  console.log(`[scanbefore] Coingecko base: ${BASE}`);
  console.log(`[scanbefore] key loaded from environment: ${API_KEY ? 'yes' : 'NO'}`);
});
