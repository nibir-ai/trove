package com.trove.journal.backup

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.models.JournalEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

enum class ExportFormat {
    ZIP_ARCHIVE,
    JSON_FILE,
    MARKDOWN_BUNDLE
}

class ExportService(
    private val context: Context,
    private val backupService: BackupService,
    private val journalRepository: JournalRepository
) {
    private val json = Json { prettyPrint = true }

    suspend fun exportJournal(format: ExportFormat): Result<File> = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val dateStr = ZonedDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"))

        try {
            when (format) {
                ExportFormat.ZIP_ARCHIVE -> {
                    backupService.createBackupArchive()
                }
                ExportFormat.JSON_FILE -> {
                    val entries = journalRepository.entries.value
                    val jsonString = json.encodeToString(entries)
                    val file = File(exportDir, "trove-export-$dateStr.json")
                    file.writeText(jsonString, Charsets.UTF_8)
                    Result.success(file)
                }
                ExportFormat.MARKDOWN_BUNDLE -> {
                    val entries = journalRepository.entries.value
                    val file = File(exportDir, "trove-journal-$dateStr.md")
                    val mdBuilder = StringBuilder()
                    mdBuilder.append("# Trove Journal Export\n\n")
                    mdBuilder.append("Exported on: ${ZonedDateTime.now().format(DateTimeFormatter.RFC_1123_DATE_TIME)}\n\n")
                    mdBuilder.append("---\n\n")

                    for (entry in entries) {
                        mdBuilder.append("## ${entry.displayTitle}\n\n")
                        mdBuilder.append("**Date:** ${entry.createdAt}\n")
                        if (entry.mood != null) mdBuilder.append("**Mood:** ${entry.mood}\n")
                        if (entry.tags.isNotEmpty()) mdBuilder.append("**Tags:** ${entry.tags.joinToString(", ")}\n")
                        if (!entry.location.isNullOrBlank()) mdBuilder.append("**Location:** ${entry.location}\n")
                        mdBuilder.append("\n${entry.content}\n\n")
                        mdBuilder.append("---\n\n")
                    }
                    file.writeText(mdBuilder.toString(), Charsets.UTF_8)
                    Result.success(file)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    fun shareExportedFile(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = when (file.extension) {
                "zip" -> "application/zip"
                "json" -> "application/json"
                "md" -> "text/markdown"
                else -> "*/*"
            }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooser = Intent.createChooser(intent, "Export Trove Journal").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
