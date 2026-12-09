package dev.uzair.myscom.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.uzair.myscom.ui.components.CodeChip
import dev.uzair.myscom.ui.components.Pill
import dev.uzair.myscom.ui.components.SectionHeader
import dev.uzair.myscom.ui.components.UnofficialBadge

private data class DemoPackage(
    val title: String,
    val kind: String,
    val data: String?,
    val minutes: String?,
    val sms: String?,
    val price: String,
    val perGb: String?,
    val validity: String,
    val code: String,
    val bestValue: Boolean = false,
)

private val demoPackages = listOf(
    DemoPackage(
        title = "Monthly Data Max",
        kind = "Internet",
        data = "50 GB",
        minutes = null,
        sms = null,
        price = "1,049",
        perGb = "Rs 21 / GB",
        validity = "30 days",
        code = "*3052#",
        bestValue = true,
    ),
    DemoPackage(
        title = "Monthly Ultra",
        kind = "Hybrid",
        data = "200 GB",
        minutes = "20,000",
        sms = "2,000",
        price = "1,699",
        perGb = "Rs 8.5 / GB",
        validity = "30 days",
        code = "*200#",
        bestValue = true,
    ),
    DemoPackage(
        title = "Weekly 6 GB",
        kind = "Internet",
        data = "6 GB",
        minutes = null,
        sms = null,
        price = "180",
        perGb = "Rs 30 / GB",
        validity = "7 days",
        code = "*751#",
    ),
    DemoPackage(
        title = "Weekly Premium",
        kind = "Hybrid",
        data = "75 GB",
        minutes = "7,500",
        sms = "7,500",
        price = "499",
        perGb = "Rs 6.7 / GB",
        validity = "7 days",
        code = "*75#",
    ),
    DemoPackage(
        title = "Daily YouTube",
        kind = "Internet",
        data = "2 GB",
        minutes = null,
        sms = null,
        price = "17",
        perGb = "Rs 8.5 / GB",
        validity = "1 day",
        code = "*198#",
    ),
    DemoPackage(
        title = "Daily Plus Call",
        kind = "Calls",
        data = null,
        minutes = "500",
        sms = "500",
        price = "30",
        perGb = null,
        validity = "1 day",
        code = "*182#",
    ),
    DemoPackage(
        title = "Weekly SMS",
        kind = "SMS",
        data = null,
        minutes = null,
        sms = "1,500",
        price = "15",
        perGb = null,
        validity = "7 days",
        code = "*1500#",
    ),
    DemoPackage(
        title = "Monthly Call Plus",
        kind = "Calls",
        data = null,
        minutes = "1,500",
        sms = "5,000",
        price = "330",
        perGb = null,
        validity = "30 days",
        code = "*3081#",
    ),
)

private val filters = listOf("All", "Internet", "Hybrid", "Calls", "SMS")

@Composable
fun PackagesScreen() {
    var selectedFilter by remember { mutableStateOf("All") }
    val visible = if (selectedFilter == "All") {
        demoPackages
    } else {
        demoPackages.filter { it.kind == selectedFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Packages",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "Public catalogue · verify on *111#",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    UnofficialBadge()
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filters.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        border = null,
                    )
                }
            }
        }

        items(visible) { pkg ->
            PackageCard(pkg)
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Where this comes from",
                        subtitle = "scom.com.pk, an independent guide, not SCO",
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Prices and codes change often. The app caches this " +
                            "catalogue and never buys anything. Confirm before subscribing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PackageCard(pkg: DemoPackage) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = pkg.title,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (pkg.bestValue) {
                            Pill(
                                text = "BEST VALUE",
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                content = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                    Text(
                        text = "${pkg.validity} · ${pkg.kind}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Rs ${pkg.price}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (pkg.perGb != null) {
                        Text(
                            text = pkg.perGb,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pkg.data?.let { Pill(text = it) }
                pkg.minutes?.let { Pill(text = "$it min") }
                pkg.sms?.let { Pill(text = "$it SMS") }
            }

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Activation",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                CodeChip(code = pkg.code)
            }
        }
    }
}
