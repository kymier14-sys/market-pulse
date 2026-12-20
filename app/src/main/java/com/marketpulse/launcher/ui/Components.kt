package com.marketpulse.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marketpulse.launcher.domain.AssetClass
import com.marketpulse.launcher.domain.LevelHit
import com.marketpulse.launcher.domain.PairReport

@Composable
fun Pill(
    text: String,
    foreground: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AssetBadge(assetClass: AssetClass) {
    val color = when (assetClass) {
        AssetClass.INDEX -> Sky
        AssetClass.FOREX -> Amber
        AssetClass.CRYPTO -> Mint
    }
    Pill(assetClass.label, color, color.copy(alpha = 0.12f))
}

@Composable
fun SessionBadge(report: PairReport) {
    when {
        report.priceIsLive -> Pill("LIVE", Mint, Mint.copy(alpha = 0.12f))
        report.isClosed -> Pill("CLOSED", TextSecondary, SurfaceThree)
        else -> Pill("LAST CLOSE", Amber, Amber.copy(alpha = 0.12f))
    }
}

@Composable
fun LevelBadge(hit: LevelHit, adr: Double) {
    val color = if (hit.kind.isHigh) Mint else Coral
    Pill(
        text = "● ${hit.kind.label} · ${formatAdrDistance(hit.distance, adr)}",
        foreground = color,
        background = color.copy(alpha = 0.12f),
    )
}

@Composable
fun RangeBar(multiple: Double, modifier: Modifier = Modifier) {
    val fraction = (multiple / 6.0).coerceIn(0.0, 1.0).toFloat()
    val fill = if (multiple >= 3.0) Mint else Amber
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(SurfaceThree),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .background(fill),
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .width(2.dp)
                .fillMaxHeight()
                .background(TextPrimary.copy(alpha = 0.55f)),
        )
    }
}

@Composable
fun RangeBarScale() {
    val style = MaterialTheme.typography.bodySmall.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFamily = FontFamily.Monospace,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("0", style = style, color = TextMuted)
        Text("3× target", style = style, color = TextSecondary)
        Text("6×+", style = style, color = TextMuted)
    }
}

@Composable
fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceThree.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = numberStyle(15),
            color = TextPrimary,
            maxLines = 1,
        )
    }
}

@Composable
fun PageDots(activePage: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(COMMAND_PAGE, HOME_PAGE).forEach { page ->
            val active = page == activePage
            Box(
                Modifier
                    .height(6.dp)
                    .width(if (active) 20.dp else 6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (active) Mint else SurfaceThree),
            )
        }
    }
}
