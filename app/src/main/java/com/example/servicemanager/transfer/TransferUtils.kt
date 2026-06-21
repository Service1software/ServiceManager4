package com.example.servicemanager.transfer

import android.content.Context
import android.util.Log
import com.example.servicemanager.database.AppDatabase
import java.io.*
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object TransferUtils {

    private const val PREFS_NAME = "transfer_prefs"
    private const val KEY_NEEDS_RESTORE = "needs_restore"

    fun setNeedsRestore(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_NEEDS_RESTORE, value).apply()
    }

    fun getNeedsRestore(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_NEEDS_RESTORE, false)
    }

    fun getLocalIpAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces().asSequence().toList()
            val wifiInterface = interfaces.find { it.name.contains("wlan") || it.name.contains("ap") }
            if (wifiInterface != null) {
                val addr = wifiInterface.inetAddresses.asSequence()
                    .find { it is Inet4Address && !it.isLoopbackAddress }
                if (addr != null) return addr.hostAddress
            }
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val addr = intf.inetAddresses.asSequence()
                    .find { it is Inet4Address && !it.isLoopbackAddress }
                if (addr != null) return addr.hostAddress
            }
        } catch (e: Exception) {
            Log.e("TransferUtils", "Error getting IP", e)
        }
        return null
    }

    fun createBackupZip(context: Context, outputFile: File): String {
        AppDatabase.closeDatabase()
        val dbPath = context.getDatabasePath("service_manager_database")
        val dbShm = File(dbPath.absolutePath + "-shm")
        val dbWal = File(dbPath.absolutePath + "-wal")
        val filesDir = context.filesDir

        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
            if (dbPath.exists()) zipFile(dbPath, "database/db", zos)
            if (dbShm.exists()) zipFile(dbShm, "database/db-shm", zos)
            if (dbWal.exists()) zipFile(dbWal, "database/db-wal", zos)

            filesDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.endsWith(".jpg") || file.name.endsWith(".webp") || file.name.endsWith(".png"))) {
                    zipFile(file, "files/${file.name}", zos)
                }
            }
        }
        return ""
    }

    private fun zipFile(file: File, fileName: String, zos: ZipOutputStream) {
        val entry = ZipEntry(fileName)
        zos.putNextEntry(entry)
        file.inputStream().use { it.copyTo(zos) }
        zos.closeEntry()
    }

    fun checkAndRestore(context: Context) {
        if (!getNeedsRestore(context)) return
        
        val zipFile = File(context.cacheDir, "received_backup.zip")
        if (!zipFile.exists()) {
            setNeedsRestore(context, false)
            return
        }

        val tempDir = File(context.cacheDir, "restore_temp")
        tempDir.deleteRecursively()
        tempDir.mkdirs()

        try {
            // 1. Unpacking
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val outFile = File(tempDir, entry.name)
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { out -> zis.copyTo(out) }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            // 2. Replacing files
            AppDatabase.closeDatabase()
            
            val dbPath = context.getDatabasePath("service_manager_database")
            val newDb = File(tempDir, "database/db")
            if (newDb.exists()) {
                // Delete old files first
                File(dbPath.absolutePath).delete()
                File(dbPath.absolutePath + "-shm").delete()
                File(dbPath.absolutePath + "-wal").delete()

                newDb.copyTo(dbPath, overwrite = true)
                
                val newShm = File(tempDir, "database/db-shm")
                if (newShm.exists()) newShm.copyTo(File(dbPath.absolutePath + "-shm"), true)
                
                val newWal = File(tempDir, "database/db-wal")
                if (newWal.exists()) newWal.copyTo(File(dbPath.absolutePath + "-wal"), true)
            }

            val newFilesDir = File(tempDir, "files")
            if (newFilesDir.exists()) {
                newFilesDir.listFiles()?.forEach { file ->
                    file.copyTo(File(context.filesDir, file.name), true)
                }
            }

            Log.d("TransferUtils", "Restore successful")
        } catch (e: Exception) {
            Log.e("TransferUtils", "Restore failed", e)
        } finally {
            tempDir.deleteRecursively()
            zipFile.delete()
            setNeedsRestore(context, false)
        }
    }
}
