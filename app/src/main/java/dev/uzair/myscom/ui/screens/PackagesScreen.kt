package dev.uzair.myscom.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.uzair.myscom.data.model.TelecomPackage
import dev.uzair.myscom.ui.PackagesViewModel
import dev.uzair.myscom.ui.components.CodeChip
import dev.uzair.myscom.ui.components.Pill
import dev.uzair.myscom.ui.components.UnofficialBadge
import dev.uzair.myscom.util.Formatters
import java.util.Locale

private val filters = listOf("All", "Internet", "Hybrid", "Calls", "SMS")

@Composable
fun PackagesScreen(vm: PackagesViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var selected by remember { mutableStateOf<TelecomPackage?>(null) }

    val visible = state.packages.filter { pkg ->
        val matchesFilter = filter == "All" || pkg.kindLabel == filter
        val matchesQuery = query.isBlank() ||
            pkg.title.contains(query, ignoreCase = true) ||
            pkg.code.contains(query)
        matchesFilter && matchesQuery
    }

    val bestPerGb = state.packages.mapNotNull { it.pricePerGb }.minOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Packages",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "${state.packages.size} offers · ${state.source}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = vm::refresh,
                    enabled = !state.refreshing,
                ) {
                    if (state.refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh catalogue",
                        )
                    }
                }
                UnofficialBadge()
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search a package or code") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filters.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option) },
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

        if (state.error != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Text(
                        text = state.error.orEmpty(),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        if (state.packages.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = if (state.refreshing) "Loading packages…" else "No catalogue yet",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.refreshing) {
                                "Fetching the public list from scom.com.pk."
                            } else {
                                "Connect to the internet and tap refresh. The bundled copy is " +
                                    "used when the site is unreachable."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        items(visible, key = { it.id }) { pkg ->
            PackageCard(
                pkg = pkg,
                isBestValue = bestPerGb != null &&
                    pkg.pricePerGb != null &&
                    kotlin.math.abs(pkg.pricePerGb!! - bestPerGb) < 0.5,
                onClick = { selected = pkg },
                onCopy = { copyCode(context, pkg.code) },
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Where this comes from",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "scom.com.pk, an independent guide. It is not SCO's data. " +
                            "Prices and codes change without notice, so confirm on *111# " +
                            "before subscribing. The app never buys anything.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { uriHandler.openUri("https://scom.com.pk/packages/") }) {
                        Text("Open the source")
                    }
                }
            }
        }

        item {
            Text(
                text = if (state.lastUpdated == null) {
                    "Bundled copy. Tap refresh for the latest list."
                } else {
                    "Updated ${Formatters.dateTime(java.time.Instant.ofEpochMilli(state.lastUpdated!!))}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    selected?.let { pkg ->
        PackageDetailDialog(
            pkg = pkg,
            onDismiss = { selected = null },
            onCopy = { copyCode(context, pkg.code) },
            onOpenSource = { uriHandler.openUri(pkg.url.ifBlank { "https://scom.com.pk/packages/" }) },
        )
    }
}

@Composable
private fun PackageCard(
    pkg: TelecomPackage,
    isBestValue: Boolean,
    onClick: () -> Unit,
    onCopy: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = pkg.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isBestValue) {
                            Pill(
                                text = "BEST / GB",
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                content = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                    Text(
                        text = "${pkg.validity} · ${pkg.kindLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Rs ${Formatters.money(pkg.price)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    pkg.pricePerGb?.let { value ->
                        Text(
                            text = String.format(Locale.US, "Rs %.0f / GB", value),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                if (pkg.dataMb > 0) Pill(text = Formatters.dataText(pkg.dataMb))
                if (pkg.onNetMinutes > 0) {
                    Pill(text = "${Formatters.compact(pkg.onNetMinutes.toLong())} on-net")
                }
                if (pkg.offNetMinutes > 0) {
                    Pill(text = "${Formatters.compact(pkg.offNetMinutes.toLong())} other")
                }
                if (pkg.sms > 0) {
                    Pill(text = "${Formatters.compact(pkg.sms.toLong())} SMS")
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Tap code to copy",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                CodeChip(code = pkg.code, onCopy = onCopy)
            }
        }
    }
}

@Composable
private fun PackageDetailDialog(
    pkg: TelecomPackage,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onOpenSource: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pkg.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "Rs ${Formatters.money(pkg.price)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = pkg.validity,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

                DetailRow("Type", pkg.kindLabel)
                if (pkg.dataMb > 0) DetailRow("Data", Formatters.dataText(pkg.dataMb))
                if (pkg.onNetMinutes > 0) {
                    DetailRow("On-net", "${Formatters.compact(pkg.onNetMinutes.toLong())} min")
                }
                if (pkg.offNetMinutes > 0) {
                    DetailRow("Other network", "${Formatters.compact(pkg.offNetMinutes.toLong())} min")
                }
                if (pkg.sms > 0) DetailRow("SMS", Formatters.compact(pkg.sms.toLong()))
                pkg.pricePerGb?.let {
                    DetailRow("Price per GB", String.format(Locale.US, "Rs %.0f", it))
                }
                DetailRow("Activation", pkg.code)

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Confirm the price and code on *111# before subscribing. This app " +
                        "does not buy or activate anything.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onOpenSource) { Text("Open the source page") }
            }
        },
        confirmButton = {
            TextButton(onClick = onCopy) { Text("Copy code") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun copyCode(context: Context, code: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("SCOM code", code))
    Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
}
