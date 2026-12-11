package com.scanbefore.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import com.scanbefore.model.CheckStatus
import com.scanbefore.model.Verdict
import com.scanbefore.ui.theme.Hairline
import com.scanbefore.ui.theme.Ink
import com.scanbefore.ui.theme.InkCard
import com.scanbefore.ui.theme.Mint
import com.scanbefore.ui.theme.OnMint
import com.scanbefore.ui.theme.TextPrimary
import com.scanbefore.ui.theme.TextSecondary
import com.scanbefore.ui.theme.TextTertiary
import com.scanbefore.ui.theme.VerdictBad
import com.scanbefore.ui.theme.VerdictGood
import com.scanbefore.ui.theme.VerdictUnknown
import com.scanbefore.ui.theme.VerdictWarn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

fun verdictColor(verdict: Verdict): Color = when (verdict) {
    Verdict.SAFE -> VerdictGood
    Verdict.CAUTION -> VerdictWarn
    Verdict.DANGER -> VerdictBad
    Verdict.UNKNOWN -> VerdictUnknown
}

fun verdictLabel(verdict: Verdict): String = when (verdict) {
    Verdict.SAFE -> "SAFE"
    Verdict.CAUTION -> "CAUTION"
    Verdict.DANGER -> "HIGH RISK"
    Verdict.UNKNOWN -> "UNKNOWN"
}

fun statusColor(status: CheckStatus): Color = when (status) {
    CheckStatus.GOOD -> VerdictGood
    CheckStatus.WARN -> VerdictWarn
    CheckStatus.BAD -> VerdictBad
    CheckStatus.UNKNOWN -> VerdictUnknown
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) Mint else Mint.copy(alpha = 0.35f),
        modifier = modifier.fillMaxWidth().height(58.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = OnMint,
            )
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = InkCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, Hairline),
        modifier = modifier.fillMaxWidth().height(54.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
            )
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextTertiary,
    )
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Hairline.copy(alpha = 0.7f)))
}

@Composable
fun Chip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = InkCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, Hairline),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun StatusDot(color: Color, size: Dp = 8.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}

/** Score ring: 56dp, no library, reads at a glance. */
@Composable
fun ScoreRing(score: Int, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(58.dp)) {
            val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = color.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * (score.coerceIn(0, 100) / 100f),
                useCenter = false,
                style = stroke,
            )
        }
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
        )
    }
}

@Composable
fun BackChevron(onClick: () -> Unit, tint: Color = TextSecondary) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.66f, h * 0.16f), Offset(w * 0.30f, h * 0.5f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.30f, h * 0.5f), Offset(w * 0.66f, h * 0.84f), stroke.width, StrokeCap.Round)
        }
    }
}

/** Token logo with a graceful initial-letter fallback when the image is missing. */
@Composable
fun TokenLogo(url: String?, symbol: String, size: Dp = 46.dp) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, url) {
        value = url?.let { LogoLoader.load(it) }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(InkCard),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            androidx.compose.foundation.Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        } else {
            Text(
                text = symbol.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Mint,
            )
        }
    }
}

/** Shared, tiny image loader: no Coil, no extra dependency to break. */
object LogoLoader {
    private val client = OkHttpClient()
    private val cache = HashMap<String, ImageBitmap?>()

    suspend fun load(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        cache[url]?.let { return@withContext it }
        val bitmap = runCatching {
            client.newCall(Request.Builder().url(url).build()).execute().use { res ->
                if (!res.isSuccessful) return@use null
                res.body?.bytes()?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            }
        }.getOrNull()
        cache[url] = bitmap
        bitmap
    }
}

/** Small helper so a Row with two competing texts never overflows. */
@Composable
fun LabelValueRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AttributionFooter(modifier: Modifier = Modifier) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    androidx.compose.foundation.layout.Column(modifier.fillMaxWidth()) {
        Text(
            "Data provided by Coingecko",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
            color = TextTertiary,
            modifier = Modifier.clickable { uriHandler.openUri("https://www.coingecko.com") },
        )
        Text(
            "On-chain data provided by GeckoTerminal",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
            color = TextTertiary,
            modifier = Modifier.clickable { uriHandler.openUri("https://www.geckoterminal.com") },
        )
    }
}

val ScreenBackground = Ink
