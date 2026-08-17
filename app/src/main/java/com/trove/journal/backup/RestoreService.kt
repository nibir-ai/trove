package com.trove.journal.backup

import android.content.Context
import com.trove.journal.data.local.FileStorageService
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.local.SearchRepository
import com.trove.journal.data.models.BackupManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class RestoreService(
    private val context: Context,
    private val fileStorage: FileStorageService,
    private val backupService: BackupService,
    private val journalRepository: JournalRepository,
    private val moodRepository: MoodRepository,
    private val searchRepository: SearchRepository
) {

    suspend fun inspectArchive(zipFile: File): Result<BackupManifest> {
        return backupService.inspectBackupArchive(zipFile)
    }

    suspend fun restoreArchive(zipFile: File): Result<BackupManifest> = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        try {
            // 1. Unzip to staging
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val destFile = File(stagingDir, entry.name)
                    // Protect against Zip Slip vulnerability
                    if (!destFile.canonicalPath.startsWith(stagingDir.canonicalPath)) {
                        throw SecurityException("Zip entry is outside target dir: ${entry.name}")
                    }

                    if (entry.isDirectory) {
                        destFile.mkdirs()
                    } else {
                        destFile.parentFile?.mkdirs()
                        BufferedOutputStream(FileOutputStream(destFile)).use { bos ->
                            zis.copyTo(bos)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            // 2. Validate manifest from staging
            val manifestFile = File(stagingDir, "manifest.json")
            if (!manifestFile.exists()) {
                throw IllegalStateException("manifest.json not found in backup archive")
            }

            val manifest = fileStorage.json.decodeFromString<BackupManifest>(manifestFile.readText(Charsets.UTF_8))
            if (manifest.format != "trove-backup") {
                throw IllegalStateException("Incompatible backup format: ${manifest.format}")
            }
            if (manifest.version > 1) {
                throw IllegalStateException("Backup version ${manifest.version} is newer than supported version 1")
            }

            // 3. Create safety rollback copy of current data
            val safetyZip = backupService.createBackupArchive()

            // 4. Safely apply staged data to trove-data
            val targetDirs = listOf("entries", "media", "moods", "tags", "metadata")
            for (dirName in targetDirs) {
                val stagedSubDir = File(stagingDir, dirName)
                val targetSubDir = File(fileStorage.rootDir, dirName)
                if (stagedSubDir.exists()) {
                    if (targetSubDir.exists()) {
                        targetSubDir.deleteRecursively()
                    }
                    targetSubDir.mkdirs()
                    stagedSubDir.copyRecursively(targetSubDir, overwrite = true)
                }
            }

            // 5. Reload repositories and rebuild search index
            journalRepository.loadEntriesFromDisk()
            moodRepository.loadMoodHistory()
            searchRepository.rebuildIndexFromDisk()

            // Cleanup staging
            stagingDir.deleteRecursively()

            Result.success(manifest)
        } catch (e: Exception) {
            stagingDir.deleteRecursively()
            e.printStackTrace()
            Result.failure(e)
        }
    }
}
