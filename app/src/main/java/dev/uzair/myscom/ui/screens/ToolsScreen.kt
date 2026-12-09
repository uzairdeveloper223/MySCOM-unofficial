package dev.uzair.myscom.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.uzair.myscom.data.PackageRepository
import dev.uzair.myscom.data.PlanPicker
import dev.uzair.myscom.speedtest.SpeedHistory
import dev.uzair.myscom.speedtest.SpeedMath
import dev.uzair.myscom.speedtest.SpeedResult
import dev.uzair.myscom.speedtest.SpeedState
import dev.uzair.myscom.speedtest.SpeedTestRunner
import dev.uzair.myscom.telephony.DataUsageReader
import dev.uzair.myscom.telephony.SignalReader
import dev.uzair.myscom.telephony.SignalSnapshot
import dev.uzair.myscom.ui.components.Pill
import dev.uzair.myscom.ui.components.SectionHeader
import dev.uzair.myscom.ui.components.UnofficialBadge
import dev.uzair.myscom.ui.theme.Gold300
import dev.uzair.myscom.ui.theme.Green700
import dev.uzair.myscom.ui.theme.Green900
import dev.uzair.myscom.ui.theme.Teal700
import dev.uzair.myscom.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import kotlin.math.roundToInt

@Composable
fun ToolsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val runner = remember { SpeedTestRunner() }

    var speed by remember { mutableStateOf<SpeedState>(SpeedState.Idle) }
    var history by remember { mutableStateOf(SpeedHistory.load(context)) }
    var signal by remember { mutableStateOf(SignalReader.read(context)) }
    var usage by remember { mutableStateOf(DataUsageReader.thisMonth(context)) }
    var usageAccess by remember { mutableStateOf(DataUsageReader.hasAccess(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            signal = SignalReader.read(context)
            delay(4_000)
        }
    }

    val catalogue = remember {
        val repo = PackageRepository(context)
        repo.cached() ?: repo.bundled()
    }
    var needGb by remember { mutableFloatStateOf(10f) }

    fun startTest() {
        if (speed is SpeedState.Running) return
        scope.launch {
            speed = SpeedState.Running("Ping")
            val result = runner.run { stage -> speed = SpeedState.Running(stage) }
            speed = result.fold(
                onSuccess = {
                    SpeedHistory.add(context, it)
                    history = SpeedHistory.load(context)
                    SpeedState.Done(it)
                },
                onFailure = { SpeedState.Failed(it.message ?: "The test did not finish.") },
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tools",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Measured on this phone, nothing uploaded",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                UnofficialBadge()
            }
        }

        item {
            SpeedCard(
                state = speed,
                onStart = ::startTest,
            )
        }

        if (history.isNotEmpty()) {
            item {
                HistoryCard(
                    results = history,
                    onClear = {
                        SpeedHistory.clear(context)
                        history = emptyList()
                    },
                )
            }
        }

        item { SectionHeader(title = "Signal and network") }

        item { SignalCard(signal) }

        item { SectionHeader(title = "Data used") }

        item {
            UsageCard(
                usage = usage,
                hasAccess = usageAccess,
                onGrant = {
                    DataUsageReader.openSettings(context)
                },
                onRefresh = {
                    usageAccess = DataUsageReader.hasAccess(context)
                    usage = DataUsageReader.thisMonth(context)
                },
            )
        }

        item { SectionHeader(title = "Package calculator") }

        item {
            CalculatorCard(
                needGb = needGb,
                onNeedChange = { needGb = it },
                fits = PlanPicker.monthlyFits(catalogue, needGb.toDouble()),
                onCopy = { code ->
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("USSD code", code))
                    Toast.makeText(context, "$code copied", Toast.LENGTH_SHORT).show()
                },
            )
        }

        item {
            Text(
                text = "The speed test talks to Cloudflare's public test endpoint and uses " +
                    "about 8 MB of mobile data. Signal and usage come from Android itself.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun SpeedCard(
    state: SpeedState,
    onStart: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Green900, Green700, Teal700)),
                RoundedCornerShape(28.dp),
            )
            .padding(20.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Speed test",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Spacer(Modifier.weight(1f))
                Pill(
                    text = "CLOUDFLARE",
                    container = Color.White.copy(alpha = 0.16f),
                    content = Color.White,
                )
            }

            Spacer(Modifier.height(12.dp))

            when (state) {
                is SpeedState.Running -> {
                    Text(
                        text = "${state.stage}…",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Gold300,
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                }

                is SpeedState.Done -> {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = SpeedMath.fixed(state.result.downloadMbps),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Mbps down",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    SpeedMetrics(state.result)
                }

                is SpeedState.Failed -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(14.dp))
                }

                SpeedState.Idle -> {
                    Text(
                        text = "How fast is this line?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Ping, download and upload. Takes about 20 seconds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold300,
                    contentColor = Green900,
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = when (state) {
                        is SpeedState.Running -> "Testing…"
                        is SpeedState.Done -> "Run again"
                        else -> "Start test"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SpeedMetrics(result: SpeedResult) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        listOf(
            "PING" to "${result.pingMs} ms",
            "JITTER" to "${result.jitterMs} ms",
            "UPLOAD" to "${SpeedMath.fixed(result.uploadMbps)} Mbps",
        ).forEach { (label, value) ->
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(results: List<SpeedResult>, onClear: () -> Unit) {
    ToolsCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent tests",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClear) { Text("Clear") }
        }
        results.take(4).forEachIndexed { index, item ->
            if (index > 0) Divider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Formatters.dateTime(item.at),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "${item.pingMs} ms ping · ${item.jitterMs} ms jitter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${SpeedMath.fixed(item.downloadMbps)} / " +
                        "${SpeedMath.fixed(item.uploadMbps)}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Mbps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun SignalCard(signal: SignalSnapshot?) {
    ToolsCard {
        if (signal == null) {
            Text(
                text = "Phone permission is needed to read the radio.",
                modifier = Modifier.padding(vertical = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@ToolsCard
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = signal.operator,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = signal.simLabel ?: "Selected line",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Pill(text = signal.networkType.uppercase())
        }

        Spacer(Modifier.height(14.dp))
        SignalBars(signal.bars)
        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column {
                Text(
                    text = signal.dbm?.let { "$it dBm" } ?: "Not reported",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Strength",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column {
                Text(
                    text = signal.dataState,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Mobile data",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (signal.roaming) {
                Column {
                    Text(
                        text = "Yes",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Roaming",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SignalBars(level: Int?) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(4) { index ->
            val active = level != null && index < level
            Box(
                modifier = Modifier
                    .width(14.dp)
                    .height((10 + index * 6).dp)
                    .background(
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        shape = RoundedCornerShape(3.dp),
                    ),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = when {
                level == null -> "Level not reported"
                level == 0 -> "No signal"
                else -> "$level of 4 bars"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
private fun UsageCard(
    usage: DataUsageReader.Usage?,
    hasAccess: Boolean,
    onGrant: () -> Unit,
    onRefresh: () -> Unit,
) {
    ToolsCard {
        if (!hasAccess || usage == null) {
            Text(
                text = "Android keeps device data usage behind a separate permission.",
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onGrant) { Text("Allow usage access") }
                TextButton(onClick = onRefresh) { Text("Check again") }
            }
            return@ToolsCard
        }

        Text(
            text = Formatters.dataText(usage.mobileBytes / (1024 * 1024)),
            modifier = Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Mobile data on all SIMs, since ${Formatters.date(usage.start)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onRefresh) { Text("Refresh") }
            Text(
                text = "Checked ${Formatters.relative(usage.end)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CalculatorCard(
    needGb: Float,
    onNeedChange: (Float) -> Unit,
    fits: List<PlanPicker.Fit>,
    onCopy: (String) -> Unit,
) {
    ToolsCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Data a month",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Monthly SCOM packages only",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${needGb.roundToInt()} GB",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        Slider(
            value = needGb,
            onValueChange = onNeedChange,
            valueRange = 1f..60f,
            steps = 58,
            modifier = Modifier.padding(top = 4.dp),
        )

        if (fits.isEmpty()) {
            Text(
                text = "No monthly package in the catalogue can cover that.",
                modifier = Modifier.padding(bottom = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@ToolsCard
        }

        Text(
            text = "Cheapest way to cover it",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        fits.forEachIndexed { index, fit ->
            if (index > 0) Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = fit.pkg.code.isNotBlank()) {
                        onCopy(fit.pkg.code)
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fit.pkg.title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                    )
                    Text(
                        text = "${Formatters.dataText(fit.pkg.dataMb)} · " +
                            "${fit.pkg.validity}" +
                            if (fit.pkg.code.isNotBlank()) " · ${fit.pkg.code}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Rs ${Formatters.money(fit.total)}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (fit.packages > 1) {
                        Text(
                            text = "${fit.packages} × Rs ${Formatters.money(fit.pkg.price)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ToolsCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
}
