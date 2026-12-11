package com.scanbefore.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scanbefore.ui.theme.Hairline
import com.scanbefore.ui.theme.InkCard
import com.scanbefore.ui.theme.Mint
import com.scanbefore.ui.theme.TextPrimary
import com.scanbefore.ui.theme.TextSecondary
import com.scanbefore.ui.theme.TextTertiary
import kotlinx.coroutines.launch

private val QUICK_TOKENS = listOf(
    Triple("BONK", "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263", "Bonk"),
    Triple("WIF", "EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm", "dogwifhat"),
    Triple("JUP", "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN", "Jupiter"),
)

/**
 * One screen, one job: get a token address into the app.
 */
@Composable
fun HomeScreen(
    proxyUrl: String,
    inputError: String?,
    onScan: () -> Unit,
    onSubmit: (String) -> Unit,
    onInputChanged: () -> Unit,
    onSaveProxyUrl: (String) -> Unit,
    onTestProxy: suspend (String) -> Boolean,
) {
    var pasted by remember { mutableStateOf("") }
    var showServerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        Wordmark()

        Spacer(Modifier.weight(0.9f))

        Text(
            text = "Scan before\nyou buy.",
            style = MaterialTheme.typography.displayMedium,
            color = TextPrimary,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Point your camera at a token QR — or paste a mint — and get five plain-English " +
                "safety checks before you sign a swap.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
        )

        Spacer(Modifier.height(30.dp))

        PrimaryButton(text = "Scan a QR code", onClick = onScan)

        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "No QR? Try",
                style = MaterialTheme.typography.bodyMedium,
                color = TextTertiary,
            )
            Spacer(Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QUICK_TOKENS.forEach { (symbol, mint, _) ->
                    Chip(text = symbol, onClick = { onSubmit(mint) })
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        OutlinedTextField(
            value = pasted,
            onValueChange = {
                pasted = it
                if (inputError != null) onInputChanged()
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Paste a token address", color = TextTertiary, style = MaterialTheme.typography.bodyLarge)
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (pasted.isNotBlank()) onSubmit(pasted) }),
            trailingIcon = {
                TextButton(
                    onClick = { if (pasted.isNotBlank()) onSubmit(pasted) },
                    colors = ButtonDefaults.textButtonColors(contentColor = Mint),
                ) {
                    Text("Check", fontWeight = FontWeight.SemiBold)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Mint.copy(alpha = 0.65f),
                unfocusedBorderColor = Hairline,
                focusedContainerColor = InkCard,
                unfocusedContainerColor = InkCard,
                cursorColor = Mint,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
        )

        if (inputError != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = inputError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(Modifier.weight(1f))

        ServerRow(proxyUrl = proxyUrl, onClick = { showServerDialog = true })

        Spacer(Modifier.height(12.dp))

        AttributionFooter(attribution = "")

        Spacer(Modifier.height(18.dp))
    }

    if (showServerDialog) {
        ServerDialog(
            currentUrl = proxyUrl,
            onDismiss = { showServerDialog = false },
            onSave = {
                onSaveProxyUrl(it)
                showServerDialog = false
            },
            onTest = onTestProxy,
        )
    }
}

@Composable
private fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val len = w * 0.32f
            val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            val corners = listOf(
                Offset(0f, 0f), Offset(w, 0f), Offset(0f, h), Offset(w, h),
            )
            corners.forEach { c ->
                val dx = if (c.x == 0f) len else -len
                val dy = if (c.y == 0f) len else -len
                drawLine(Mint, c, Offset(c.x + dx, c.y), stroke.width, StrokeCap.Round)
                drawLine(Mint, c, Offset(c.x, c.y + dy), stroke.width, StrokeCap.Round)
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "ScanBefore",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            ),
            color = TextPrimary,
        )
    }
}

@Composable
private fun ServerRow(proxyUrl: String, onClick: () -> Unit) {
    val host = proxyUrl.removePrefix("https://").removePrefix("http://")
    Text(
        text = "Server · $host",
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
        color = TextTertiary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        textAlign = TextAlign.Start,
    )
}

@Composable
private fun ServerDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onTest: suspend (String) -> Boolean,
) {
    var value by remember { mutableStateOf(currentUrl) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = InkCard,
        title = { Text("Backend server", color = TextPrimary) },
        text = {
            Column {
                Text(
                    "The app reads Coingecko data through this server. The API key lives there, never in the app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; status = null },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Mint.copy(alpha = 0.65f),
                        unfocusedBorderColor = Hairline,
                        focusedContainerColor = ScreenBackground,
                        unfocusedContainerColor = ScreenBackground,
                        cursorColor = Mint,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = {
                        status = "Checking…"
                        scope.launch {
                            status = if (onTest(value.trim())) "Reachable ✓" else "No answer from that URL"
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Mint),
                ) {
                    Text("Test connection")
                }
                status?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(value.trim()) },
                colors = ButtonDefaults.textButtonColors(contentColor = Mint),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
            ) { Text("Cancel") }
        },
    )
}
