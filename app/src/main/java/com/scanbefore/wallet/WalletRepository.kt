package com.scanbefore.wallet

import android.net.Uri
import com.scanbefore.solana.Base58
import com.scanbefore.solana.SolanaAccount
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import com.solana.mobilewalletadapter.clientlib.ConnectionIdentity
import com.solana.mobilewalletadapter.clientlib.MobileWalletAdapter
import com.solana.mobilewalletadapter.clientlib.Solana
import com.solana.mobilewalletadapter.clientlib.TransactionResult

class WalletException(message: String, val noWalletInstalled: Boolean = false) : Exception(message)

/**
 * Mobile Wallet Adapter (MWA) client.
 *
 * The wallet app lives in a different process: we hand it an association
 * intent, it returns an authorized account, and every later call re-uses the
 * auth token it issued. Nothing secret ever touches this app.
 */
class WalletRepository(private val sender: ActivityResultSender) {

    private val adapter = MobileWalletAdapter(
        connectionIdentity = ConnectionIdentity(
            // MWA 2.0 requires identityUri absolute and iconUri RELATIVE, or
            // authorize() throws before the wallet is ever opened. See MwaIdentity.
            identityUri = Uri.parse(MwaIdentity.IDENTITY_URI),
            iconUri = Uri.parse(MwaIdentity.ICON_URI),
            identityName = MwaIdentity.NAME,
        ),
    ).apply {
        blockchain = Solana.Mainnet
    }

    suspend fun connect(): SolanaAccount {
        val result = adapter.transact(sender) { auth ->
            val account = auth.accounts.firstOrNull()
                ?: throw WalletException("The wallet returned no account.")
            SolanaAccount(Base58.encode(account.publicKey), account.publicKey)
        }
        return when (result) {
            is TransactionResult.Success -> result.payload
            is TransactionResult.NoWalletFound -> throw WalletException(
                "No Solana wallet app found on this device. Install Phantom, Solflare, Seeker Wallet " +
                    "or the Solana Mobile Fake Wallet, then try again.",
                noWalletInstalled = true,
            )
            is TransactionResult.Failure -> throw WalletException(result.message)
        }
    }

    /**
     * Signs the watchlist message. The signature is the proof the judge sees:
     * it is produced by the wallet, over bytes this app chose, and cannot be
     * faked by the app itself.
     */
    suspend fun signWatchlistMessage(message: String, account: SolanaAccount): String {
        val result = adapter.transact(sender) { _ ->
            val signed = signMessagesDetached(
                arrayOf(message.toByteArray(Charsets.UTF_8)),
                arrayOf(account.publicKey),
            )
            val signature = signed.messages.firstOrNull()?.signatures?.firstOrNull()
                ?: throw WalletException("The wallet did not return a signature.")
            Base58.encode(signature)
        }
        return when (result) {
            is TransactionResult.Success -> result.payload
            is TransactionResult.NoWalletFound -> throw WalletException(
                "No Solana wallet app found on this device.",
                noWalletInstalled = true,
            )
            is TransactionResult.Failure -> throw WalletException(result.message)
        }
    }

    /**
     * Ends the MWA session and drops the auth token, so a later connect()
     * starts a fresh authorization instead of silently reusing the old one.
     * A wallet that is already gone is not an error worth showing the user.
     */
    suspend fun disconnect() {
        try {
            adapter.disconnect(sender)
        } catch (_: Exception) {
            // Nothing to clean up on the wallet side; local state is cleared below.
        } finally {
            adapter.authToken = null
        }
    }
}
