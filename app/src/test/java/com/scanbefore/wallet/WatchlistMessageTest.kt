package com.scanbefore.wallet

import com.scanbefore.model.CheckStatus
import com.scanbefore.model.SecurityCheck
import com.scanbefore.model.TokenReport
import com.scanbefore.model.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * The sign flow is only real if the bytes handed to the wallet come from the
 * report the user is looking at. This pins that contract.
 */
class WatchlistMessageTest {

    @Test
    fun `message is built from the scanned token, never empty`() {
        val message = WatchlistMessage.build(report(), Instant.parse("2026-12-12T00:00:00Z"))

        assertTrue(message.isNotBlank())
        assertTrue(message.contains("Token: BONK (DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263)"))
        assertTrue(message.contains("Verdict at scan time: caution · score 82/100"))
        assertTrue(message.contains("Issued: 2026-12-12T00:00:00Z"))
        assertTrue(message.contains("No transaction, no fee."))
        assertEquals("ScanBefore watchlist", message.lines().first())
    }

    private fun report() = TokenReport(
        address = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
        name = "Bonk",
        symbol = "BONK",
        imageUrl = null,
        priceUsd = 0.0000018,
        change24h = 0.8,
        marketCapUsd = 160_000_000.0,
        volume24hUsd = 300_000.0,
        holders = 1_000_000,
        gtScore = 54.0,
        score = 82,
        verdict = Verdict.CAUTION,
        headline = "Trade with care",
        summary = "Nothing screams scam.",
        action = "Watch out: top 10 wallets hold 40%.",
        checks = listOf(
            SecurityCheck("holders", "Holder concentration", CheckStatus.WARN, "Top 10 hold 40%", "…"),
        ),
        liquidityUsd = 1_300_000.0,
        poolAgeDays = 224.0,
        primaryPool = "Bonk / SOL",
        mintAuthority = false,
        freezeAuthority = false,
        top10HolderPct = 40.4,
        sellPressurePct = 53.5,
        trades24h = 11_497,
        rawLines = emptyList(),
        attribution = "Data provided by Coingecko",
        fetchedAt = "2026-12-11T16:34:48Z",
    )
}
