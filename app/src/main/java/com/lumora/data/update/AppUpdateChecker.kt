package com.lumora.data.update

import android.content.Context
import android.util.Log
import com.lumora.BaseApplication
import okhttp3.Request
import org.json.JSONObject

/**
 * Looks for a newer CINEFIRETV on the owner's public GitHub releases. No token is used, so a
 * private repository or an empty release list simply reads as "no answer".
 */
class AppUpdateChecker(private val context: Context) {

    data class UpdateInfo(
        val latestVersion: String,
        val currentVersion: String,
        val downloadUrl: String,
        val releaseNotes: String,
        val isUpdateAvailable: Boolean,
    )

    internal data class Release(val version: String, val notes: String, val apkUrl: String)

    /** Null when the answer is unknown (offline, rate limited, nothing published). */
    suspend fun checkForUpdate(): UpdateInfo? = try {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$REPOSITORY/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "CINEFIRETV")
            .build()
        BaseApplication.instance.okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "Release check: HTTP ${response.code}")
                return@use null
            }
            parseRelease(response.body?.string().orEmpty())?.let { release ->
                val installed = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
                UpdateInfo(release.version, installed, release.apkUrl, release.notes,
                    compareVersions(release.version, installed) > 0)
            }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Release check failed: ${e.javaClass.simpleName}")
        null
    }

    companion object {
        private const val TAG = "AppUpdate"
        const val REPOSITORY = "murilaiooo/CINEFIRETV"

        /** Accepts only a finished release carrying an APK hosted by this repository. */
        internal fun parseRelease(body: String): Release? {
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
            if (json.optBoolean("draft") || json.optBoolean("prerelease")) return null
            val version = json.optString("tag_name").removePrefix("v").trim()
            if (!version.matches(Regex("\\d+(\\.\\d+)*"))) return null
            val assets = json.optJSONArray("assets") ?: return null
            val url = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                ?.optString("browser_download_url").orEmpty()
            if (!url.startsWith("https://github.com/$REPOSITORY/releases/download/")) return null
            return Release(version, json.optString("body").trim(), url)
        }

        /** The opening of the release text as plain lines: up to the first heading, whole lines only. */
        internal fun briefNotes(notes: String, limit: Int = 420): String {
            val lines = notes.lines().map { it.trim() }.dropWhile { it.isEmpty() || it.startsWith("#") }
                .takeWhile { !it.startsWith("#") }
                .filter { it.isNotEmpty() }
                .map { it.replace("**", "").replace("`", "").replace(Regex("^[-*] "), "• ") }
            var used = 0
            return lines.takeWhile { used += it.length + 1; used <= limit }.joinToString("\n")
        }

        /** Numeric per part: 10.0.10 is newer than 10.0.9. */
        internal fun compareVersions(a: String, b: String): Int {
            fun parts(v: String) = v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val left = parts(a)
            val right = parts(b)
            for (i in 0 until maxOf(left.size, right.size)) {
                val order = left.getOrElse(i) { 0 }.compareTo(right.getOrElse(i) { 0 })
                if (order != 0) return order
            }
            return 0
        }
    }
}
