package com.scanbefore.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scanbefore.WalletState
import com.scanbefore.model.SecurityCheck
import com.scanbefore.model.TokenReport
import com.scanbefore.ui.theme.Hairline
import com.scanbefore.ui.theme.InkCard
import com.scanbefore.ui.theme.Mint
import com.scanbefore.ui.theme.TextPrimary
import com.scanbefore.ui.theme.TextSecondary
import com.scanbefore.ui.theme.TextTertiary
import com.scanbefore.ui.theme.VerdictGood

/**
 * The answer screen. Top to bottom: which token, what we think, why, and
 * (optionally) what you own.
 */
@Composable
fun ResultScreen(
    report: TokenReport,
    wallet: WalletState,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onSign: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val accent = verdictColor(report.verdict)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .systemBarsPadding(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 28.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackChevron(onClick = onBack)
                Spacer(Modifier.width(6.dp))
                Text(
                    "Scan result",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary,
                )
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
        item { TokenHeader(report) }
        item { Spacer(Modifier.height(20.dp)) }
        item { VerdictCard(report = report, accent = accent) }

        item {
            Spacer(Modifier.height(26.dp))
            SectionLabel("The five checks")
            Spacer(Modifier.height(6.dp))
        }

        items(report.checks) { check ->
            CheckRow(check)
        }

        item { Spacer(Modifier.height(26.dp)) }
        item {
            WalletCard(
                report = report,
                wallet = wallet,
                onConnect = onConnect,
                onSign = onSign,
                onDisconnect = onDisconnect,
            )
        }

        item { Spacer(Modifier.height(18.dp)) }
        item { EvidenceCard(report) }
        item { Spacer(Modifier.height(18.dp)) }
        item { AttributionFooter(report.attribution) }
    }
}

@Composable
private fun TokenHeader(report: TokenReport) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TokenLogo(url = report.imageUrl, symbol = report.symbol, size = 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = report.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${report.symbol} · ${shortAddress(report.address)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextTertiary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatPrice(report.priceUsd),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatPercent(report.change24h),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = if ((report.change24h ?: 0.0) >= 0) VerdictGood else MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun VerdictCard(report: TokenReport, accent: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = verdictLabel(report.verdict),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                Spacer(Modifier.weight(1f))
                ScoreRing(score = report.score, color = accent)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = report.headline,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = report.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
            )
            if (report.action.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Box(
                        Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(accent.copy(alpha = 0.8f), RoundedCornerShape(2.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = report.action,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckRow(check: SecurityCheck) {
    val color = statusColor(check.status)
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(14.dp))
        Row {
            Box(Modifier.padding(top = 6.dp)) { StatusDot(color) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = check.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
                    color = TextTertiary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = check.headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        HairlineDivider()
    }
}

@Composable
private fun WalletCard(
    report: TokenReport,
    wallet: WalletState,
    onConnect: () -> Unit,
    onSign: () -> Unit,
    onDisconnect: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = InkCard,
        border = BorderStroke(1.dp, Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            if (!wallet.connected) {
                Text(
                    text = "How much do you hold?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Connect a Solana wallet to see your ${report.symbol} balance, and sign this " +
                        "token onto your watchlist.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = if (wallet.busy) "Waiting for wallet…" else "Connect wallet",
                    enabled = !wallet.busy,
                    onClick = onConnect,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Mobile Wallet Adapter · your keys never leave your wallet",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextTertiary,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(VerdictGood, 7.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "CONNECTED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextTertiary,
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onDisconnect,
                        colors = ButtonDefaults.textButtonColors(contentColor = TextTertiary),
                    ) {
                        Text("Disconnect", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    text = shortAddress(wallet.address.orEmpty()),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                    color = TextPrimary,
                )
                Spacer(Modifier.height(8.dp))
                val balance = wallet.balance
                Text(
                    text = when {
                        wallet.balanceLoading -> "Reading your balance…"
                        balance == null -> "Balance not readable right now — the public RPC did not answer."
                        else -> {
                            val value = report.priceUsd?.let { balance * it }
                            buildString {
                                append("You hold ${formatTokenAmount(balance)} ${report.symbol}")
                                if (value != null && value > 0) append("  ≈ ${formatUsdCompact(value)}")
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(14.dp))

                if (wallet.signature != null) {
                    Text(
                        text = "Signed ✓  ${wallet.signature.take(8)}…${wallet.signature.takeLast(8)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        ),
                        color = VerdictGood,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${report.symbol} is on your watchlist. The signature proves you own this wallet — no transaction, no fee.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                } else {
                    PrimaryButton(
                        text = if (wallet.busy) "Waiting for signature…" else "Sign to add to watchlist",
                        enabled = !wallet.busy,
                        onClick = onSign,
                    )
                }
            }

            wallet.error?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun EvidenceCard(report: TokenReport) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = InkCard.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Raw data & sources",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (expanded) "Hide" else "Show",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Mint,
                )
            }

            if (expanded) {
                Spacer(Modifier.height(14.dp))
                report.rawLines.forEach { (label, value) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 1.sp),
                        color = TextTertiary,
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                        ),
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(4.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    "Coingecko endpoints behind this screen",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = TextTertiary,
                )
                Spacer(Modifier.height(6.dp))
                COINGECKO_ENDPOINTS.forEach { endpoint ->
                    Text(
                        text = endpoint,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            lineHeight = 16.sp,
                        ),
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}

private val COINGECKO_ENDPOINTS = listOf(
    "/onchain/networks/solana/tokens/{mint}/info",
    "/onchain/networks/solana/tokens/{mint}/top_holders",
    "/onchain/networks/solana/tokens/{mint}?include=top_pools",
    "/onchain/networks/solana/tokens/{mint}/trades",
    "/onchain/simple/networks/solana/token_price/{mint}",
)
