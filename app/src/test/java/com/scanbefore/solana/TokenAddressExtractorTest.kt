package com.scanbefore.solana

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TokenAddressExtractorTest {

    private val mint = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"

    @Test
    fun `accepts a bare mint address`() {
        assertEquals(mint, TokenAddressExtractor.extract(mint))
    }

    @Test
    fun `accepts a solana pay transfer request`() {
        assertEquals(mint, TokenAddressExtractor.extract("solana:$mint?amount=1.5&label=Bonk"))
    }

    @Test
    fun `prefers spl-token mint over the recipient wallet`() {
        val recipient = "So11111111111111111111111111111111111111112"
        assertEquals(
            mint,
            TokenAddressExtractor.extract("solana:$recipient?amount=1&spl-token=$mint"),
        )
    }

    @Test
    fun `falls back to the recipient when spl-token is absent`() {
        val recipient = "So11111111111111111111111111111111111111112"
        assertEquals(recipient, TokenAddressExtractor.extract("solana:$recipient?amount=1"))
    }

    @Test
    fun `accepts a swap deep link`() {
        assertEquals(mint, TokenAddressExtractor.extract("https://jup.ag/swap/SOL-$mint"))
    }

    @Test
    fun `accepts a token page path`() {
        assertEquals(mint, TokenAddressExtractor.extract("https://example.org/token/$mint?ref=qr"))
    }

    @Test
    fun `prefers an explicit mint query parameter`() {
        val url = "https://example.org/launch?mint=$mint&utm_source=poster"
        assertEquals(mint, TokenAddressExtractor.extract(url))
    }

    @Test
    fun `trims whitespace and newlines from a paste`() {
        assertEquals(mint, TokenAddressExtractor.extract("  $mint\n"))
    }

    @Test
    fun `rejects a wifi qr code`() {
        assertNull(TokenAddressExtractor.extract("WIFI:S:MyNetwork;T:WPA;P:hunter2;;"))
    }

    @Test
    fun `rejects a plain website`() {
        assertNull(TokenAddressExtractor.extract("https://solana.com"))
    }

    @Test
    fun `rejects empty input`() {
        assertNull(TokenAddressExtractor.extract(null))
        assertNull(TokenAddressExtractor.extract(""))
        assertNull(TokenAddressExtractor.extract("   "))
    }

    @Test
    fun `rejects a truncated address`() {
        assertNull(TokenAddressExtractor.extract("DezXAZ8z7PnrnRJjz3wXBoRgixCa6"))
    }
}
