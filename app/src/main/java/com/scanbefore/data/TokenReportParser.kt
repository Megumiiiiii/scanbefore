package com.scanbefore.data

import com.scanbefore.model.CheckStatus
import com.scanbefore.model.SecurityCheck
import com.scanbefore.model.TokenReport
import com.scanbefore.model.Verdict
import org.json.JSONArray
import org.json.JSONObject

/**
 * Turns the proxy's JSON contract into the UI model.
 *
 * Every field is optional on purpose: a token with no pool or no holder data
 * must still render, with an "unknown" row instead of a crash.
 */
object TokenReportParser {

    fun parse(json: String): TokenReport {
        val root = JSONObject(json)
        val token = root.optJSONObject("token") ?: JSONObject()
        val security = root.optJSONObject("security") ?: JSONObject()

        return TokenReport(
            address = root.optString("address"),
            name = token.optString("name", "Unknown token").ifBlank { "Unknown token" },
            symbol = token.optString("symbol", "???").ifBlank { "???" },
            imageUrl = token.optStringOrNull("imageUrl"),
            priceUsd = token.optDoubleOrNull("priceUsd"),
            change24h = token.optDoubleOrNull("change24h"),
            marketCapUsd = token.optDoubleOrNull("marketCapUsd"),
            volume24hUsd = token.optDoubleOrNull("volume24hUsd"),
            holders = token.optLongOrNull("holders"),
            gtScore = token.optDoubleOrNull("gtScore"),
            score = security.optInt("score", 0),
            verdict = parseVerdict(security.optString("verdict", "")),
            headline = security.optString("headline", "No verdict"),
            summary = security.optString("summary", ""),
            action = security.optString("action", ""),
            checks = parseChecks(security.optJSONArray("checks")),
            liquidityUsd = security.optDoubleOrNull("liquidityUsd"),
            poolAgeDays = security.optDoubleOrNull("poolAgeDays"),
            primaryPool = security.optStringOrNull("primaryPool"),
            mintAuthority = security.optBooleanOrNull("mintAuthority"),
            freezeAuthority = security.optBooleanOrNull("freezeAuthority"),
            top10HolderPct = security.optDoubleOrNull("top10HolderPct"),
            sellPressurePct = security.optDoubleOrNull("sellPressure24hPct"),
            trades24h = security.optLongOrNull("trades24h"),
            rawLines = parseRawLines(root.optJSONObject("raw")),
            attribution = root.optString(
                "attribution",
                "Data provided by Coingecko · On-chain data provided by GeckoTerminal",
            ),
            fetchedAt = security.optStringOrNull("fetchedAt")
                ?: root.optJSONObject("raw")?.optString("timestamp").orEmpty(),
        )
    }

    private fun parseVerdict(value: String): Verdict = when (value.lowercase()) {
        "safe" -> Verdict.SAFE
        "caution" -> Verdict.CAUTION
        "danger" -> Verdict.DANGER
        else -> Verdict.UNKNOWN
    }

    private fun parseChecks(array: JSONArray?): List<SecurityCheck> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            SecurityCheck(
                id = item.optString("id"),
                label = item.optString("label"),
                status = when (item.optString("status").lowercase()) {
                    "good" -> CheckStatus.GOOD
                    "warn" -> CheckStatus.WARN
                    "bad" -> CheckStatus.BAD
                    else -> CheckStatus.UNKNOWN
                },
                headline = item.optString("headline"),
                detail = item.optString("detail"),
            )
        }
    }

    /** Flattens the raw block into readable key/value lines for the "evidence" drawer. */
    private fun parseRawLines(raw: JSONObject?): List<Pair<String, String>> {
        if (raw == null) return emptyList()
        val lines = mutableListOf<Pair<String, String>>()

        raw.optJSONArray("topPools")?.let { pools ->
            for (i in 0 until pools.length()) {
                val pool = pools.optJSONObject(i) ?: continue
                val name = pool.optString("name", "Pool ${i + 1}")
                val reserve = pool.optDoubleOrNull("reserveUsd")
                val created = pool.optStringOrNull("createdAt") ?: "unknown"
                lines += "Pool · $name" to "${formatUsd(reserve)} since ${created.take(10)}"
            }
        }

        raw.optJSONArray("topHolders")?.let { holders ->
            for (i in 0 until holders.length()) {
                val holder = holders.optJSONObject(i) ?: continue
                val address = holder.optString("address")
                val pct = holder.optDoubleOrNull("percentage") ?: 0.0
                lines += "Holder #${holder.optInt("rank", i + 1)}" to "${shortAddress(address)} · ${"%.2f".format(pct)}%"
            }
        }

        raw.optJSONObject("gtScoreDetails")?.let { details ->
            val parts = details.keys().asSequence().mapNotNull { key ->
                details.optDoubleOrNull(key)?.let { "$key ${"%.0f".format(it)}" }
            }.toList()
            if (parts.isNotEmpty()) lines += "GT score breakdown" to parts.joinToString(" · ")
        }

        raw.optDoubleOrNull("poolCount")?.let { lines += "Pools found" to it.toInt().toString() }
        raw.optStringOrNull("isHoneypot")?.let { lines += "Honeypot flag" to it }
        raw.optStringOrNull("timestamp")?.let { lines += "Fetched at" to it }
        return lines
    }

    private fun shortAddress(address: String?): String {
        if (address.isNullOrBlank() || address.length < 10) return address.orEmpty()
        return "${address.take(4)}…${address.takeLast(4)}"
    }

    private fun formatUsd(value: Double?): String {
        if (value == null) return "unknown"
        return when {
            value >= 1_000_000 -> "$${"%.1f".format(value / 1_000_000)}M"
            value >= 1_000 -> "$${"%.1f".format(value / 1_000)}K"
            else -> "$${"%.0f".format(value)}"
        }
    }
}

internal fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val value = optString(key)
    return value.ifBlank { null }
}

internal fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val value = optDouble(key, Double.NaN)
    return if (value.isNaN()) null else value
}

internal fun JSONObject.optLongOrNull(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    val value = optLong(key, Long.MIN_VALUE)
    return if (value == Long.MIN_VALUE) null else value
}

internal fun JSONObject.optBooleanOrNull(key: String): Boolean? {
    if (!has(key) || isNull(key)) return null
    return optBoolean(key)
}
