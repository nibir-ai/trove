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
                    file.writeText(buildMarkdown(entries), Charsets.UTF_8)
                    Result.success(file)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    suspend fun exportEntry(entry: JournalEntry): Result<File> = withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            val safeTitle = entry.displayTitle
                .replace(Regex("[^a-zA-Z0-9-_ ]"), "")
                .trim()
                .take(40)
                .ifBlank { "entry" }
                .replace(' ', '-')
            val file = File(exportDir, "trove-$safeTitle.md")
            file.writeText(buildMarkdown(listOf(entry), single = true), Charsets.UTF_8)
            Result.success(file)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun buildMarkdown(entries: List<JournalEntry>, single: Boolean = false): String {
        val md = StringBuilder()
        if (!single) {
            md.append("# Trove Journal\n\n")
            md.append("Exported ${ZonedDateTime.now().format(DateTimeFormatter.RFC_1123_DATE_TIME)}\n\n")
            md.append("---\n\n")
        }
        for (entry in entries) {
            md.append("# ${entry.displayTitle}\n\n")
            md.append("**Date:** ${entry.createdAt}\n")
            if (entry.mood != null) md.append("**Mood:** ${entry.mood}\n")
            if (entry.tags.isNotEmpty()) md.append("**Tags:** ${entry.tags.joinToString(", ")}\n")
            if (!entry.location.isNullOrBlank()) md.append("**Location:** ${entry.location}\n")
            md.append("\n${entry.content}\n\n")
            if (!single) md.append("---\n\n")
        }
        return md.toString()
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

        val chooser = Intent.createChooser(intent, "Export from Trove").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
