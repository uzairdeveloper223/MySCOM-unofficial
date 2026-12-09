package dev.uzair.myscom.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.data.model.BundleGroup
import dev.uzair.myscom.data.model.groupByExpiry
import dev.uzair.myscom.telephony.BalanceChecker
import dev.uzair.myscom.telephony.CheckState
import dev.uzair.myscom.telephony.SimLine
import dev.uzair.myscom.telephony.SimManager
import dev.uzair.myscom.ui.DashboardViewModel
import dev.uzair.myscom.ui.components.CodeChip
import dev.uzair.myscom.ui.components.Metric
import dev.uzair.myscom.ui.components.Pill
import dev.uzair.myscom.ui.components.SectionHeader
import dev.uzair.myscom.ui.components.StatCard
import dev.uzair.myscom.ui.components.UnofficialBadge
import dev.uzair.myscom.ui.theme.Green700
import dev.uzair.myscom.ui.theme.Green900
import dev.uzair.myscom.ui.theme.Gold300
import dev.uzair.myscom.ui.theme.Teal700
import dev.uzair.myscom.util.Formatters
import dev.uzair.myscom.util.SnapshotShare
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    vm: DashboardViewModel = viewModel(),
    autoCheck: Boolean = false,
) {
    val context = LocalContext.current
    val snapshot by vm.latest.collectAsState()
    val checkState by BalanceChecker.state.collectAsState()

    val prefs = remember {
        context.getSharedPreferences("app", Context.MODE_PRIVATE)
    }
    var showOnboarding by remember {
        mutableStateOf(!prefs.getBoolean("onboarding_done", false))
    }
    var showPaste by remember { mutableStateOf(false) }
    var rawSnapshot by remember { mutableStateOf<AccountSnapshot?>(null) }
    var sim by remember { mutableStateOf<SimLine?>(null) }
    val today = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")) }

    LaunchedEffect(checkState) {
        sim = SimManager(context).preferred()
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants[Manifest.permission.CALL_PHONE] == true) {
            vm.checkBalance()
        } else {
            Toast.makeText(
                context,
                "Without call permission the app cannot send *125#.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun startCheck() {
        val missing = buildList {
            if (!context.hasPermission(Manifest.permission.CALL_PHONE)) {
                add(Manifest.permission.CALL_PHONE)
            }
            if (!context.hasPermission(Manifest.permission.READ_PHONE_STATE)) {
                add(Manifest.permission.READ_PHONE_STATE)
            }
            if (!context.hasPermission(Manifest.permission.RECEIVE_SMS)) {
                add(Manifest.permission.RECEIVE_SMS)
            }
        }
        if (missing.isEmpty()) vm.checkBalance() else permissionLauncher.launch(missing.toTypedArray())
    }

    var autoCheckHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autoCheck) {
        if (autoCheck && !autoCheckHandled) {
            autoCheckHandled = true
            startCheck()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            vm.importLatestSms()
        } else {
            Toast.makeText(context, "SMS permission was not granted.", Toast.LENGTH_SHORT).show()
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

        item {
            BalanceCard(
                snapshot = snapshot,
                simLabel = sim?.label,
                onViewRaw = { rawSnapshot = snapshot },
                onShare = {
                    snapshot?.let { SnapshotShare.send(context, it, sim?.label) }
                },
            )
        }

        item {
            CheckCard(
                simLabel = sim?.label,
                state = checkState,
                onCheck = ::startCheck,
                onImport = {
                    if (context.hasPermission(Manifest.permission.READ_SMS)) {
                        vm.importLatestSms()
                    } else {
                        importLauncher.launch(Manifest.permission.READ_SMS)
                    }
                },
                onPaste = { showPaste = true },
            )
        }

        val status = checkState
        if (status is CheckState.Waiting && status.timedOut || status is CheckState.Failed) {
            item {
                StatusCard(
                    state = status,
                    onRetry = ::startCheck,
                    onOpenDialer = { context.openDialer() },
                    onPaste = { showPaste = true },
                    onCancel = BalanceChecker::cancel,
                )
            }
        }

        if (snapshot != null) {
            item { StatGrid(snapshot!!) }

            item {
                SectionHeader(
                    title = "Active bundles",
                    subtitle = "Grouped by expiry, not merged",
                )
            }

            val groups = snapshot!!.buckets.groupByExpiry()
            if (groups.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = "This message has a balance but no bundle lines. You can view " +
                                "the raw text above.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(groups) { group -> BundleGroupCard(group) }
            }
        }

        item {
            Text(
                text = "Sends *125# and reads the reply from 1234. Nothing is bought, " +
                    "recharged or shared. Not affiliated with SCO / SCOM.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showOnboarding) {
        OnboardingDialog(
            onDone = {
                prefs.edit().putBoolean("onboarding_done", true).apply()
                showOnboarding = false
            },
        )
    }

    if (showPaste) {
        PasteDialog(
            onDismiss = { showPaste = false },
            onSave = { text ->
                vm.savePasted(text)
                showPaste = false
            },
        )
    }

    rawSnapshot?.let { raw ->
        RawDialog(
            snapshot = raw,
            onDismiss = { rawSnapshot = null },
        )
    }
}

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openDialer() {
    try {
        startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", "*125#", null)))
    } catch (_: Exception) {
        Toast.makeText(this, "No dialer app found.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun BalanceCard(
    snapshot: AccountSnapshot?,
    simLabel: String?,
    onViewRaw: () -> Unit,
    onShare: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Green900, Green700, Teal700))),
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
                if (snapshot != null) {
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share balance",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (snapshot == null) {
                    Pill(
                        text = "NO DATA",
                        container = Color.White.copy(alpha = 0.16f),
                        content = Color.White,
                    )
                } else if (!snapshot.isVerified) {
                    Pill(
                        text = "UNVERIFIED",
                        container = Color.White.copy(alpha = 0.2f),
                        content = Color.White,
                    )
                }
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
                    text = snapshot?.balance?.let(Formatters::money) ?: "—",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                )
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = when {
                    snapshot == null -> "No balance checked yet"
                    snapshot.balanceExpiry != null -> "Expires ${Formatters.date(snapshot.balanceExpiry)}"
                    else -> "Expiry not in the message"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
            )

            if (snapshot != null) {
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(
                        text = "Prepaid",
                        container = Color.White.copy(alpha = 0.14f),
                        content = Color.White,
                    )
                    if (!simLabel.isNullOrBlank()) {
                        Pill(
                            text = simLabel,
                            container = Color.White.copy(alpha = 0.14f),
                            content = Color.White,
                        )
                    }
                    Pill(
                        text = "Updated ${Formatters.relative(snapshot.receivedAt)}",
                        container = Color.White.copy(alpha = 0.14f),
                        content = Color.White,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "View raw message",
                    modifier = Modifier.clickable(onClick = onViewRaw),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun StatGrid(snapshot: AccountSnapshot) {
    val data = snapshot.total(BucketCategory.DATA)
    val onnet = snapshot.total(BucketCategory.ONNET_MINUTES)
    val offnet = snapshot.total(BucketCategory.OFFNET_MINUTES)
    val sms = snapshot.total(BucketCategory.SMS)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                progress = 1f,
                color = Teal700,
                value = Formatters.dataValue(data),
                unit = Formatters.dataUnit(data),
                label = "Data",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                progress = 1f,
                color = Green700,
                value = Formatters.compact(onnet),
                unit = "min",
                label = "On-net",
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                progress = 1f,
                color = Green700,
                value = Formatters.compact(offnet),
                unit = "min",
                label = "Off-net",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                progress = 1f,
                color = Gold300,
                value = Formatters.compact(sms),
                unit = "",
                label = "SMS",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CheckCard(
    simLabel: String?,
    state: CheckState,
    onCheck: () -> Unit,
    onImport: () -> Unit,
    onPaste: () -> Unit,
) {
    val busy = state is CheckState.Waiting && !state.timedOut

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
                        text = if (simLabel.isNullOrBlank()) {
                            "Sends the code on your phone's SIM"
                        } else {
                            "Sends the code on $simLabel"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                }
                CodeChip(code = "*125#")
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onCheck,
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (busy) "Contacting SCOM…" else "Check balance now",
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                    Text("Import SMS")
                }
                TextButton(onClick = onPaste, modifier = Modifier.weight(1f)) {
                    Text("Paste")
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    state: CheckState,
    onRetry: () -> Unit,
    onOpenDialer: () -> Unit,
    onPaste: () -> Unit,
    onCancel: () -> Unit,
) {
    val timedOut = state is CheckState.Waiting
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (timedOut) "No reply yet" else "Check did not finish",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Text(
                text = when {
                    timedOut -> "SCOM has not answered in 25 seconds. Some phones block " +
                        "*125# for other apps. Retry, open the dialer, or paste the message."
                    else -> (state as? CheckState.Failed)?.message
                        ?: "Something went wrong. Try again."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = onRetry) { Text("Retry") }
                TextButton(onClick = onOpenDialer) { Text("Open dialer") }
                TextButton(onClick = onPaste) { Text("Paste") }
                if (timedOut) {
                    TextButton(onClick = onCancel) { Text("Cancel") }
                }
            }
        }
    }
}

@Composable
private fun BundleGroupCard(group: BundleGroup) {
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
                        text = group.label,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (group.expiry == null) {
                            "No expiry in the message"
                        } else {
                            "Expires ${Formatters.date(group.expiry)}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                if (group.expiry != null) {
                    Pill(text = "ACTIVE")
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metric(
                    label = "Data",
                    value = group.bucket(BucketCategory.DATA)
                        ?.let { Formatters.dataText(it.remaining) } ?: "None",
                    modifier = Modifier.weight(1f),
                )
                Metric(
                    label = "On-net",
                    value = group.bucket(BucketCategory.ONNET_MINUTES)
                        ?.let { "${Formatters.compact(it.remaining)} min" } ?: "None",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metric(
                    label = "Off-net",
                    value = group.bucket(BucketCategory.OFFNET_MINUTES)
                        ?.let { "${Formatters.compact(it.remaining)} min" } ?: "None",
                    modifier = Modifier.weight(1f),
                )
                Metric(
                    label = "SMS",
                    value = group.bucket(BucketCategory.SMS)
                        ?.let { Formatters.compact(it.remaining) } ?: "None",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun OnboardingDialog(onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Before you start") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "MySCOM is an unofficial app. It is not connected to SCO or SCOM " +
                        "and it never buys packages, recharges or transfers credit.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "It sends *125# on your SIM and reads the reply from 1234 so it can " +
                        "show the balance and bundles. The check needs call and SMS permission.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Everything stays on this phone. You can remove history at any time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDone) { Text("Continue") }
        },
    )
}

@Composable
private fun PasteDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste the message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste the SMS from 1234. Nothing is sent anywhere.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    placeholder = { Text("Dear Customer Your current balance is…") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onSave(text) },
                enabled = text.isNotBlank(),
            ) {
                Text("Read message")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun RawDialog(snapshot: AccountSnapshot, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Raw message") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "From ${snapshot.sender} · ${Formatters.dateTime(snapshot.receivedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = snapshot.rawText,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
