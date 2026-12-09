package dev.uzair.myscom.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode(val label: String) {
    SYSTEM("Follow system"),
    LIGHT("Light"),
    DARK("Dark"),
}

data class Appearance(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
)

/** Off by default: the app stays silent until the user asks for alerts. */
data class Alerts(
    val lowBalance: Boolean = false,
    val lowBalanceThreshold: Int = DEFAULT_LOW_BALANCE,
    val expiryReminders: Boolean = false,
) {
    companion object {
        const val DEFAULT_LOW_BALANCE = 50
    }
}

class AppSettings private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _appearance = MutableStateFlow(readAppearance())
    val appearance: StateFlow<Appearance> = _appearance.asStateFlow()

    private val _alerts = MutableStateFlow(readAlerts())
    val alerts: StateFlow<Alerts> = _alerts.asStateFlow()

    fun setLowBalanceAlert(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOW_BALANCE, enabled).apply()
        _alerts.update { it.copy(lowBalance = enabled) }
    }

    fun setExpiryReminders(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EXPIRY_REMINDERS, enabled).apply()
        _alerts.update { it.copy(expiryReminders = enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _appearance.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC, enabled).apply()
        _appearance.update { it.copy(dynamicColor = enabled) }
    }

    private fun readAppearance(): Appearance {
        val mode = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == mode } ?: ThemeMode.SYSTEM
        return Appearance(
            themeMode = themeMode,
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC, false),
        )
    }

    private fun readAlerts(): Alerts = Alerts(
        lowBalance = prefs.getBoolean(KEY_LOW_BALANCE, false),
        lowBalanceThreshold = prefs.getInt(KEY_LOW_THRESHOLD, Alerts.DEFAULT_LOW_BALANCE),
        expiryReminders = prefs.getBoolean(KEY_EXPIRY_REMINDERS, false),
    )

    companion object {
        private const val PREFS = "settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_DYNAMIC = "dynamic_color"
        private const val KEY_LOW_BALANCE = "alert_low_balance"
        private const val KEY_LOW_THRESHOLD = "alert_low_balance_threshold"
        private const val KEY_EXPIRY_REMINDERS = "alert_expiry_reminders"

        @Volatile
        private var instance: AppSettings? = null

        fun get(context: Context): AppSettings =
            instance ?: synchronized(this) {
                instance ?: AppSettings(context.applicationContext).also { instance = it }
            }
    }
}
