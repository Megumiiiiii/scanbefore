package com.scanbefore.model

enum class Verdict { SAFE, CAUTION, DANGER, UNKNOWN }

enum class CheckStatus { GOOD, WARN, BAD, UNKNOWN }

data class SecurityCheck(
    val id: String,
    val label: String,
    val status: CheckStatus,
    val headline: String,
    val detail: String,
)

data class TokenReport(
    val address: String,
    val name: String,
    val symbol: String,
    val imageUrl: String?,
    val priceUsd: Double?,
    val change24h: Double?,
    val marketCapUsd: Double?,
    val volume24hUsd: Double?,
    val holders: Long?,
    val gtScore: Double?,
    val score: Int,
    val verdict: Verdict,
    val headline: String,
    val summary: String,
    val action: String,
    val checks: List<SecurityCheck>,
    val liquidityUsd: Double?,
    val poolAgeDays: Double?,
    val primaryPool: String?,
    val mintAuthority: Boolean?,
    val freezeAuthority: Boolean?,
    val top10HolderPct: Double?,
    val sellPressurePct: Double?,
    val trades24h: Long?,
    val rawLines: List<Pair<String, String>>,
    val attribution: String,
    val fetchedAt: String,
) {
    val worstCheck: SecurityCheck?
        get() = checks.firstOrNull { it.status == CheckStatus.BAD }
            ?: checks.firstOrNull { it.status == CheckStatus.WARN }
}
