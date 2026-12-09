package dev.uzair.myscom.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.uzair.myscom.ui.components.CodeChip
import dev.uzair.myscom.ui.components.Metric
import dev.uzair.myscom.ui.components.Pill
import dev.uzair.myscom.ui.components.SectionHeader
import dev.uzair.myscom.ui.components.StatCard
import dev.uzair.myscom.ui.components.UnofficialBadge
import dev.uzair.myscom.ui.theme.Green300
import dev.uzair.myscom.ui.theme.Green700
import dev.uzair.myscom.ui.theme.Green900
import dev.uzair.myscom.ui.theme.Gold300
import dev.uzair.myscom.ui.theme.Teal300
import dev.uzair.myscom.ui.theme.Teal700
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private data class DemoBundle(
    val name: String,
    val tag: String,
    val expiry: String,
    val data: String,
    val onNet: String,
    val offNet: String,
    val sms: String,
)

private val demoBundles = listOf(
    DemoBundle(
        name = "Monthly Ultra",
        tag = "30 days",
        expiry = "Expires 2 Jan 2027",
        data = "158.5 GB",
        onNet = "20,000 min",
        offNet = "2,000 min",
        sms = "2,000",
    ),
    DemoBundle(
        name = "Weekly Ultra",
        tag = "7 days",
        expiry = "Expires 13 Dec 2026",
        data = "None",
        onNet = "20,000 min",
        offNet = "1,971 min",
        sms = "1,735",
    ),
)

@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = today.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Salaam",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                UnofficialBadge()
            }
        }

        item { DemoBanner() }

        item { BalanceCard() }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        progress = 0.79f,
                        color = Teal700,
                        value = "158.5",
                        unit = "GB",
                        label = "Data",
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        progress = 1f,
                        color = Green700,
                        value = "20k",
                        unit = "min",
                        label = "On-net",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        progress = 0.98f,
                        color = Green700,
                        value = "1,971",
                        unit = "min",
                        label = "Off-net",
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        progress = 0.87f,
                        color = Gold300,
                        value = "1,735",
                        unit = "",
                        label = "SMS",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Active bundles",
                subtitle = "Grouped by expiry, not merged",
            )
        }

        items(demoBundles) { bundle ->
            BundleCard(bundle)
        }

        item {
            CheckBalanceCard(
                onClick = {
                    Toast.makeText(
                        context,
                        "Live *125# dialing arrives in M1",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }

        item {
            Text(
                text = "Demo data on this screen. Live USSD + SMS parsing lands in M1.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DemoBanner() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Preview build. The values below are sample data.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun BalanceCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Green900, Green700, Teal700),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 1.dp.toPx()
            repeat(4) { i ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = size.width * (0.34f + i * 0.13f),
                    center = Offset(size.width * 0.94f, size.height * 0.08f),
                    style = Stroke(width = stroke),
                )
            }
        }

        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Available balance",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Spacer(Modifier.weight(1f))
                Pill(
                    text = "DEMO",
                    container = Color.White.copy(alpha = 0.16f),
                    content = Color.White,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Rs",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.padding(bottom = 8.dp, end = 6.dp),
                )
                Text(
                    text = "49.1",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                )
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = "Expires 8 Nov 2027",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
            )

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(
                    text = "Prepaid",
                    container = Color.White.copy(alpha = 0.14f),
                    content = Color.White,
                )
                Pill(
                    text = "SCOM · 4G",
                    container = Color.White.copy(alpha = 0.14f),
                    content = Color.White,
                )
                Pill(
                    text = "Updated just now",
                    container = Color.White.copy(alpha = 0.14f),
                    content = Color.White,
                )
            }
        }
    }
}

@Composable
private fun BundleCard(bundle: DemoBundle) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bundle.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = bundle.expiry,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                Pill(text = bundle.tag)
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metric(label = "Data", value = bundle.data, modifier = Modifier.weight(1f))
                Metric(label = "On-net", value = bundle.onNet, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metric(label = "Off-net", value = bundle.offNet, modifier = Modifier.weight(1f))
                Metric(label = "SMS", value = bundle.sms, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CheckBalanceCard(onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Check balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "Sends the code on your SCOM SIM",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                }
                CodeChip(code = "*125#")
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Check balance now",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
