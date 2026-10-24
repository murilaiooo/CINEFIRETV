package com.cinefiretv

import android.app.Application
import android.util.Log
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/**
 * One-time private state transfer when moving from the user's debug installation to
 * a signed production build. The archive is supplied locally over ADB, never bundled
 * in the APK or fetched over the network.
 */
internal object ProductionLocalRestore {
    private const val ARCHIVE = "cinefiretv-private-migration.zip"
    private const val TAG = "CINEFIRETVLocalRestore"
    private val allowed = listOf(
        "shared_prefs/", "databases/", "files/", "no_backup/",
        "app_webview/", "app_textures/"
    )

    fun restoreOnce(app: Application) {
        if (BuildConfig.DEBUG) return
        val local = app.getExternalFilesDir(null) ?: return
        val archive = File(local, ARCHIVE)
        if (!archive.isFile) return

        val root = File(app.applicationInfo.dataDir).canonicalFile
        var count = 0
        var bytes = 0L
        try {
            ZipInputStream(BufferedInputStream(FileInputStream(archive))).use { zip ->
                while (true) {
                    val item = zip.nextEntry ?: break
                    val name = item.name.replace('\\', '/')
                    require(!name.startsWith("/") && !name.split('/').contains("..")) {
                        "Unsafe archive path"
                    }
                    require(allowed.any { name.startsWith(it) }) {
                        "Unexpected archive path"
                    }
                    val target = File(root, name).canonicalFile
                    require(target.path.startsWith(root.path + File.separator)) {
                        "Archive escaped data directory"
                    }
                    if (item.isDirectory) {
                        require(target.isDirectory || target.mkdirs()) {
                            "Cannot create directory"
                        }
                    } else {
                        require(target.parentFile?.isDirectory == true ||
                            target.parentFile?.mkdirs() == true) {
                            "Cannot create parent directory"
                        }
                        FileOutputStream(target).use { output ->
                            val chunk = ByteArray(16 * 1024)
                            while (true) {
                                val read = zip.read(chunk)
                                if (read < 0) break
                                bytes += read
                                require(bytes < 80L * 1024 * 1024) {
                                    "Archive exceeded size limit"
                                }
                                output.write(chunk, 0, read)
                            }
                        }
                    }
                    count++
                    require(count <= 300) { "Archive has too many entries" }
                    zip.closeEntry()
                }
            }
            require(count > 5) { "Migration archive is empty" }
            val marker = File(app.filesDir, "production-migration-status.txt")
            marker.writeText("restored=$count\nbytes=$bytes\nstatus=complete\n")
            check(archive.delete()) { "Could not remove imported archive" }
            Log.i(TAG, "Local state restored successfully ($count entries)")
        } catch (ex: Exception) {
            Log.e(TAG, "Local restore failed (archive retained for retry)", ex)
        }
    }
}
