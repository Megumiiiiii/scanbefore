package com.scanbefore.data

import com.scanbefore.model.TokenReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(message: String, val statusCode: Int = 0) : Exception(message)

/**
 * Talks only to our own backend. There is no Coingecko key in the app — it
 * cannot be, anything inside an APK can be extracted.
 */
object ApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    suspend fun fetchToken(baseUrl: String, address: String): TokenReport = withContext(Dispatchers.IO) {
        val url = "${baseUrl.trimEnd('/')}/api/token/$address"
        val request = Request.Builder()
            .url(url)
            .header("accept", "application/json")
            .get()
            .build()

        val response = try {
            client.newCall(request).execute()
        } catch (e: IOException) {
            throw ApiException(
                "Can't reach the ScanBefore server at ${baseUrl.trimEnd('/')}. " +
                    "Check your connection, or change the server URL on the home screen."
            )
        }

        response.use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                val message = runCatching {
                    JSONObject(body).optString("message")
                }.getOrNull().orEmpty()
                throw ApiException(
                    message.ifBlank {
                        when (res.code) {
                            404 -> "Coingecko has no record of this token on Solana."
                            429 -> "The server is busy. Try again in a minute."
                            else -> "The server answered ${res.code}."
                        }
                    },
                    res.code,
                )
            }
            try {
                TokenReportParser.parse(body)
            } catch (e: Exception) {
                throw ApiException("The server sent something we could not read. Try again.")
            }
        }
    }

    suspend fun isReachable(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        val cleaned = baseUrl.trim().trimEnd('/')
        // OkHttp's Request.Builder.url() throws IllegalArgumentException (not
        // IOException) for a missing scheme or spaces. Validate first so a typo
        // in the settings field can never crash the app.
        if (!cleaned.startsWith("http://") && !cleaned.startsWith("https://")) return@withContext false
        val request = try {
            Request.Builder()
                .url("$cleaned/health")
                .get()
                .build()
        } catch (_: IllegalArgumentException) {
            return@withContext false
        }
        try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }
}
