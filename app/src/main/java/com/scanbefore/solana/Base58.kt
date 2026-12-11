package com.scanbefore.solana

import java.math.BigInteger

/**
 * Minimal Base58 (Bitcoin alphabet) codec.
 *
 * Solana addresses and signatures are Base58 strings; the app only needs
 * encode/decode, so we keep a tiny dependency-free implementation that can be
 * unit tested on the JVM.
 */
object Base58 {
    private const val ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private val INDEX = IntArray(128) { -1 }.also { table ->
        ALPHABET.forEachIndexed { i, c -> table[c.code] = i }
    }
    private val FIFTY_EIGHT = BigInteger.valueOf(58)

    fun encode(input: ByteArray): String {
        if (input.isEmpty()) return ""
        var zeros = 0
        while (zeros < input.size && input[zeros].toInt() == 0) zeros++

        var value = BigInteger(1, input)
        val out = StringBuilder()
        while (value > BigInteger.ZERO) {
            val (quotient, remainder) = value.divideAndRemainder(FIFTY_EIGHT)
            out.append(ALPHABET[remainder.toInt()])
            value = quotient
        }
        repeat(zeros) { out.append('1') }
        return out.reverse().toString()
    }

    fun decode(input: String): ByteArray? {
        if (input.isEmpty()) return null
        var value = BigInteger.ZERO
        for (c in input) {
            val digit = if (c.code < 128) INDEX[c.code] else -1
            if (digit < 0) return null
            value = value.multiply(FIFTY_EIGHT).add(BigInteger.valueOf(digit.toLong()))
        }
        var bytes = value.toByteArray()
        if (bytes.size > 1 && bytes[0].toInt() == 0) bytes = bytes.copyOfRange(1, bytes.size)
        var leadingOnes = 0
        while (leadingOnes < input.length && input[leadingOnes] == '1') leadingOnes++
        if (leadingOnes == 0) return bytes
        val padded = ByteArray(leadingOnes + bytes.size)
        bytes.copyInto(padded, leadingOnes)
        return padded
    }

    /** A Solana public key is exactly 32 bytes once decoded. */
    fun isValidPublicKey(candidate: String): Boolean {
        if (candidate.length !in 32..44) return false
        val decoded = decode(candidate) ?: return false
        return decoded.size == 32
    }
}

data class SolanaAccount(val address: String, val publicKey: ByteArray) {
    override fun equals(other: Any?): Boolean =
        other is SolanaAccount && other.address == address && other.publicKey.contentEquals(publicKey)

    override fun hashCode(): Int = 31 * address.hashCode() + publicKey.contentHashCode()
}
