package com.scanbefore.data

import com.scanbefore.solana.Base58
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Direct read-only Solana RPC calls. Used for the one thing Coingecko does not
 * return: the connected wallet's own balance of the scanned mint.
 */
object ChainClient {

    private const val WRAPPED_SOL = "So11111111111111111111111111111111111111112"

    private val endpoints = listOf(
        "https://api.mainnet-beta.solana.com",
        "https://solana-rpc.publicnode.com",
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val json = "application/json; charset=utf-8".toMediaType()

    suspend fun tokenBalance(owner: String, mint: String): Double? = withContext(Dispatchers.IO) {
        if (mint == WRAPPED_SOL) return@withContext solBalance(owner)
        val body = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "getTokenAccountsByOwner")
            put(
                "params",
                JSONArray().apply {
                    put(owner)
                    put(JSONObject().put("mint", mint))
                    put(JSONObject().put("encoding", "jsonParsed"))
                },
            )
        }.toString()

        for (endpoint in endpoints) {
            val answer = post(endpoint, body) ?: continue
            val value = answer.optJSONObject("result")?.optJSONArray("value") ?: continue
            var total = 0.0
            for (i in 0 until value.length()) {
                val amount = value.optJSONObject(i)
                    ?.optJSONObject("account")
                    ?.optJSONObject("data")
                    ?.optJSONObject("parsed")
                    ?.optJSONObject("info")
                    ?.optJSONObject("tokenAmount")
                    ?.optDouble("uiAmount", 0.0)
                    ?: 0.0
                total += amount
            }
            return@withContext total
        }
        null
    }

    private fun solBalance(owner: String): Double? {
        val body = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "getBalance")
            put("params", JSONArray().put(owner))
        }.toString()
        for (endpoint in endpoints) {
            val answer = post(endpoint, body) ?: continue
            val lamports = answer.optJSONObject("result")?.optDouble("value", -1.0) ?: -1.0
            if (lamports >= 0) return lamports / 1_000_000_000.0
        }
        return null
    }

    private fun post(endpoint: String, body: String): JSONObject? {
        val request = Request.Builder()
            .url(endpoint)
            .post(body.toRequestBody(json))
            .build()
        return try {
            client.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return null
                JSONObject(res.body?.string().orEmpty())
            }
        } catch (e: IOException) {
            null
        } catch (e: org.json.JSONException) {
            null
        }
    }

    /** Only for the demo path: the base58 of a signature, trimmed for display. */
    fun shortSignature(signatureBase58: String): String =
        if (signatureBase58.length <= 16) signatureBase58
        else "${signatureBase58.take(8)}…${signatureBase58.takeLast(8)}"

    fun isValidSignature(signature: ByteArray): Boolean = signature.size == 64

    fun signatureToBase58(signature: ByteArray): String = Base58.encode(signature)
}
