package dev.uzair.myscom.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.GlanceAppWidgetManager
import dev.uzair.myscom.BuildConfig
import dev.uzair.myscom.R
import dev.uzair.myscom.alerts.ReminderScheduler
import dev.uzair.myscom.data.SnapshotRepository
import dev.uzair.myscom.settings.AppSettings
import dev.uzair.myscom.settings.ThemeMode
import dev.uzair.myscom.telephony.SimManager
import dev.uzair.myscom.ui.components.SectionHeader
import dev.uzair.myscom.ui.components.UnofficialBadge
import dev.uzair.myscom.update.UpdateManager
import dev.uzair.myscom.update.UpdateState
import dev.uzair.myscom.widget.BalanceWidgetReceiver
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val updateState by UpdateManager.state.collectAsState()
    val settings = remember { AppSettings.get(context) }
    val appearance by settings.appearance.collectAsState()
    val repo = remember { SnapshotRepository(context) }
    val scope = rememberCoroutineScope()
    var simLabel by remember { mutableStateOf<String?>(null) }
    var showThemeDialog by remember { mutableStateOf(false) }
    val alerts by settings.alerts.collectAsState()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = repo.exportJson()
                    context.contentResolver.openOutputStream(uri)
                        ?.bufferedWriter()
                        ?.use { it.write(json) }
                        ?: error("Could not open the file")
                }.isSuccess
                Toast.makeText(
                    context,
                    if (ok) "History exported" else "Could not export history",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        simLabel = SimManager(context).preferred()?.label
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val message = runCatching {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: error("Could not open that file.")
                    repo.importJson(text).summary
                }.getOrElse { it.message ?: "That file could not be restored." }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    var pendingAlert by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val apply = pendingAlert
        pendingAlert = null
        if (granted) {
            apply?.invoke()
        } else {
            Toast.makeText(
                context,
                "Notifications are blocked for this app, so alerts cannot show.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    val askNotifications: (() -> Unit) -> Unit = { enable ->
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingAlert = enable
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enable()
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
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Private by default",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                UnofficialBadge()
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Column {
                        Text(
                            text = "Unofficial app",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = "Not affiliated with, endorsed by, or supported by " +
                                "SCO / SCOM. It never buys, recharges or transfers credit.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }

        item { SectionHeader(title = "Data source") }

        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Phone,
                    title = "SIM",
                    subtitle = simLabel ?: "Not detected · grant phone permission",
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Phone,
                    title = "USSD code",
                    subtitle = "Sent on the selected SIM",
                    value = "*125#",
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Notifications,
                    title = "SMS sender",
                    subtitle = "Allow-listed carrier short code",
                    value = "1234",
                )
            }
        }

        item { SectionHeader(title = "Notifications") }

        item {
            SettingsCard {
                SwitchRow(
                    title = "Low balance alert",
                    subtitle = "Notify when a check reads less than Rs ${alerts.lowBalanceThreshold}",
                    checked = alerts.lowBalance,
                    onCheckedChange = { on ->
                        if (on) {
                            askNotifications { settings.setLowBalanceAlert(true) }
                        } else {
                            settings.setLowBalanceAlert(false)
                        }
                    },
                )
                Divider()
                SwitchRow(
                    title = "Expiry reminders",
                    subtitle = "One day before a bundle expires, at 09:00",
                    checked = alerts.expiryReminders,
                    onCheckedChange = { on ->
                        if (on) {
                            askNotifications {
                                settings.setExpiryReminders(true)
                                ReminderScheduler.sync(context)
                            }
                        } else {
                            settings.setExpiryReminders(false)
                            ReminderScheduler.sync(context)
                        }
                    },
                )
            }
        }

        item { SectionHeader(title = "Appearance") }

        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Settings,
                    title = "Theme",
                    subtitle = appearance.themeMode.label,
                    value = appearance.themeMode.label,
                    onClick = { showThemeDialog = true },
                )
                Divider()
                SwitchRow(
                    title = "Dynamic colour",
                    subtitle = "Use the wallpaper palette (Android 12 and newer)",
                    checked = appearance.dynamicColor,
                    onCheckedChange = settings::setDynamicColor,
                )
            }
        }

        item { SectionHeader(title = "Home screen") }

        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Home,
                    title = "Balance widget",
                    subtitle = "Pin the balance card and check button",
                    onClick = {
                        scope.launch {
                            val pinned = runCatching {
                                GlanceAppWidgetManager(context)
                                    .requestPinGlanceAppWidget(BalanceWidgetReceiver::class.java)
                            }.getOrDefault(false)
                            if (!pinned) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_widget_unsupported),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Phone,
                    title = "Quick Settings tile",
                    subtitle = "Edit the shade and add Check balance",
                )
            }
        }

        item { SectionHeader(title = "Your data") }

        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Share,
                    title = "Export history",
                    subtitle = "Save every check as a JSON file",
                    onClick = {
                        exportLauncher.launch("myscom-history-${LocalDate.now()}.json")
                    },
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Refresh,
                    title = "Restore from backup",
                    subtitle = "Add checks from a JSON export",
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Info,
                    title = "Local only",
                    subtitle = "The backup goes wherever you pick, nowhere else",
                )
            }
        }

        item { SectionHeader(title = "Updates") }

        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Refresh,
                    title = "Check for updates",
                    subtitle = when (val state = updateState) {
                        UpdateState.Checking -> "Checking GitHub..."
                        is UpdateState.Available -> "Version ${state.info.versionName} is available"
                        UpdateState.UpToDate -> "You are on the latest build"
                        is UpdateState.Failed -> state.message
                        UpdateState.Idle -> "Manual check"
                    },
                    onClick = { UpdateManager.check(context) },
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Info,
                    title = "Update channel",
                    subtitle = "GitHub releases, APK download",
                    value = "stable",
                )
            }
        }

        item { SectionHeader(title = "About") }

        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Info,
                    title = "Version",
                    subtitle = "Preview build",
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Person,
                    title = "Built by",
                    subtitle = "Uzair Mughal",
                    value = "uzair.is-a.dev",
                    onClick = { uriHandler.openUri("https://uzair.is-a.dev") },
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Share,
                    title = "Source code",
                    subtitle = "Open source · GPL-3.0",
                    onClick = {
                        uriHandler.openUri(
                            "https://github.com/uzairdeveloper223/MySCOM-unofficial",
                        )
                    },
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Warning,
                    title = "Privacy",
                    subtitle = "Balance, SMS and history stay on this device",
                )
            }
        }

        item {
            Text(
                text = "Catalogue data: scom.com.pk (independent guide). " +
                    "Always confirm prices with *111#.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showThemeDialog) {
        ThemeDialog(
            current = appearance.themeMode,
            onSelect = {
                settings.setThemeMode(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }
}

@Composable
private fun ThemeDialog(
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Theme") },
        text = {
            Column {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(mode) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = mode == current,
                            onClick = { onSelect(mode) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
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

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
            )
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
