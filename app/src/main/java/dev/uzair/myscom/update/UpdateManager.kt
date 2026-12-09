package dev.uzair.myscom.update

import android.content.Context
import dev.uzair.myscom.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val releaseUrl: String,
    val notes: String,
    val publishedAt: String?,
    val mandatory: Boolean,
    val sha256: String?,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/**
 * Checks the latest release asset first, then a raw copy in the repo, then the
 * GitHub API. The API is only a fallback because anonymous calls are rate limited.
 */
object UpdateManager {

    private const val OWNER = "uzairdeveloper223"
    private const val REPO = "MySCOM-unofficial"
    private const val LATEST_JSON =
        "https://github.com/$OWNER/$REPO/releases/latest/download/latest.json"
    private const val RAW_JSON =
        "https://raw.githubusercontent.com/$OWNER/$REPO/main/updates/latest.json"
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"

    private const val PREFS = "updates"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_DISMISSED = "dismissed_version"
    private val CHECK_INTERVAL_MS = TimeUnit.HOURS.toMillis(24)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun checkIfStale(context: Context) {
        val last = prefs(context).getLong(KEY_LAST_CHECK, 0L)
        if (System.currentTimeMillis() - last < CHECK_INTERVAL_MS) return
        check(context, manual = false)
    }

    fun check(context: Context, manual: Boolean = true) {
        if (_state.value is UpdateState.Checking) return
        _state.value = UpdateState.Checking
        val app = context.applicationContext

        scope.launch {
            val info = fetchJson(LATEST_JSON)
                ?: fetchJson(RAW_JSON)
                ?: fetchFromApi()

            if (info == null) {
                _state.value = UpdateState.Failed("Could not reach GitHub.")
                return@launch
            }

            prefs(app).edit()
                .putLong(KEY_LAST_CHECK, System.currentTimeMillis())
                .apply()

            if (!isNewer(info)) {
                _state.value = UpdateState.UpToDate
                return@launch
            }

            val dismissed = prefs(app).getInt(KEY_DISMISSED, 0)
            _state.value = if (!manual && dismissed == dismissalKey(info)) {
                UpdateState.UpToDate
            } else {
                UpdateState.Available(info)
            }
        }
    }

    fun dismiss(context: Context, info: UpdateInfo) {
        prefs(context).edit()
            .putInt(KEY_DISMISSED, dismissalKey(info))
            .apply()
        _state.value = UpdateState.UpToDate
    }

    private fun dismissalKey(info: UpdateInfo): Int =
        if (info.versionCode > 0) info.versionCode else info.versionName.hashCode()

    private fun isNewer(info: UpdateInfo): Boolean {
        if (info.versionCode > 0) return info.versionCode > BuildConfig.VERSION_CODE
        return compareVersions(info.versionName, BuildConfig.VERSION_NAME) > 0
    }

    private fun compareVersions(a: String, b: String): Int {
        fun parts(value: String): List<Int> = value
            .trim()
            .removePrefix("v")
            .split(".", "-", "+")
            .mapNotNull { part -> part.takeWhile(Char::isDigit).toIntOrNull() }

        val left = parts(a)
        val right = parts(b)
        val size = maxOf(left.size, right.size)
        for (i in 0 until size) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return l.compareTo(r)
        }
        return 0
    }

    private fun fetchJson(url: String): UpdateInfo? = try {
        val body = get(url) ?: return null
        val json = JSONObject(body)
        val versionName = json.optString("versionName").ifBlank {
            json.optString("tag_name").removePrefix("v")
        }
        val versionCode = json.optInt("versionCode", 0)
        val apkUrl = json.optString("apkUrl").ifBlank {
            firstApkAsset(json) ?: ""
        }
        val releaseUrl = json.optString("releaseUrl").ifBlank {
            json.optString("html_url")
        }

        if (versionName.isBlank() || apkUrl.isBlank()) {
            null
        } else {
            UpdateInfo(
                versionName = versionName,
                versionCode = versionCode,
                apkUrl = apkUrl,
                releaseUrl = releaseUrl.ifBlank {
                    "https://github.com/$OWNER/$REPO/releases"
                },
                notes = json.optString("notes").ifBlank {
                    json.optString("body")
                }.take(1200),
                publishedAt = json.optString("publishedAt").ifBlank {
                    json.optString("published_at")
                }.ifBlank { null },
                mandatory = json.optBoolean("mandatory", false),
                sha256 = json.optString("sha256").ifBlank { null },
            )
        }
    } catch (_: Exception) {
        null
    }

    private fun fetchFromApi(): UpdateInfo? = fetchJson(API)

    private fun firstApkAsset(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                return asset.optString("browser_download_url").ifBlank { null }
            }
        }
        return null
    }

    private fun get(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty(
                "User-Agent",
                "MySCOM/${BuildConfig.VERSION_NAME} (Android ${android.os.Build.VERSION.SDK_INT})",
            )
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
