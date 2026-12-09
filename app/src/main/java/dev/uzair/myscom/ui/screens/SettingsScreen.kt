package dev.uzair.myscom.ui.screens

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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.uzair.myscom.BuildConfig
import dev.uzair.myscom.ui.components.SectionHeader
import dev.uzair.myscom.ui.components.UnofficialBadge
import dev.uzair.myscom.update.UpdateManager
import dev.uzair.myscom.update.UpdateState

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val updateState by UpdateManager.state.collectAsState()
    var lowBalance by remember { mutableStateOf(false) }
    var expiryReminders by remember { mutableStateOf(false) }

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
                    subtitle = "Auto-detect SCOM · 410-05",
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
                    subtitle = "When balance drops below Rs 50",
                    checked = lowBalance,
                    onCheckedChange = { lowBalance = it },
                )
                Divider()
                SwitchRow(
                    title = "Expiry reminders",
                    subtitle = "One day before a bundle expires",
                    checked = expiryReminders,
                    onCheckedChange = { expiryReminders = it },
                )
            }
        }

        item { SectionHeader(title = "Appearance") }

        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Filled.Settings,
                    title = "Theme",
                    subtitle = "Follow system",
                )
                Divider()
                SettingsRow(
                    icon = Icons.Filled.Settings,
                    title = "Dynamic colour",
                    subtitle = "Use the wallpaper palette",
                    value = "Off",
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
