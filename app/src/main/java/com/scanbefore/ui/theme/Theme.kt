package com.scanbefore.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ScanBeforeColors = darkColorScheme(
    primary = Mint,
    onPrimary = OnMint,
    primaryContainer = MintPressed,
    onPrimaryContainer = OnMint,
    secondary = TextSecondary,
    onSecondary = Ink,
    background = Ink,
    onBackground = TextPrimary,
    surface = InkElevated,
    onSurface = TextPrimary,
    surfaceVariant = InkCard,
    onSurfaceVariant = TextSecondary,
    outline = Hairline,
    error = VerdictBad,
    onError = Color(0xFF1B0705),
)

/**
 * One theme only: this app is dark by design. A light mode would fight both
 * the camera screen and the verdict colours.
 */
@Composable
fun ScanbeforeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScanBeforeColors,
        typography = Typography,
        content = content,
    )
}
