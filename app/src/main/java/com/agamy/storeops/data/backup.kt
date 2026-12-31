package com.agamy.storeops.data.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.agamy.storeops.data.local.StoreOpsDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: StoreOpsDatabase
) {
    fun exportBackup(destination: Uri) {
        checkpointDatabase()

        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        require(databaseFile.exists()) { "ملف قاعدة البيانات مش موجود" }

        val outputStream = context.contentResolver.openOutputStream(destination, "wt")
            ?: error("مش قادر أفتح ملف النسخة الاحتياطية للحفظ")

        outputStream.use { output ->
            databaseFile.inputStream().use { input ->
                input.copyTo(output)
            }
        }
    }

    fun restoreBackup(source: Uri) {
        val temporaryFile = File(context.cacheDir, "storeops-restore.db")

        try {
            val inputStream = context.contentResolver.openInputStream(source)
                ?: error("مش قادر أفتح ملف النسخة الاحتياطية")

            inputStream.use { input ->
                temporaryFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            validateBackup(temporaryFile)

            val databaseFile = context.getDatabasePath(DATABASE_NAME)
            databaseFile.parentFile?.mkdirs()

            database.close()

            temporaryFile.inputStream().use { input ->
                databaseFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            listOf("-wal", "-shm", "-journal").forEach { suffix ->
                File(databaseFile.path + suffix).delete()
            }
        } finally {
            temporaryFile.delete()
        }
    }

    private fun checkpointDatabase() {
        database.openHelper.writableDatabase
            .query("PRAGMA wal_checkpoint(TRUNCATE)")
            .use { cursor ->
                if (cursor.moveToFirst()) {
                    // تنفيذ الاستعلام نفسه هو المطلوب لنقل بيانات WAL للملف الأساسي.
                }
            }
    }

    private fun validateBackup(file: File) {
        require(file.length() > 0L) { "ملف النسخة الاحتياطية فاضي" }

        val header = ByteArray(SQLITE_HEADER.size)
        file.inputStream().use { input ->
            require(input.read(header) == header.size) {
                "الملف المختار مش نسخة احتياطية صالحة"
            }
        }
        require(header.contentEquals(SQLITE_HEADER)) {
            "الملف المختار مش قاعدة بيانات StoreOps"
        }

        val restoredDatabase = SQLiteDatabase.openDatabase(
            file.path,
            null,
            SQLiteDatabase.OPEN_READONLY
        )

        restoredDatabase.use { sqlite ->
            require(sqlite.version in 1..CURRENT_DATABASE_VERSION) {
                "إصدار النسخة الاحتياطية غير مدعوم"
            }

            val tables = mutableSetOf<String>()
            sqlite.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table'",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    tables += cursor.getString(0)
                }
            }

            require(REQUIRED_TABLES.all { it in tables }) {
                "الملف المختار مش نسخة احتياطية من StoreOps"
            }
        }
    }

    private companion object {
        const val DATABASE_NAME = "storeops.db"
        const val CURRENT_DATABASE_VERSION = 4

        val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        val REQUIRED_TABLES = setOf(
            "categories",
            "products",
            "stock_movements",
            "invoices",
            "invoice_items"
        )
    }
}
