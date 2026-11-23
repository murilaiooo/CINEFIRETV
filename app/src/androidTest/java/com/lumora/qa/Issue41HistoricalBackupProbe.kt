package com.lumora.qa

import android.app.Instrumentation
import android.net.Uri
import android.os.Build
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.lumora.data.backup.BackupManager
import com.lumora.data.backup.backupRawChecksum
import kotlinx.coroutines.runBlocking
import java.io.File

/** Rehearses a local JSON restore without opening the app UI or printing any backup values. */
internal object Issue41HistoricalBackupProbe {
    private const val MIGRATION_PACKAGE = "com.lumora.migrationqa"
    private const val INPUT_FILE = "issue41-restore-input.json"

    fun run(instrumentation: Instrumentation): String {
        val context = instrumentation.targetContext
        check(context.packageName == MIGRATION_PACKAGE &&
            instrumentation.context.packageName == "$MIGRATION_PACKAGE.test") {
            "Requires the dedicated migration package"
        }
        check(Build.VERSION.SDK_INT == 28 && Build.HARDWARE == "ranchu") {
            "Requires the Android 9 ranchu emulator"
        }

        val source = File(context.cacheDir, INPUT_FILE)
        var replay: File? = null
        try {
            check(source.isFile && source.length() in 1..8_388_608) { "Missing or oversized rehearsal input" }
            val sourceText = source.readText()
            val expected = JsonParser.parseString(sourceText).asJsonObject
            check(expected.get("checksum")?.asString == backupRawChecksum(sourceText)) {
                "Historical backup checksum did not match"
            }
            val manager = BackupManager(context)
            val restored = runBlocking { manager.importFrom(Uri.fromFile(source), confirmed = true) }
            check(restored.errorMessage == null) { "Backup import failed in the isolated package" }
            val outputFile = File.createTempFile("issue41-export-", ".json", context.cacheDir)
            replay = outputFile
            check(runBlocking { manager.exportTo(Uri.fromFile(outputFile)) }) { "Re-export failed" }
            val actualText = outputFile.readText()
            val actual = JsonParser.parseString(actualText).asJsonObject
            check(actual.get("checksum")?.asString == backupRawChecksum(actualText)) {
                "Re-export checksum did not match"
            }

            val sections = listOf(
                "iptvProviders", "mediaServers", "settings", "scraperSettings", "epgSources",
                "customGroups", "favoriteSeries", "favoriteChannels", "watchHistory",
                "recordingStorage", "recordingSchedules", "allPreferences", "userFiles"
            )
            val present = sections.filter { hasData(expected.get(it)) }
            check(present.isNotEmpty()) { "Backup contains no populated test sections" }
            val mismatched = present.filter { name ->
                val input = expected.get(name)
                val output = actual.get(name)
                when (name) {
                    "favoriteSeries", "favoriteChannels" ->
                        output?.isJsonArray != true || output.asJsonArray.toSet() != input.asJsonArray.toSet()
                    else -> !containsData(output, input)
                }
            }
            val matched = present - mismatched.toSet()
            val absent = sections - present.toSet()
            val status = if (mismatched.isEmpty()) "PASS" else "PARTIAL"
            return "$status isolated=$MIGRATION_PACKAGE matched=${matched.joinToString(",")} " +
                "mismatched=${mismatched.joinToString(",")} absent=${absent.joinToString(",")}"
        } finally {
            replay?.delete()
            source.delete()
        }
    }

    private fun hasData(value: JsonElement?): Boolean = when {
        value == null || value.isJsonNull -> false
        value.isJsonArray -> value.asJsonArray.size() > 0
        value.isJsonObject -> value.asJsonObject.entrySet().any { hasData(it.value) }
        else -> true
    }

    // A legacy export may omit fields written by the current exporter. Check every input value.
    private fun containsData(actual: JsonElement?, expected: JsonElement): Boolean = when {
        actual == null -> false
        expected.isJsonObject -> actual.isJsonObject && expected.asJsonObject.entrySet().all {
            containsData(actual.asJsonObject.get(it.key), it.value)
        }
        expected.isJsonArray -> actual.isJsonArray && actual.asJsonArray.size() == expected.asJsonArray.size() &&
            expected.asJsonArray.zip(actual.asJsonArray).all { (left, right) -> containsData(right, left) }
        else -> actual == expected
    }
}
