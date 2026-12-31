package com.example.languagebridge.data

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class UpdateInfo(
    val version: String,
    val apkUrl: String?,
    val pageUrl: String,
    val notes: String,
)

object UpdateChecker {
    private const val RELEASE_URL =
        "https://github.com/ViktorTimkin/LanguageBridge-HayRus/releases/"
    private const val LATEST_URL =
        "https://api.github.com/repos/ViktorTimkin/LanguageBridge-HayRus/releases/latest"

    suspend fun check(currentVersion: String): UpdateInfo? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(LATEST_URL).openConnection() as HttpURLConnection
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "HayRus-App")
            connection.connectTimeout = 8000
            connection.readTimeout = 8000

            if (connection.responseCode != 200) return@withContext null

            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.getString("tag_name")
            val latest = tag.removePrefix("v")
            val page = json.getString("html_url")
            if (!page.startsWith("${RELEASE_URL}tag/")) return@withContext null
            if (!isNewer(latest, currentVersion)) return@withContext null

            var apkUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val url = asset.optString("browser_download_url")
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true) &&
                        url.startsWith("${RELEASE_URL}download/$tag/")
                    ) {
                        apkUrl = url
                        break
                    }
                }
            }

            UpdateInfo(
                version = latest,
                apkUrl = apkUrl,
                pageUrl = page,
                notes = json.optString("body", ""),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun isNewer(latest: String, current: String): Boolean {
        val a = versionParts(latest) ?: return false
        val b = versionParts(current) ?: return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun versionParts(version: String): List<Int>? =
        version.split('.').map { part ->
            if (part.isEmpty() || part.any { it !in '0'..'9' }) return null
            part.toIntOrNull() ?: return null
        }
}
