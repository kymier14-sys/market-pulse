@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.marketpulse.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marketpulse.launcher.domain.LevelKind
import com.marketpulse.launcher.domain.MarketSnapshot
import com.marketpulse.launcher.domain.PairFailure
import com.marketpulse.launcher.domain.PairReport
import com.marketpulse.launcher.domain.PressRelease
import com.marketpulse.launcher.domain.ScanCalculator
import com.marketpulse.launcher.domain.TimeFormat
import kotlin.math.abs

@Composable
fun CommandCenterScreen(
    viewModel: MarketViewModel,
    onGoHome: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedReport by remember { mutableStateOf<PairReport?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onCommandCenterVisible()
    }

    Box(Modifier.fillMaxSize().background(LauncherBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            CommandHeader(
                state = state,
                onGoHome = onGoHome,
                onRefresh = { viewModel.refresh(force = true) },
            )
            TabSelector(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it },
            )
            Box(Modifier.fillMaxWidth().weight(1f)) {
                val snapshot = state.snapshot
                when {
                    snapshot == null && state.fatalError != null -> FatalErrorState(
                        message = state.fatalError.orEmpty(),
                        onRetry = { viewModel.refresh(force = true) },
                    )
                    snapshot == null -> LoadingState()
                    else -> PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { viewModel.refresh(force = true) },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        when (selectedTab) {
                            0 -> SignalsTab(snapshot = snapshot, onSelect = { selectedReport = it })
                            1 -> PairsTab(snapshot = snapshot, onSelect = { selectedReport = it })
                            else -> ReleasesTab(snapshot = snapshot)
                        }
                    }
                }
            }
        }
    }

    selectedReport?.let { report ->
        DetailSheet(report = report, onDismiss = { selectedReport = null })
    }
}

