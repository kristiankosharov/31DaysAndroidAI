package com.task.a31daysandroidai.ui.device

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.task.a31daysandroidai.data.models.Fit
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.models.NanoStatus

// Fixed colours, like the Roast Card: the shared image looks the same whatever the app theme.
private val CardBackground = Color(0xFF16181D)
private val TextPrimary = Color(0xFFF2F2F5)
private val TextMuted = Color(0xFF8B8F99)
val Green = Color(0xFF34C759)
val Amber = Color(0xFFFFB300)
val Red = Color(0xFFFF5252)
val Grey = Color(0xFF8B8F99)

fun nanoColor(status: NanoStatus?): Color = when (status) {
    NanoStatus.AVAILABLE -> Green
    NanoStatus.DOWNLOADABLE, NanoStatus.DOWNLOADING -> Amber
    NanoStatus.UNAVAILABLE, null -> Grey
}

fun fitColor(fit: Fit): Color = when (fit) {
    Fit.FITS -> Green
    Fit.TIGHT -> Amber
    Fit.NO_ROOM -> Red
}

fun fitLabel(fit: Fit): String = when (fit) {
    Fit.FITS -> "Fits"
    Fit.TIGHT -> "Tight"
    Fit.NO_ROOM -> "No room"
}

/** The big round Gemini Nano badge; a spinner while [status] is null (still checking). */
@Composable
fun NanoBadge(status: NanoStatus?, modifier: Modifier = Modifier, labelColor: Color = TextMuted, size: Dp = 112.dp) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier.size(size).clip(CircleShape).background(nanoColor(status)),
            contentAlignment = Alignment.Center,
        ) {
            if (status == null) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(40.dp))
            } else {
                Text(
                    text = "Gemini\nNano",
                    color = Color.White,
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Text(
            text = status?.label ?: "Asking AICore…",
            color = labelColor,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** The shareable card: phone name, Nano badge and the biggest model that fits. */
@Composable
fun DeviceReportCard(
    phoneName: String,
    nano: NanoStatus?,
    biggestFit: LocalModel?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardBackground)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("CAN MY PHONE RUN AI?", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(phoneName, color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)

        NanoBadge(status = nano)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0D0E11))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("BIGGEST MODEL THAT FITS", color = TextMuted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = biggestFit?.name ?: "None. Use the cloud",
                    color = if (biggestFit != null) Green else Red,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (biggestFit != null) {
                    Text("  ${"%.2f".format(biggestFit.fileGb)} GB", color = TextMuted, fontSize = 14.sp)
                }
            }
        }

        HorizontalDivider(color = TextMuted.copy(alpha = 0.25f))
        Text("Checked by my own AI app · #31DaysOfAndroidAI", color = TextMuted, fontSize = 12.sp)
    }
}

@Preview
@Composable
private fun DeviceReportCardPreview() {
    DeviceReportCard(
        phoneName = "Google Pixel 9a",
        nano = NanoStatus.DOWNLOADABLE,
        biggestFit = LocalModel("Gemma 4 E2B", 2.58, "47 tokens/s, Galaxy S26 Ultra CPU"),
    )
}

@Preview
@Composable
private fun DeviceReportCardEmulatorPreview() {
    DeviceReportCard(phoneName = "Google sdk_gphone64_arm64", nano = NanoStatus.UNAVAILABLE, biggestFit = null)
}
