package com.trove.journal.backup

import android.content.Context
import com.trove.journal.data.local.FileStorageService
import com.trove.journal.data.models.BackupManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupService(
    private val context: Context,
    private val fileStorage: FileStorageService
) {

    suspend fun createBackupArchive(): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cacheDir = context.cacheDir
            val backupFolder = File(cacheDir, "backups").apply { if (!exists()) mkdirs() }
            val timestamp = ZonedDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"))
            val zipFile = File(backupFolder, "trove-backup-$timestamp.zip")

            val entryFiles = fileStorage.entriesDir.listFiles { f -> f.extension == "json" } ?: emptyArray()
            val mediaFiles = fileStorage.mediaDir.walkTopDown().filter { it.isFile }.toList()

            val manifest = BackupManifest(
                format = "trove-backup",
                version = 1,
                createdAt = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                entryCount = entryFiles.size,
                appVersion = "1.0.0",
                mediaCount = mediaFiles.size
            )

            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                // 1. Write manifest.json
                val manifestJson = fileStorage.json.encodeToString(manifest)
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(manifestJson.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                // 2. Write trove-data contents
                val dirsToZip = listOf("entries", "media", "moods", "tags", "metadata")
                for (dirName in dirsToZip) {
                    val dir = File(fileStorage.rootDir, dirName)
                    if (dir.exists()) {
                        dir.walkTopDown().forEach { file ->
                            if (file.isFile) {
                                val relPath = file.relativeTo(fileStorage.rootDir).path.replace('\\', '/')
                                zos.putNextEntry(ZipEntry(relPath))
                                FileInputStream(file).use { fis ->
                                    fis.copyTo(zos)
                                }
                                zos.closeEntry()
                            }
                        }
                    }
                }
            }

            // Validate created zip
            val validation = inspectBackupArchive(zipFile)
            if (validation.isSuccess) {
                Result.success(zipFile)
            } else {
                Result.failure(validation.exceptionOrNull() ?: Exception("Backup validation failed"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    suspend fun inspectBackupArchive(zipFile: File): Result<BackupManifest> = withContext(Dispatchers.IO) {
        if (!zipFile.exists() || zipFile.length() == 0L) {
            return@withContext Result.failure(Exception("Backup file is empty or missing"))
        }

        try {
            var manifest: BackupManifest? = null
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "manifest.json") {
                        val content = zis.bufferedReader(Charsets.UTF_8).readText()
                        manifest = fileStorage.json.decodeFromString<BackupManifest>(content)
                        break
                    }
                    entry = zis.nextEntry
                }
            }

            if (manifest != null && manifest?.format == "trove-backup") {
                Result.success(manifest!!)
            } else {
                Result.failure(Exception("Invalid Trove backup: manifest missing or incompatible"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }
}
