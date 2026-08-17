package com.trove.journal.data.local

import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.JournalMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class JournalRepository(
    private val fileStorage: FileStorageService,
    private val searchRepo: SearchRepository,
    private val scope: CoroutineScope
) {
    private val _entries = MutableStateFlow<List<JournalEntry>>(emptyList())
    val entries: StateFlow<List<JournalEntry>> = _entries.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            loadEntriesFromDisk()
        }
    }

    suspend fun loadEntriesFromDisk() = withContext(Dispatchers.IO) {
        val files = fileStorage.entriesDir.listFiles { file -> file.extension == "json" } ?: emptyArray()
        val loaded = mutableListOf<JournalEntry>()

        for (file in files) {
            val content = fileStorage.readFile(file) ?: continue
            try {
                val entry = fileStorage.json.decodeFromString<JournalEntry>(content)
                loaded.add(entry)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Sort descending by createdAt
        val sorted = loaded.sortedByDescending { it.createdAt }
        _entries.value = sorted
        updateMetadata(sorted)
        searchRepo.updateIndexFromEntries(sorted)
    }

    suspend fun saveEntry(entry: JournalEntry): Boolean = withContext(Dispatchers.IO) {
        val file = File(fileStorage.entriesDir, "${entry.id}.json")
        val jsonStr = fileStorage.json.encodeToString(entry)
        val success = fileStorage.atomicWrite(file, jsonStr)

        if (success) {
            val current = _entries.value.toMutableList()
            val index = current.indexOfFirst { it.id == entry.id }
            if (index >= 0) {
                current[index] = entry
            } else {
                current.add(0, entry)
            }
            val sorted = current.sortedByDescending { it.createdAt }
            _entries.value = sorted
            updateMetadata(sorted)
            searchRepo.indexEntry(entry)
        }
        success
    }

    suspend fun getEntry(id: String): JournalEntry? = withContext(Dispatchers.IO) {
        _entries.value.find { it.id == id } ?: run {
            val file = File(fileStorage.entriesDir, "$id.json")
            val content = fileStorage.readFile(file) ?: return@withContext null
            try {
                fileStorage.json.decodeFromString<JournalEntry>(content)
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun deleteEntry(id: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(fileStorage.entriesDir, "$id.json")
        val deleted = fileStorage.deleteFile(file)
        if (deleted) {
            val mediaFolder = File(fileStorage.mediaDir, id)
            if (mediaFolder.exists()) {
                mediaFolder.deleteRecursively()
            }
            val updated = _entries.value.filterNot { it.id == id }
            _entries.value = updated
            updateMetadata(updated)
            searchRepo.removeEntryFromIndex(id)
        }
        deleted
    }

    suspend fun toggleFavorite(id: String): Boolean = withContext(Dispatchers.IO) {
        val entry = getEntry(id) ?: return@withContext false
        val updated = entry.copy(
            favorite = !entry.favorite,
            updatedAt = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        )
        saveEntry(updated)
    }

    private suspend fun updateMetadata(entries: List<JournalEntry>) {
        val totalWords = entries.sumOf { it.wordCount }
        val metadata = JournalMetadata(
            createdAt = entries.lastOrNull()?.createdAt ?: ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            entryCount = entries.size,
            totalWords = totalWords,
            lastModifiedAt = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        )
        val file = File(fileStorage.metadataDir, "journal-metadata.json")
        val jsonStr = fileStorage.json.encodeToString(metadata)
        fileStorage.atomicWrite(file, jsonStr)
    }
}
