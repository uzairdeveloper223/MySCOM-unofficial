package dev.uzair.myscom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.uzair.myscom.alerts.ReminderScheduler
import dev.uzair.myscom.settings.AppSettings
import dev.uzair.myscom.ui.MyScomApp
import dev.uzair.myscom.ui.theme.MyScomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = AppSettings.get(this)
        ReminderScheduler.sync(this)
        val destination = intent?.getStringExtra(EXTRA_DESTINATION)
        val autoCheck = intent?.getBooleanExtra(EXTRA_CHECK, false) == true
        setContent {
            val appearance by settings.appearance.collectAsState()
            MyScomTheme(
                themeMode = appearance.themeMode,
                dynamicColor = appearance.dynamicColor,
            ) {
                MyScomApp(initialRoute = destination, autoCheck = autoCheck)
            }
        }
    }

    private companion object {
        const val EXTRA_DESTINATION = "destination"
        const val EXTRA_CHECK = "check_balance"
    }
}
