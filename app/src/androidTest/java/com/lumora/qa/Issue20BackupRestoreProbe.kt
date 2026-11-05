package com.lumora.qa

import android.app.Instrumentation
import android.content.Context
import android.net.Uri
import android.os.Build
import com.lumora.PREF_SUBTITLE_SIZE
import com.lumora.PREF_UI_LANGUAGE
import com.lumora.data.IptvProviderStore
import com.lumora.data.backup.BackupManager
import com.lumora.diagnostics.CrashReporter
import com.lumora.model.IptvProviderConfig
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * In-process backup probe, launched through Issue20ViewStressInstrumentation
 * with -e testMode backup. NEVER touches com.lumora or com.lumora.debug data.
 * The target app is a separately installed, empty com.lumora.qa sandbox.
 */
internal object Issue20BackupRestoreProbe {
    fun run(instrumentation: Instrumentation): String {
        check(instrumentation.context.packageName == "com.lumora.qa.test") {
            "Refusing unrelated test APK"
        }
        val context = instrumentation.targetContext
        check(context.packageName == "com.lumora.qa") {
            "Refusing to touch non-QA app data"
        }
        check(Build.VERSION.SDK_INT == 28 && Build.HARDWARE == "ranchu") {
            "Refusing non-Android-9 emulator"
        }

        val prefs = context.getSharedPreferences("iptv_prefs", Context.MODE_PRIVATE)
        // This is the disposable .qa UID only. Seed the entire fixture atomically.
        // CrashReporter seeds its default asynchronously on app startup, so relying on
        // that incidental preference used to make the restore count vary (8 vs 10).
        check(prefs.edit().clear()
            .putBoolean(CrashReporter.PREF_CRASH_REPORTS, false)
            .putString(PREF_UI_LANGUAGE, "fr")
            .putInt(PREF_SUBTITLE_SIZE, 3)
            .commit())
        val fixtureProvider = IptvProviderConfig(
            id = "issue20-restore-fixture", type = "m3u", name = "QA Fake Provider",
            url = "https://example.invalid/issue20.m3u", enabled = true,
            moviesEnabled = false, maxConnections = 2,
        )
        IptvProviderStore.save(prefs, listOf(fixtureProvider))

        val backupFile = File.createTempFile("issue20_synthetic_", ".json", context.cacheDir)
        val backupUri = Uri.fromFile(backupFile)
        val backup = BackupManager(context)
        check(runBlocking { backup.exportTo(backupUri) }) { "Synthetic export failed" }
        val exported = backupFile.readText(Charsets.UTF_8)
        check(exported.contains("\"checksum\"") && exported.length > 500) {
            "Synthetic export is missing required content"
        }

        check(prefs.edit()
            .putBoolean(CrashReporter.PREF_CRASH_REPORTS, true)
            .putString(PREF_UI_LANGUAGE, "de")
            .putInt(PREF_SUBTITLE_SIZE, 1)
            .commit())
        IptvProviderStore.save(prefs, emptyList())
        val restored = runBlocking { backup.importFrom(backupUri) }
        check(restored.errorMessage == null && restored.settingsImported == 10) {
            "Expected the stable 10-setting QA baseline; restored=${restored.settingsImported}: ${restored.errorMessage ?: "unexpected preference state"}"
        }
        check(prefs.getString(PREF_UI_LANGUAGE, null) == "fr")
        check(prefs.getInt(PREF_SUBTITLE_SIZE, -1) == 3)
        check(!prefs.getBoolean(CrashReporter.PREF_CRASH_REPORTS, true))
        check(restored.providersImported == 1)
        check(IptvProviderStore.load(prefs).single() == fixtureProvider)
        // Importing again into a populated store must demand user confirmation.
        val duplicateImport = runBlocking { backup.importFrom(backupUri) }
        check(duplicateImport.conflicts > 0 && duplicateImport.errorMessage == null) {
            "Existing provider must gate an unconfirmed import"
        }

        // A changed checksum must be rejected before even one setting is restored.
        val corrupted = exported.replaceFirst("\"value\": \"fr\"", "\"value\": \"es\"")
        check(corrupted != exported) { "Unable to construct checksum-tampering fixture" }
        backupFile.writeText(corrupted, Charsets.UTF_8)
        check(prefs.edit().putString(PREF_UI_LANGUAGE, "it").commit())
        val rejected = runBlocking { backup.importFrom(backupUri) }
        check(rejected.errorMessage?.contains("Checksum mismatch") == true) {
            "Modified backup must be rejected before restore"
        }
        check(prefs.getString(PREF_UI_LANGUAGE, null) == "it") {
            "Corrupt import changed an isolated test preference"
        }

        return "PASS isolated=com.lumora.qa exportBytes=${exported.toByteArray().size} " +
            "settingsImported=${restored.settingsImported} providersImported=1 " +
            "confirmationRequired=true checksumTamperRejected=true"
    }
}
