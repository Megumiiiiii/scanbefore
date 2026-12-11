package com.scanbefore.wallet

import com.scanbefore.model.TokenReport
import java.time.Instant

/**
 * The exact bytes the wallet signs for "add to watchlist".
 *
 * It is a plain message signature (no transaction, no fee), so the wallet's
 * approval sheet shows this text verbatim. Kept outside the ViewModel so a JVM
 * test can prove the signed payload is built from the real report and is never
 * empty.
 */
object WatchlistMessage {

    fun build(report: TokenReport, issuedAt: Instant = Instant.now()): String =
        "ScanBefore watchlist\n" +
            "Token: ${report.symbol} (${report.address})\n" +
            "Verdict at scan time: ${report.verdict.name.lowercase()} · score ${report.score}/100\n" +
            "Issued: $issuedAt\n" +
            "Signing proves you control this wallet. No transaction, no fee."
}
