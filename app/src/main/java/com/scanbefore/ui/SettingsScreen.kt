package com.scanbefore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.scanbefore.ui.theme.Hairline
import com.scanbefore.ui.theme.InkCard
import com.scanbefore.ui.theme.Mint
import com.scanbefore.ui.theme.TextPrimary
import com.scanbefore.ui.theme.TextSecondary
import com.scanbefore.ui.theme.TextTertiary
import kotlinx.coroutines.launch

/**
 * In-app server settings.
 *
 * The proxy origin is baked in at build time (BuildConfig.PROXY_BASE_URL) but a
 * judge on a phone can change it here without rebuilding: the value is stored in
 * SharedPreferences by ScanViewModel.setProxyUrl and survives restarts.
 */
@Composable
fun SettingsScreen(
    proxyUrl: String,
    defaultUrl: String,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    onTest: suspend (String) -> Boolean,
) {
    var value by remember(proxyUrl) { mutableStateOf(proxyUrl) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackChevron(onClick = onBack)
            Spacer(Modifier.width(6.dp))
            Text("Settings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        Spacer(Modifier.height(26.dp))
        SectionLabel("Backend server")
        Spacer(Modifier.height(8.dp))
        Text(
            "ScanBefore reads Coingecko data through this server. The API key lives there, never in the app.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = value,
            onValueChange = { value = it; status = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("https://your-proxy.example.com", color = TextTertiary) },
            shape = RoundedCornerShape(12.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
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

        Spacer(Modifier.height(8.dp))
        Text(
            "Default in this build: $defaultUrl",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = TextTertiary,
        )

        Spacer(Modifier.height(6.dp))
        Row {
            TextButton(
                onClick = {
                    status = "Checking…"
                    scope.launch {
                        status = runCatching { onTest(value.trim()) }.getOrDefault(false)
                            .let { if (it) "Reachable ✓" else "No answer from that URL" }
                    }
                },
                colors = ButtonDefaults.textButtonColors(contentColor = Mint),
            ) {
                Text("Test connection")
            }
            TextButton(
                onClick = { value = defaultUrl; status = null },
                colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
            ) {
                Text("Reset to default")
            }
        }
        status?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }

        Spacer(Modifier.weight(1f))

        PrimaryButton(text = "Save", onClick = { onSave(value.trim()) })
        Spacer(Modifier.height(10.dp))
        SecondaryButton(text = "Cancel", onClick = onBack)

        Spacer(Modifier.height(18.dp))
        AttributionFooter()
        Spacer(Modifier.height(18.dp))
    }
}
