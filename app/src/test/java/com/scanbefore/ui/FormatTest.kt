package com.scanbefore.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {

    @Test
    fun `compacts large dollar amounts`() {
        assertEquals("$1.30M", formatUsdCompact(1_299_417.18))
        assertEquals("$382.9K", formatUsdCompact(382_891.64))
        assertEquals("$1.62B", formatUsdCompact(1_620_137_772.0))
        assertEquals("$42", formatUsdCompact(42.4))
    }

    @Test
    fun `prints tiny prices without scientific notation`() {
        val text = formatPrice(0.00000184528)
        assertTrue(text.startsWith("$0.0000018"))
        assertEquals("$12.34", formatPrice(12.34))
        assertEquals("$1,234", formatPrice(1234.0))
    }

    @Test
    fun `formats percentages with a sign`() {
        assertEquals("+4.20%", formatPercent(4.2))
        assertEquals("-1.74%", formatPercent(-1.74))
        assertEquals("—", formatPercent(null))
    }

    @Test
    fun `shortens addresses for display`() {
        assertEquals("DezX…B263", shortAddress("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"))
        assertEquals("abc", shortAddress("abc"))
    }

    @Test
    fun `formats pool age`() {
        assertEquals("7mo", formatAge(224.6))
        assertEquals("7mo", formatAge(210.0))
        assertEquals("1y 0mo", formatAge(365.0))
        assertEquals("44d", formatAge(44.0))
        assertEquals("—", formatAge(null))
    }

    @Test
    fun `formats token amounts by magnitude`() {
        assertEquals("1,234.50", formatTokenAmount(1234.5))
        assertEquals("0.000123", formatTokenAmount(0.000123))
        assertEquals("2,000,000", formatTokenAmount(2_000_000.0))
    }
}
