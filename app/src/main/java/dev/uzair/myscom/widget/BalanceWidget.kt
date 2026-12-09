package dev.uzair.myscom.widget

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.GlanceComposable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.ButtonDefaults
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.uzair.myscom.MainActivity
import dev.uzair.myscom.data.SnapshotRepository
import dev.uzair.myscom.data.model.AccountSnapshot
import dev.uzair.myscom.data.model.BucketCategory
import dev.uzair.myscom.telephony.BalanceChecker
import dev.uzair.myscom.telephony.SimManager
import dev.uzair.myscom.ui.theme.Gold300
import dev.uzair.myscom.ui.theme.Green900
import dev.uzair.myscom.util.Formatters
import dev.uzair.myscom.util.openHome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The balance card outside the app. It reads the newest Room snapshot and checks
 * the line from the same [BalanceChecker] path as Home.
 */
class BalanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching {
            SnapshotRepository(context).latest.first()
        }.getOrNull()
        provideContent { BalanceWidgetContent(snapshot) }
    }
}

class BalanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BalanceWidget()
}

/** Repaints every placed widget. Called after a snapshot is saved or cleared. */
object BalanceWidgetUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun refresh(context: Context) {
        val app = context.applicationContext
        scope.launch {
            runCatching { BalanceWidget().updateAll(app) }
        }
    }
}

private val Brand = ColorProvider(Green900)
private val Ink = ColorProvider(Color.White)
private val Muted = ColorProvider(Color.White.copy(alpha = 0.74f))
private val Accent = ColorProvider(Gold300)

@Composable
@GlanceComposable
private fun BalanceWidgetContent(snapshot: AccountSnapshot?) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(Brand)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .semantics { contentDescription = "Open MySCOM balance" }
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "MYSCOM · UNOFFICIAL",
                        style = TextStyle(
                            color = Accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = balanceText(snapshot),
                        style = TextStyle(
                            color = Ink,
                            fontSize = if (snapshot?.balance != null) 34.sp else 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
                FilledButton(
                    text = "Check",
                    onClick = actionRunCallback<CheckBalanceAction>(),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = Accent,
                        contentColor = Brand,
                    ),
                    modifier = GlanceModifier.height(40.dp),
                )
            }

            Spacer(GlanceModifier.height(12.dp))

            if (snapshot == null) {
                Text(
                    text = "Tap Check to send *125# and read the reply from 1234.",
                    style = TextStyle(color = Muted, fontSize = 11.sp),
                    maxLines = 2,
                )
            } else {
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    val data = snapshot.total(BucketCategory.DATA)
                    WidgetMetric(
                        label = "DATA",
                        value = Formatters.dataValue(data),
                        unit = Formatters.dataUnit(data),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    WidgetMetric(
                        label = "ON-NET",
                        value = Formatters.compact(snapshot.total(BucketCategory.ONNET_MINUTES)),
                        unit = "min",
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    WidgetMetric(
                        label = "OFF-NET",
                        value = Formatters.compact(snapshot.total(BucketCategory.OFFNET_MINUTES)),
                        unit = "min",
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    WidgetMetric(
                        label = "SMS",
                        value = Formatters.compact(snapshot.total(BucketCategory.SMS)),
                        unit = "",
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }

            Spacer(GlanceModifier.defaultWeight())

            Text(
                text = snapshot?.let { "Updated ${Formatters.relative(it.receivedAt)}" }
                    ?: "No check stored yet",
                style = TextStyle(color = Muted, fontSize = 10.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
@GlanceComposable
private fun WidgetMetric(
    label: String,
    value: String,
    unit: String,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = TextStyle(
                    color = Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (unit.isNotBlank()) {
                Spacer(GlanceModifier.width(2.dp))
                Text(
                    text = unit,
                    style = TextStyle(color = Muted, fontSize = 9.sp),
                    maxLines = 1,
                )
            }
        }
        Text(
            text = label,
            style = TextStyle(color = Muted, fontSize = 8.sp),
            maxLines = 1,
        )
    }
}

private fun balanceText(snapshot: AccountSnapshot?): String = when {
    snapshot == null -> "No check yet"
    snapshot.balance == null -> "No balance line"
    else -> "Rs ${Formatters.money(snapshot.balance)}"
}

/**
 * Starts the same check Home uses. If a permission is missing, the app opens
 * instead so the user sees the request and the progress.
 */
class CheckBalanceAction : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val app = context.applicationContext
        val missing = REQUIRED_PERMISSIONS.any {
            ContextCompat.checkSelfPermission(app, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing) {
            openHome(app, check = true)
            return
        }
        val line = SimManager(app).preferred()
        BalanceChecker.start(app, line?.subscriptionId ?: -1)
    }

    private companion object {
        val REQUIRED_PERMISSIONS = listOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.RECEIVE_SMS,
        )
    }
}
