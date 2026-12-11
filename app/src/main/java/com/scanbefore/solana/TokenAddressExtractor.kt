package com.scanbefore.solana

/**
 * Pulls a Solana token mint out of whatever a QR code (or a paste) contains.
 *
 * Supported shapes:
 *   DezXAZ8z7...                       raw mint address
 *   solana:DezXAZ8z7...?amount=1.5     Solana Pay transfer request
 *   https://jup.ag/swap/SOL-DezX...     swap deep link
 *   https://any.site/token/DezX...      token page
 *   https://any.site/?mint=DezX...      query parameter page
 *
 * Anything that is not a 32-byte Base58 key is rejected, so a random QR code
 * (a URL, a WiFi password) never reaches the backend.
 */
object TokenAddressExtractor {

    private const val BASE58_CHARS = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private val RUN = Regex("[$BASE58_CHARS]{32,44}")
    private val QUERY_KEYS = listOf("mint", "token", "tokenaddress", "token_address", "address", "tokenmint")
    private val PATH_HINTS = listOf("token", "tokens", "mint", "coin")

    fun extract(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null

        // 1. Whole string is already a mint.
        if (Base58.isValidPublicKey(text)) return text

        // 2. Solana Pay style URI: solana:<address>?...
        val lower = text.lowercase()
        if (lower.startsWith("solana:")) {
            val rest = text.substringAfter(':')
            // Standard SPL transfer: solana:<recipient>?amount=1&spl-token=<mint>.
            // The recipient is a wallet, not a token; the mint is the thing to look up.
            val query = rest.substringAfter('?', "")
            queryParams("?$query").forEach { (key, value) ->
                if (key.equals("spl-token", ignoreCase = true) && Base58.isValidPublicKey(value)) return value
            }
            val recipient = rest.substringBefore('?').substringBefore('/')
            if (Base58.isValidPublicKey(recipient)) return recipient
        }

        // 3. Query parameters such as ?mint= or ?token=.
        queryParams(text).forEach { (key, value) ->
            if (key.lowercase() in QUERY_KEYS && Base58.isValidPublicKey(value)) return value
        }

        // 4. Path segments that look like /token/<mint>.
        pathSegments(text).forEachIndexed { index, segment ->
            val hint = pathSegments(text).getOrNull(index - 1)?.lowercase()
            if (hint != null && PATH_HINTS.any { hint == it || hint.startsWith(it) }) {
                if (Base58.isValidPublicKey(segment)) return segment
            }
        }

        // 5. Last resort: a single Base58 run of the right length anywhere in the text.
        val runs = RUN.findAll(text).map { it.value }.filter { Base58.isValidPublicKey(it) }.toList()
        return runs.firstOrNull()
    }

    private fun queryParams(text: String): List<Pair<String, String>> {
        val query = text.substringAfter('?', "").substringBefore('#')
        if (query.isEmpty()) return emptyList()
        return query.split('&').mapNotNull { part ->
            val key = part.substringBefore('=', "").trim()
            val value = part.substringAfter('=', "").trim()
            if (key.isEmpty() || value.isEmpty()) null else key to value
        }
    }

    private fun pathSegments(text: String): List<String> {
        val withoutScheme = text.substringAfter("://", text)
        val path = withoutScheme.substringBefore('?').substringBefore('#')
        return path.split('/').filter { it.isNotBlank() }
    }
}
