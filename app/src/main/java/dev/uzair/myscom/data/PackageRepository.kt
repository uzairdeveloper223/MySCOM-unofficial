package dev.uzair.myscom.data

import android.content.Context
import dev.uzair.myscom.data.model.TelecomPackage
import dev.uzair.myscom.parser.PackageCatalogParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

class PackageRepository(context: Context) {

    private val app = context.applicationContext
    private val cacheFile = File(app.filesDir, CACHE_FILE)
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun bundled(): List<TelecomPackage> = runCatching {
        app.assets.open("packages.json").bufferedReader().use { reader ->
            PackageCatalogParser.parse(reader.readText())
        }
    }.getOrDefault(emptyList())

    fun cached(): List<TelecomPackage>? = runCatching {
        if (!cacheFile.exists()) return@runCatching null
        PackageCatalogParser.parse(cacheFile.readText()).takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun cachedAt(): Long? {
        val stamp = prefs.getLong(KEY_LAST_FETCH, 0L)
        if (stamp > 0) return stamp
        return cacheFile.takeIf { it.exists() }?.lastModified()?.takeIf { it > 0 }
    }

    fun shouldRefresh(): Boolean {
        val last = cachedAt() ?: return true
        return System.currentTimeMillis() - last > REFRESH_INTERVAL_MS
    }

    suspend fun refresh(): Result<List<TelecomPackage>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = get(CATALOG_URL) ?: error("Empty response from the catalogue")
            val packages = PackageCatalogParser.parse(body)
            if (packages.isEmpty()) error("The catalogue had no SCOM packages")

            cacheFile.writeText(body)
            prefs.edit().putLong(KEY_LAST_FETCH, System.currentTimeMillis()).apply()
            packages
        }
    }

    private fun get(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "MySCOM/1.0 (Android)")
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val CATALOG_URL = "https://scom.com.pk/wp-json/gbh/v1/packages"
        const val CACHE_FILE = "package-catalog.json"
        const val PREFS = "package_catalog"
        const val KEY_LAST_FETCH = "last_fetch"
        val REFRESH_INTERVAL_MS: Long = TimeUnit.HOURS.toMillis(24)
    }
}
