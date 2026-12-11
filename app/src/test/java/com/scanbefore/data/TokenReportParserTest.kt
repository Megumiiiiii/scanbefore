package com.scanbefore.data

import com.scanbefore.model.CheckStatus
import com.scanbefore.model.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Parses a real proxy response captured from
 * GET /api/token/DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263 (BONK).
 */
class TokenReportParserTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/$name")) { "missing fixture $name" }
            .bufferedReader()
            .readText()

    @Test
    fun `parses the BONK fixture`() {
        val report = TokenReportParser.parse(fixture("bonk.json"))

        assertEquals("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263", report.address)
        assertEquals("Bonk", report.name)
        assertEquals(Verdict.CAUTION, report.verdict)
        assertEquals(5, report.checks.size)
        assertEquals("liquidity", report.checks.first().id)
        assertTrue(report.score in 0..100)
        assertTrue((report.liquidityUsd ?: 0.0) > 0.0)
        assertEquals(false, report.mintAuthority)
        assertEquals(false, report.freezeAuthority)
        assertNotNull(report.priceUsd)
        assertTrue(report.rawLines.any { it.first.startsWith("Pool") })
        assertTrue(report.rawLines.any { it.first.startsWith("Holder") })
        assertTrue(report.attribution.contains("Coingecko"))
        assertTrue(report.attribution.contains("GeckoTerminal"))
    }

    @Test
    fun `keeps every check status in the known set`() {
        val report = TokenReportParser.parse(fixture("bonk.json"))
        val allowed = CheckStatus.entries.toSet()
        assertTrue(report.checks.all { it.status in allowed })
        assertTrue(report.checks.all { it.headline.isNotBlank() })
        assertTrue(report.checks.all { it.detail.isNotBlank() })
    }

    @Test
    fun `survives an empty payload`() {
        val report = TokenReportParser.parse("{}")
        assertEquals("Unknown token", report.name)
        assertEquals(Verdict.UNKNOWN, report.verdict)
        assertTrue(report.checks.isEmpty())
        assertEquals(0, report.score)
    }

    @Test
    fun `survives null fields instead of crashing`() {
        val report = TokenReportParser.parse(
            """
            {
              "address": "So11111111111111111111111111111111111111112",
              "token": {"name": "Wrapped SOL", "symbol": "SOL", "priceUsd": null, "holders": null},
              "security": {
                "score": 44, "verdict": "danger", "headline": "High risk — walk away",
                "summary": "At least one signal matches a rug-pull pattern.",
                "action": "Biggest problem: almost no liquidity.",
                "checks": [{"id": "liquidity", "label": "Liquidity", "status": "bad", "headline": "Almost no liquidity", "detail": "$1 in total."}],
                "liquidityUsd": null, "mintAuthority": null, "freezeAuthority": true
              }
            }
            """.trimIndent(),
        )
        assertEquals(Verdict.DANGER, report.verdict)
        assertEquals(1, report.checks.size)
        assertEquals(CheckStatus.BAD, report.checks.first().status)
        assertEquals(null, report.priceUsd)
        assertEquals(true, report.freezeAuthority)
        assertEquals(null, report.mintAuthority)
    }
}