@Composable
private fun CommandHeader(
    state: MarketUiState,
    onGoHome: () -> Unit,
    onRefresh: () -> Unit,
) {
    val snapshot = state.snapshot
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("MARKET PULSE", style = MaterialTheme.typography.labelSmall, color = Mint)
                Text("Command Center", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
            TextButton(
                onClick = onGoHome,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text("Home", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
            FilledIconButton(
                onClick = onRefresh,
                enabled = !state.isRefreshing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(42.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = SurfaceTwo,
                    contentColor = Mint,
                    disabledContainerColor = SurfaceOne,
                    disabledContentColor = TextMuted,
                ),
            ) {
                if (state.isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Mint,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        val statusParts = ArrayList<String>()
        if (snapshot != null) {
            statusParts += snapshot.statusLine
            statusParts += "Updated ${TimeFormat.clock(snapshot.pricesUpdatedAt)}"
        } else {
            statusParts += if (state.isRefreshing) "Loading market data…" else "No data yet"
        }
        val hasLive = (snapshot?.liveCount ?: 0) > 0
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (hasLive) Mint else TextMuted),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = statusParts.joinToString("  ·  "),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        if (snapshot != null && snapshot.warnings.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                snapshot.warnings.forEach { warning ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Amber.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier
                                .padding(top = 5.dp)
                                .size(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Amber),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = Amber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabSelector(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceOne)
            .padding(4.dp),
    ) {
        listOf("Signals", "Pairs", "Releases").forEachIndexed { index, title ->
            val active = index == selectedTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) SurfaceThree else Color.Transparent)
                    .selectable(
                        selected = active,
                        onClick = { onSelect(index) },
                        role = Role.Tab,
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) TextPrimary else TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun SignalsTab(
    snapshot: MarketSnapshot,
    onSelect: (PairReport) -> Unit,
) {
    val signals = snapshot.signals
    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { RadarSummary(signalCount = signals.size) }
        if (signals.isEmpty()) {
            item { EmptySignalsCard(nearest = snapshot.sortedReports.take(3)) }
        } else {
            items(items = signals, key = { it.instrument.label }) { report ->
                SignalCard(report = report, onClick = { onSelect(report) })
            }
        }
        item { DataFooter(activePage = COMMAND_PAGE) }
    }
}

@Composable
private fun RadarSummary(signalCount: Int) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceOne,
        border = BorderStroke(1.dp, StrokeColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("3× ADR RADAR", style = MaterialTheme.typography.labelSmall, color = Amber)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = signalCount.toString(),
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 42.sp,
                                lineHeight = 44.sp,
                                color = if (signalCount > 0) Mint else TextPrimary,
                            ),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (signalCount == 1) "signal" else "signals",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Pill("RANGE ≥ 3× ADR", Mint, Mint.copy(alpha = 0.12f))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "at a key level",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Session range ≥ 3× the 14-day ADR, with price within 0.25× ADR of last week's or last month's high or low.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun SignalCard(
    report: PairReport,
    onClick: () -> Unit,
) {
    val decimals = report.instrument.decimals
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = SurfaceOne,
        border = BorderStroke(1.dp, StrokeColor),
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssetBadge(report.instrument.assetClass)
                Spacer(Modifier.width(8.dp))
                Text(report.instrument.label, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.width(8.dp))
                Pill("SIGNAL", DarkOnAccent, Mint)
                Spacer(Modifier.weight(1f))
                SessionBadge(report)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatMultiple(report.rangeMultiple),
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 36.sp,
                                lineHeight = 38.sp,
                                color = Amber,
                            ),
                        )
                        Text(
                            text = "×",
                            style = MaterialTheme.typography.titleLarge,
                            color = Amber,
                            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
                        )
                        Text(
                            text = "ADR",
                            style = MaterialTheme.typography.labelMedium,
                            color = Amber,
                            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    PriceLine(report = report)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("SESSION RANGE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = formatPrice(report.sessionHigh - report.sessionLow, decimals),
                        style = numberStyle(16),
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "ADR ${formatPrice(report.adr14, decimals)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            RangeBar(report.rangeMultiple)
            Spacer(Modifier.height(6.dp))
            RangeBarScale()
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                report.hits.sortedBy { it.kind.ordinal }.forEach { hit ->
                    LevelBadge(hit = hit, adr = report.adr14)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "High ${formatPrice(report.sessionHigh, decimals)}  ·  Low ${formatPrice(report.sessionLow, decimals)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text("Details →", style = MaterialTheme.typography.labelMedium, color = Mint)
            }
        }
    }
}

@Composable
private fun PriceLine(report: PairReport) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Latest ${formatPrice(report.price, report.instrument.decimals)}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = TextSecondary,
            maxLines = 1,
        )
        if (report.priceIsLive) {
            val change = formatDayPercent(report.dayDiffPercent)
            if (change != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = change,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = if ((report.dayDiffPercent ?: 0.0) >= 0.0) Mint else Coral,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EmptySignalsCard(nearest: List<PairReport>) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceOne,
        border = BorderStroke(1.dp, StrokeColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                text = "No 3× ADR signals at key levels right now",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "The scan is still running. These pairs have the highest range multiple:",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            if (nearest.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                nearest.forEachIndexed { index, report ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            thickness = 1.dp,
                            color = StrokeColor.copy(alpha = 0.7f),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(report.instrument.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Nearest ${report.nearestLevel.kind.label} · ${formatAdrDistance(report.nearestLevel.distance, report.adr14)} away",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "${formatMultiple(report.rangeMultiple)}×",
                            style = numberStyle(
                                size = 18,
                                color = if (report.rangeMultiple >= 3.0) Amber else TextSecondary,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PairsTab(
    snapshot: MarketSnapshot,
    onSelect: (PairReport) -> Unit,
) {
    val reports = snapshot.sortedReports
    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${reports.size} pairs · sorted by range multiple",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text("RANGE×", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
        items(items = reports, key = { it.instrument.label }) { report ->
            PairRow(report = report, onClick = { onSelect(report) })
        }
        if (snapshot.failures.isNotEmpty()) {
            item {
                Text(
                    text = "UNAVAILABLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 4.dp),
                )
            }
            items(items = snapshot.failures, key = { "fail-${it.instrument.label}" }) { failure ->
                FailureRow(failure = failure)
            }
        }
        item { DataFooter(activePage = COMMAND_PAGE) }
    }
}

@Composable
private fun PairRow(
    report: PairReport,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val borderColor = if (report.qualifies) Mint.copy(alpha = 0.35f) else StrokeColor.copy(alpha = 0.7f)
    Surface(
        shape = shape,
        color = if (report.qualifies) SurfaceTwo else SurfaceOne,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(report.instrument.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                if (report.qualifies) {
                    Spacer(Modifier.width(7.dp))
                    Pill("SIGNAL", DarkOnAccent, Mint)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${formatMultiple(report.rangeMultiple)}×",
                    style = numberStyle(
                        size = 18,
                        color = if (report.rangeMultiple >= ScanCalculator.RANGE_THRESHOLD) Amber else TextPrimary,
                    ),
                )
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PriceLine(report = report)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                val nearest = report.hits.minByOrNull { it.distance } ?: report.nearestLevel
                val nearColor = if (report.hits.isNotEmpty()) {
                    if (nearest.kind.isHigh) Mint else Coral
                } else {
                    TextMuted
                }
                Text(
                    text = "${nearest.kind.shortLabel} · ${formatAdrDistance(nearest.distance, report.adr14)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = nearColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FailureRow(failure: PairFailure) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceOne.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, StrokeColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = failure.instrument.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                )
                Text(
                    text = failure.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text("No data", style = MaterialTheme.typography.labelMedium, color = Coral)
        }
    }
}

@Composable
private fun ReleasesTab(snapshot: MarketSnapshot) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "MARKET PRESS RELEASES",
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = snapshot.releasesUpdatedAt?.let { "Updated ${TimeFormat.clock(it)}" } ?: "Not updated",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        if (snapshot.releases.isEmpty()) {
            item {
                EmptyCard(
                    title = "No press releases right now",
                    body = "New finance releases from listed companies will appear here after the next refresh.",
                )
            }
        } else {
            items(items = snapshot.releases, key = { it.id }) { release ->
                ReleaseCard(release = release)
            }
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Source: pressreleasefeed.org · Finance releases from listed companies in English. Legal notices are filtered out. Summary text only; open the release for full details.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
                Spacer(Modifier.height(10.dp))
                PageDots(activePage = COMMAND_PAGE)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Data may be delayed. Not financial advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ReleaseCard(release: PressRelease) {
    val uriHandler = LocalUriHandler.current
    val shape = RoundedCornerShape(22.dp)
    Surface(
        shape = shape,
        color = SurfaceOne,
        border = BorderStroke(1.dp, StrokeColor.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = (release.company ?: "Market release").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = TimeFormat.dateTime(release.publishedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = release.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            if (release.summary.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = release.summary,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (release.tickers.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    release.tickers.forEach { ticker ->
                        Pill(ticker, Sky, Sky.copy(alpha = 0.12f))
                    }
                }
            }
            val url = release.url
            if (url != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { runCatching { uriHandler.openUri(url) } },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Mint),
                ) {
                    Text("Open release", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceOne,
        border = BorderStroke(1.dp, StrokeColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun DataFooter(activePage: Int) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Data may be delayed. Not financial advice.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Prices & daily bars: biquote.io · Releases: pressreleasefeed.org",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        PageDots(activePage = activePage)
    }
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = Mint, strokeWidth = 2.5.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Loading 40 pairs, ADR levels and releases…",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "The first refresh uses 42 data requests.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FatalErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Coral.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("!", style = MaterialTheme.typography.headlineMedium, color = Coral)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Market data is not available",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = DarkOnAccent),
        ) {
            Text("Try again", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DetailSheet(
    report: PairReport,
    onDismiss: () -> Unit,
) {
    val decimals = report.instrument.decimals
    val tolerance = report.adr14 * ScanCalculator.TOLERANCE_ADR
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceOne,
        contentColor = TextPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle(color = TextMuted) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 30.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssetBadge(report.instrument.assetClass)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(report.instrument.label, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(
                        text = "Source: ${report.instrument.sourceSymbol} · Session ${TimeFormat.sessionDate(report.sessionDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }
                Pill(
                    text = if (report.qualifies) "SIGNAL" else "NOT QUALIFIED",
                    foreground = if (report.qualifies) DarkOnAccent else TextSecondary,
                    background = if (report.qualifies) Mint else SurfaceThree,
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("LATEST PRICE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = formatPrice(report.price, decimals),
                        style = numberStyle(30, color = TextPrimary),
                    )
                    Spacer(Modifier.height(2.dp))
                    PriceLine(report = report)
                }
                Column(horizontalAlignment = Alignment.End) {
                    SessionBadge(report)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "Quote ${TimeFormat.dateTime(report.quoteTime)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                    if (!report.priceFromQuote) {
                        Text(
                            text = "Using last session close",
                            style = MaterialTheme.typography.bodySmall,
                            color = Amber,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceTwo,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("RANGE MULTIPLE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = formatMultiple(report.rangeMultiple),
                                    style = numberStyle(
                                        size = 32,
                                        weight = FontWeight.Bold,
                                        color = if (report.rangeMultiple >= ScanCalculator.RANGE_THRESHOLD) Amber else TextPrimary,
                                    ),
                                )
                                Text(
                                    text = "× ADR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Amber,
                                    modifier = Modifier.padding(start = 5.dp, bottom = 5.dp),
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("3× TARGET RANGE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = formatPrice(3.0 * report.adr14, decimals),
                                style = numberStyle(16),
                                color = TextPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Session range ${formatPrice(report.sessionHigh - report.sessionLow, decimals)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    RangeBar(report.rangeMultiple)
                    Spacer(Modifier.height(6.dp))
                    RangeBarScale()
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Session high", formatPrice(report.sessionHigh, decimals), Modifier.weight(1f))
                        MetricTile("Session low", formatPrice(report.sessionLow, decimals), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("ADR (14)", formatPrice(report.adr14, decimals), Modifier.weight(1f))
                        MetricTile("At-level tolerance", "± ${formatPrice(tolerance, decimals)}", Modifier.weight(1f))
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("KEY LEVELS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(Modifier.height(6.dp))
            LevelRow(LevelKind.LAST_WEEK_HIGH, report.lastWeekHigh, report)
            LevelRow(LevelKind.LAST_WEEK_LOW, report.lastWeekLow, report)
            LevelRow(LevelKind.LAST_MONTH_HIGH, report.lastMonthHigh, report)
            LevelRow(LevelKind.LAST_MONTH_LOW, report.lastMonthLow, report)

            val note = report.instrument.note
            if (note != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Sky.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = Sky,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (report.quoteStale || !report.priceIsLive) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Market is closed or the quote is stale. The scan uses the latest session and the last known price.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Rule: session range ≥ 3× the 14-day ADR and price within 0.25× ADR of a key level. Last week is the previous Monday–Sunday UTC. Last month is the previous calendar month UTC.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Data may be delayed. Not financial advice.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun LevelRow(
    kind: LevelKind,
    level: Double,
    report: PairReport,
) {
    val hit = report.hits.firstOrNull { it.kind == kind }
    val distance = abs(report.price - level)
    val color = if (hit != null) {
        if (kind.isHigh) Mint else Coral
    } else {
        TextSecondary
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(kind.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = "Distance ${formatPrice(distance, report.instrument.decimals)} · ${formatAdrDistance(distance, report.adr14)}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatPrice(level, report.instrument.decimals),
                style = numberStyle(14),
                color = TextPrimary,
            )
            Spacer(Modifier.height(3.dp))
            Pill(
                text = if (hit != null) "AT LEVEL" else "FAR",
                foreground = color,
                background = if (hit != null) color.copy(alpha = 0.12f) else SurfaceThree,
            )
        }
    }
    if (kind != LevelKind.LAST_MONTH_LOW) {
        HorizontalDivider(thickness = 1.dp, color = StrokeColor.copy(alpha = 0.6f))
    }
}
