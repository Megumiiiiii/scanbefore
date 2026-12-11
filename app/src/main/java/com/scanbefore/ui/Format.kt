package com.scanbefore.ui

import java.util.Locale

/** Formatting helpers. All money is USD, all numbers are US-locale for consistency. */

fun formatUsdCompact(value: Double?): String {
    if (value == null || value.isNaN() || value.isInfinite()) return "—"
    return when {
        value >= 1_000_000_000 -> "$${"%.2f".format(Locale.US, value / 1_000_000_000)}B"
        value >= 1_000_000 -> "$${"%.2f".format(Locale.US, value / 1_000_000)}M"
        value >= 1_000 -> "$${"%.1f".format(Locale.US, value / 1_000)}K"
        value >= 1 -> "$${"%.0f".format(Locale.US, value)}"
        value > 0 -> "<$1"
        else -> "$0"
    }
}

fun formatPrice(value: Double?): String {
    if (value == null || value.isNaN()) return "—"
    return when {
        value == 0.0 -> "$0"
        value >= 1000 -> "$${"%,.0f".format(Locale.US, value)}"
        value >= 1 -> "$${"%.2f".format(Locale.US, value)}"
        value >= 0.01 -> "$${"%.4f".format(Locale.US, value)}"
        else -> {
            // 6 significant digits, no scientific notation.
            val digits = (-kotlin.math.floor(kotlin.math.log10(value))).toInt() + 5
            "$${"%.${digits.coerceIn(4, 12)}f".format(Locale.US, value)}"
        }
    }
}

fun formatPercent(value: Double?, withSign: Boolean = true): String {
    if (value == null || value.isNaN()) return "—"
    val sign = if (withSign && value > 0) "+" else ""
    return "$sign${"%.2f".format(Locale.US, value)}%"
}

fun formatCount(value: Long?): String {
    if (value == null) return "—"
    return "%,d".format(Locale.US, value)
}

fun formatTokenAmount(value: Double?): String {
    if (value == null || value.isNaN()) return "—"
    return when {
        value >= 1_000_000 -> "%,.0f".format(Locale.US, value)
        value >= 1 -> "%,.2f".format(Locale.US, value)
        value == 0.0 -> "0"
        else -> "%.6f".format(Locale.US, value)
    }
}

fun shortAddress(address: String): String =
    if (address.length <= 12) address else "${address.take(4)}…${address.takeLast(4)}"

fun formatAge(days: Double?): String {
    if (days == null) return "—"
    val d = days.toInt()
    return when {
        d >= 365 -> "${d / 365}y ${(d % 365) / 30}mo"
        d >= 60 -> "${d / 30}mo"
        d >= 1 -> "${d}d"
        else -> "today"
    }
}
