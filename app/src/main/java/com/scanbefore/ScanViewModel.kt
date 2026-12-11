package com.scanbefore

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scanbefore.data.ApiClient
import com.scanbefore.data.ApiException
import com.scanbefore.data.ChainClient
import com.scanbefore.model.TokenReport
import com.scanbefore.solana.SolanaAccount
import com.scanbefore.solana.TokenAddressExtractor
import com.scanbefore.wallet.WalletException
import com.scanbefore.wallet.WalletRepository
import com.scanbefore.wallet.WatchlistMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

enum class Route { HOME, SCANNER, LOADING, RESULT, ERROR, SETTINGS }

data class AppState(
    val route: Route = Route.HOME,
    val report: TokenReport? = null,
    val lastQuery: String? = null,
    val error: String? = null,
    val inputError: String? = null,
)

data class WalletState(
    val address: String? = null,
    val balance: Double? = null,
    val balanceLoading: Boolean = false,
    val signature: String? = null,
    val busy: Boolean = false,
    val error: String? = null,
) {
    val connected: Boolean get() = address != null
}

class ScanViewModel(application: Application) : AndroidViewModel(application) {

    /** Set by MainActivity before the first composition. */
    var wallet: WalletRepository? = null

    private val prefs = application.getSharedPreferences("scanbefore", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _wallet = MutableStateFlow(WalletState())
    val walletState: StateFlow<WalletState> = _wallet.asStateFlow()

    private val _proxyUrl = MutableStateFlow(prefs.getString(KEY_PROXY_URL, null) ?: BuildConfig.PROXY_BASE_URL)
    val proxyUrl: StateFlow<String> = _proxyUrl.asStateFlow()

    private var account: SolanaAccount? = null

    /* ---------------- navigation ---------------- */

    fun openScanner() = _state.update { it.copy(route = Route.SCANNER, inputError = null) }

    fun closeScanner() = _state.update {
        it.copy(route = if (it.report != null) Route.RESULT else Route.HOME, inputError = null)
    }

    fun goHome() = _state.update { it.copy(route = Route.HOME, report = null, error = null, inputError = null) }

    /** Back from the result screen: keep the last report so "back" is instant. */
    fun backFromResult() = _state.update { it.copy(route = Route.HOME, report = null, error = null) }

    fun clearInputError() = _state.update { it.copy(inputError = null) }

    fun openSettings() = _state.update { it.copy(route = Route.SETTINGS, inputError = null) }

    fun backFromSettings() = _state.update { it.copy(route = Route.HOME) }

    fun retry() {
        val query = _state.value.lastQuery ?: return
        load(query)
    }

    /* ---------------- scanning ---------------- */

    /** Called with the raw QR string (or a pasted string). */
    fun submit(raw: String) {
        val mint = TokenAddressExtractor.extract(raw)
        if (mint == null) {
            _state.update {
                it.copy(
                    inputError = "That is not a Solana token address. Scan a token QR, or paste a mint address.",
                    route = if (it.route == Route.SCANNER) Route.HOME else it.route,
                )
            }
            return
        }
        load(mint)
    }

    private fun load(mint: String) {
        _state.update { it.copy(route = Route.LOADING, lastQuery = mint, error = null, inputError = null) }
        viewModelScope.launch {
            try {
                val report = ApiClient.fetchToken(_proxyUrl.value, mint)
                _state.update { it.copy(route = Route.RESULT, report = report) }
                // A new token means a new position and a new signature.
                if (_wallet.value.connected) {
                    _wallet.update { it.copy(signature = null, balance = null) }
                    refreshBalance(report)
                }
            } catch (e: ApiException) {
                _state.update { it.copy(route = Route.ERROR, error = e.message) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(route = Route.ERROR, error = e.message ?: "Something went wrong while reading this token.")
                }
            }
        }
    }

    /* ---------------- wallet ---------------- */

    fun connectWallet() {
        val repo = wallet ?: return
        if (_wallet.value.busy) return
        _wallet.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val connected = repo.connect()
                account = connected
                _wallet.update { WalletState(address = connected.address, busy = false) }
                _state.value.report?.let { refreshBalance(it) }
            } catch (e: WalletException) {
                _wallet.update { it.copy(busy = false, error = e.message) }
            } catch (e: Exception) {
                _wallet.update { it.copy(busy = false, error = e.message ?: "Could not connect the wallet.") }
            }
        }
    }

    fun signWatchlist() {
        val repo = wallet ?: return
        val connected = account ?: return
        val report = _state.value.report ?: return
        if (_wallet.value.busy) return

        val message = WatchlistMessage.build(report)
        _wallet.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val signature = repo.signWatchlistMessage(message, connected)
                prefs.edit()
                    .putString("watchlist_${report.address}", "${connected.address}|$signature|${Instant.now()}")
                    .apply()
                _wallet.update { it.copy(busy = false, signature = signature) }
            } catch (e: WalletException) {
                _wallet.update { it.copy(busy = false, error = e.message) }
            } catch (e: Exception) {
                _wallet.update { it.copy(busy = false, error = e.message ?: "Signing was cancelled.") }
            }
        }
    }

    fun disconnectWallet() {
        val repo = wallet
        account = null
        _wallet.value = WalletState()
        // Tell the wallet too, and drop the MWA auth token: otherwise the next
        // connect() could silently reuse the old session.
        viewModelScope.launch { repo?.disconnect() }
    }

    fun clearWalletError() = _wallet.update { it.copy(error = null) }

    private suspend fun refreshBalance(report: TokenReport) {
        val address = _wallet.value.address ?: return
        _wallet.update { it.copy(balanceLoading = true) }
        val balance = runCatching { ChainClient.tokenBalance(address, report.address) }.getOrNull()
        _wallet.update { it.copy(balance = balance, balanceLoading = false) }
    }

    /* ---------------- settings ---------------- */

    fun setProxyUrl(url: String) {
        val cleaned = url.trim().trimEnd('/')
        prefs.edit().putString(KEY_PROXY_URL, cleaned).apply()
        _proxyUrl.value = cleaned
    }

    suspend fun testProxy(url: String): Boolean = ApiClient.isReachable(url)

    companion object {
        private const val KEY_PROXY_URL = "proxy_url"
    }
}
