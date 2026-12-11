package com.scanbefore

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scanbefore.ui.ErrorScreen
import com.scanbefore.ui.HomeScreen
import com.scanbefore.ui.LoadingScreen
import com.scanbefore.ui.ResultScreen
import com.scanbefore.ui.ScannerScreen
import com.scanbefore.ui.SettingsScreen
import com.scanbefore.ui.theme.ScanbeforeTheme
import com.scanbefore.wallet.WalletRepository
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: ScanViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        viewModel = ViewModelProvider(this)[ScanViewModel::class.java]
        // Registered here, while the activity is CREATED: the MWA client needs
        // its result launcher registered before the activity reaches STARTED.
        viewModel.wallet = WalletRepository(ActivityResultSender(this))

        setContent {
            ScanbeforeTheme {
                ScanBeforeApp(viewModel)
            }
        }
    }

    override fun onDestroy() {
        // WalletRepository holds an ActivityResultSender -> this Activity. The
        // ViewModel outlives configuration changes, so only drop the reference
        // when the Activity is really going away (a config change installs a
        // fresh repository in onCreate anyway).
        if (isFinishing) viewModel.wallet = null
        super.onDestroy()
    }
}

@Composable
private fun ScanBeforeApp(viewModel: ScanViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()
    val proxyUrl by viewModel.proxyUrl.collectAsStateWithLifecycle()

    BackHandler(enabled = state.route != Route.HOME) {
        when (state.route) {
            Route.SCANNER -> viewModel.closeScanner()
            Route.SETTINGS -> viewModel.backFromSettings()
            else -> viewModel.goHome()
        }
    }

    when (state.route) {
        Route.HOME -> HomeScreen(
            proxyUrl = proxyUrl,
            inputError = state.inputError,
            onScan = viewModel::openScanner,
            onSubmit = viewModel::submit,
            onInputChanged = viewModel::clearInputError,
            onOpenSettings = viewModel::openSettings,
        )

        Route.SETTINGS -> SettingsScreen(
            proxyUrl = proxyUrl,
            defaultUrl = BuildConfig.PROXY_BASE_URL,
            onBack = viewModel::backFromSettings,
            onSave = {
                viewModel.setProxyUrl(it)
                viewModel.backFromSettings()
            },
            onTest = { url -> viewModel.testProxy(url) },
        )

        Route.SCANNER -> ScannerScreen(
            onRaw = viewModel::submit,
            onClose = viewModel::closeScanner,
        )

        Route.LOADING -> LoadingScreen(address = state.lastQuery.orEmpty())

        Route.RESULT -> {
            val report = state.report
            if (report == null) {
                LoadingScreen(address = state.lastQuery.orEmpty())
            } else {
                ResultScreen(
                    report = report,
                    wallet = wallet,
                    onBack = viewModel::backFromResult,
                    onConnect = viewModel::connectWallet,
                    onSign = viewModel::signWatchlist,
                    onDisconnect = viewModel::disconnectWallet,
                )
            }
        }

        Route.ERROR -> ErrorScreen(
            message = state.error,
            onRetry = viewModel::retry,
            onHome = viewModel::goHome,
        )
    }
}
