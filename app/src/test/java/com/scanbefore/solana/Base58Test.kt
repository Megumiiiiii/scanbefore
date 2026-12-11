package com.scanbefore.solana

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Base58Test {

    @Test
    fun `encodes the bitcoin reference vector`() {
        assertEquals("StV1DL6CwTryKyV", Base58.encode("hello world".toByteArray()))
    }

    @Test
    fun `decodes the bitcoin reference vector`() {
        assertEquals("hello world", String(Base58.decode("StV1DL6CwTryKyV")!!))
    }

    @Test
    fun `round trips a real solana mint`() {
        val mint = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
        val bytes = Base58.decode(mint)!!
        assertEquals(32, bytes.size)
        assertEquals(mint, Base58.encode(bytes))
    }

    @Test
    fun `rejects characters outside the alphabet`() {
        assertNull(Base58.decode("0OIl"))
        assertFalse(Base58.isValidPublicKey("0OIl"))
    }

    @Test
    fun `rejects strings that are not 32 bytes`() {
        assertFalse(Base58.isValidPublicKey("abc"))
        assertFalse(Base58.isValidPublicKey(""))
        assertTrue(Base58.isValidPublicKey("So11111111111111111111111111111111111111112"))
    }
}
