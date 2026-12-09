package dev.uzair.myscom.speedtest

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

data class SpeedResult(
    val pingMs: Int,
    val jitterMs: Int,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val at: Instant,
    val server: String = SERVER_LABEL,
) {
    companion object {
        const val SERVER_LABEL = "Cloudflare"
    }
}

sealed interface SpeedState {
    data object Idle : SpeedState
    data class Running(val stage: String) : SpeedState
    data class Done(val result: SpeedResult) : SpeedState
    data class Failed(val message: String) : SpeedState
}

/**
 * Pings, downloads and uploads a few megabytes to a public speed-test endpoint.
 * Sizes are fixed so the data cost is predictable before the user taps Start.
 */
class SpeedTestRunner {

    suspend fun run(onStage: (String) -> Unit): Result<SpeedResult> = withContext(Dispatchers.IO) {
        suspend fun stage(name: String) {
            withContext(Dispatchers.Main) { onStage(name) }
        }
        runCatching {
            stage("Ping")
            val pings = pingSamples()
            if (pings.isEmpty()) error("Could not reach the test server.")

            stage("Download")
            val download = transfer(
                url = "$DOWN_URL?bytes=$DOWNLOAD_BYTES",
                body = null,
            )

            stage("Upload")
            val upload = transfer(
                url = UP_URL,
                body = ByteArray(UPLOAD_BYTES),
            )

            SpeedResult(
                pingMs = SpeedMath.ping(pings),
                jitterMs = SpeedMath.jitter(pings),
                downloadMbps = download.mbps,
                uploadMbps = upload.mbps,
                at = Instant.now(),
            )
        }
    }

    private fun pingSamples(): List<Int> {
        val samples = mutableListOf<Int>()
        repeat(PING_ROUNDS) {
            val started = System.nanoTime()
            var connection: HttpURLConnection? = null
            val ok = try {
                connection = openConnection("$DOWN_URL?bytes=1", null)
                connection.inputStream.readBytes()
                connection.responseCode in 200..299
            } catch (_: Exception) {
                false
            } finally {
                connection?.disconnect()
            }
            if (ok) samples += ((System.nanoTime() - started) / 1_000_000).toInt()
        }
        return samples
    }

    private data class Transfer(val mbps: Double)

    private fun transfer(url: String, body: ByteArray?): Transfer {
        var connection: HttpURLConnection? = null
        return try {
            connection = openConnection(url, body)
            val started = System.nanoTime()
            var bytes = 0L
            if (body == null) {
                connection.inputStream.use { input ->
                    bytes = copyCount(input)
                }
            } else {
                connection.outputStream.use { it.write(body) }
                bytes = body.size.toLong()
                // The response body is tiny; finishing it is the part that counts.
                connection.inputStream.use { it.readBytes() }
            }
            Transfer(SpeedMath.mbps(bytes, System.nanoTime() - started))
        } catch (_: Exception) {
            Transfer(0.0)
        } finally {
            connection?.disconnect()
        }
    }

    /** Reads the stream fully and reports how many bytes arrived. */
    private fun copyCount(input: InputStream): Long {
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
        }
        return total
    }

    private fun openConnection(url: String, body: ByteArray?): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "MySCOM/1.0 (Android)")
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (body != null) {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(body.size)
            connection.setRequestProperty("Content-Type", "application/octet-stream")
        }
        connection.connect()
        return connection
    }

    private companion object {
        const val DOWN_URL = "https://speed.cloudflare.com/__down"
        const val UP_URL = "https://speed.cloudflare.com/__up"
        const val PING_ROUNDS = 5
        const val DOWNLOAD_BYTES = 6_000_000
        const val UPLOAD_BYTES = 1_500_000
    }
}

/** The last few results, so the screen can show a trend without a database. */
object SpeedHistory {

    private const val PREFS = "speed_test"
    private const val KEY_RESULTS = "results"
    private const val MAX = 8

    fun load(context: Context): List<SpeedResult> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_RESULTS, null)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                SpeedResult(
                    pingMs = item.optInt("ping"),
                    jitterMs = item.optInt("jitter"),
                    downloadMbps = item.optDouble("down", 0.0),
                    uploadMbps = item.optDouble("up", 0.0),
                    at = Instant.parse(item.getString("at")),
                    server = item.optString("server", SpeedResult.SERVER_LABEL),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, result: SpeedResult) {
        val next = (listOf(result) + load(context)).take(MAX)
        val array = JSONArray()
        next.forEach { item ->
            array.put(
                JSONObject()
                    .put("ping", item.pingMs)
                    .put("jitter", item.jitterMs)
                    .put("down", item.downloadMbps)
                    .put("up", item.uploadMbps)
                    .put("at", item.at.toString())
                    .put("server", item.server),
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RESULTS, array.toString())
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_RESULTS).apply()
    }
}
