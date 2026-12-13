package com.mirafuel.ledger.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.mirafuel.ledger.database.MiraFuelDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.exitProcess

/**
 * Full-database backup and restore (trips, ledger, calibration, service log, health
 * history). The backup is the SQLite file itself, so it also opens in any SQLite browser.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: MiraFuelDatabase
) {
    /** Writes a consistent copy of the database to the share cache and returns it. */
    suspend fun createBackup(): File = withContext(Dispatchers.IO) {
        // Flush the write-ahead log into the main file so the copy is complete.
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val src = context.getDatabasePath(MiraFuelDatabase.DATABASE_NAME)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val out = File(dir, "MiraFuelLedger_backup_$stamp.db")
        src.copyTo(out, overwrite = true)
        out
    }

    /**
     * Replaces the database with a backup picked by the user, then restarts the app so
     * every component reopens the restored data (Room migrates older backups on open).
     */
    suspend fun restoreBackup(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val tmp = File(context.cacheDir, "restore_candidate.db")
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { input.copyTo(it) }
            } ?: return@withContext Result.failure(IllegalArgumentException("Cannot open the selected file"))

            val header = tmp.inputStream().use { s -> ByteArray(16).also { s.read(it) } }
            if (String(header, Charsets.US_ASCII) != "SQLite format 3\u0000") {
                tmp.delete()
                return@withContext Result.failure(IllegalArgumentException("Not a Mira Fuel Ledger backup (.db) file"))
            }
            db.close()
            val target = context.getDatabasePath(MiraFuelDatabase.DATABASE_NAME)
            File(target.path + "-wal").delete()
            File(target.path + "-shm").delete()
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun restartApp() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (intent != null) context.startActivity(intent)
        exitProcess(0)
    }
}
