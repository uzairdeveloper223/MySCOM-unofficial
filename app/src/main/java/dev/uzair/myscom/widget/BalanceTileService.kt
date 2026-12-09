package dev.uzair.myscom.widget

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import dev.uzair.myscom.MainActivity
import dev.uzair.myscom.R
import dev.uzair.myscom.telephony.BalanceChecker
import dev.uzair.myscom.telephony.CheckState
import dev.uzair.myscom.telephony.SimManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Check balance from the Quick Settings shade. It uses the same checker and SIM
 * pick as Home, and opens the app when a permission is missing.
 */
class BalanceTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stateJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        stateJob = scope.launch {
            BalanceChecker.state.collect { render(it) }
        }
    }

    override fun onStopListening() {
        stateJob?.cancel()
        stateJob = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        if (!hasCheckPermissions()) {
            openApp()
            return
        }
        val line = SimManager(this).preferred()
        BalanceChecker.start(this, line?.subscriptionId ?: -1)
        render(BalanceChecker.state.value)
    }

    private fun render(state: CheckState) {
        val tile = qsTile ?: return
        val waiting = state is CheckState.Waiting && !state.timedOut
        tile.state = if (waiting) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_check)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                waiting -> getString(R.string.tile_checking)
                state is CheckState.Received -> getString(R.string.tile_done)
                state is CheckState.Failed -> getString(R.string.tile_needs_app)
                else -> getString(R.string.tile_subtitle)
            }
        }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_balance)
        tile.updateTile()
    }

    private fun hasCheckPermissions(): Boolean = listOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.RECEIVE_SMS,
    ).all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("destination", "home")
            .putExtra("check_balance", true)

        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
