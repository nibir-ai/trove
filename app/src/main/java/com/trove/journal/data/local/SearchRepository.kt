package com.trove.journal.data.local

import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.data.models.SearchIndex
import com.trove.journal.data.models.SearchIndexItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File

class SearchRepository(
    private val fileStorage: FileStorageService
) {
    private val indexFile = File(fileStorage.indexDir, "search-index.json")
    private val _index = MutableStateFlow<SearchIndex>(SearchIndex())
    val index: StateFlow<SearchIndex> = _index.asStateFlow()

    suspend fun loadIndex(): SearchIndex = withContext(Dispatchers.IO) {
        val content = fileStorage.readFile(indexFile)
        if (content != null) {
            try {
                val loaded = fileStorage.json.decodeFromString<SearchIndex>(content)
                _index.value = loaded
                return@withContext loaded
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        val rebuilt = rebuildIndexFromDisk()
        _index.value = rebuilt
        rebuilt
    }

    suspend fun rebuildIndexFromDisk(): SearchIndex = withContext(Dispatchers.IO) {
        val entryFiles = fileStorage.entriesDir.listFiles { f -> f.extension == "json" } ?: emptyArray()
        val items = mutableListOf<SearchIndexItem>()

        for (file in entryFiles) {
            val content = fileStorage.readFile(file) ?: continue
            try {
                val entry = fileStorage.json.decodeFromString<JournalEntry>(content)
                items.add(entryToSearchItem(entry))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val searchIndex = SearchIndex(items = items, lastIndexedAt = System.currentTimeMillis())
        saveIndexToDisk(searchIndex)
        _index.value = searchIndex
        searchIndex
    }

    suspend fun updateIndexFromEntries(entries: List<JournalEntry>) = withContext(Dispatchers.IO) {
        val items = entries.map { entryToSearchItem(it) }
        val searchIndex = SearchIndex(items = items, lastIndexedAt = System.currentTimeMillis())
        saveIndexToDisk(searchIndex)
        _index.value = searchIndex
    }

    suspend fun indexEntry(entry: JournalEntry) = withContext(Dispatchers.IO) {
        val currentItems = _index.value.items.toMutableList()
        val newItem = entryToSearchItem(entry)
        val existingIdx = currentItems.indexOfFirst { it.id == entry.id }
        if (existingIdx >= 0) {
            currentItems[existingIdx] = newItem
        } else {
            currentItems.add(0, newItem)
        }
        val updated = SearchIndex(items = currentItems, lastIndexedAt = System.currentTimeMillis())
        saveIndexToDisk(updated)
        _index.value = updated
    }

    suspend fun removeEntryFromIndex(id: String) = withContext(Dispatchers.IO) {
        val currentItems = _index.value.items.filterNot { it.id == id }
        val updated = SearchIndex(items = currentItems, lastIndexedAt = System.currentTimeMillis())
        saveIndexToDisk(updated)
        _index.value = updated
    }

    private suspend fun saveIndexToDisk(searchIndex: SearchIndex) {
        val jsonStr = fileStorage.json.encodeToString(searchIndex)
        fileStorage.atomicWrite(indexFile, jsonStr)
    }

    private fun entryToSearchItem(entry: JournalEntry): SearchIndexItem {
        val searchable = buildString {
            append(entry.title ?: "")
            append(" ")
            append(entry.content)
            append(" ")
            append(entry.tags.joinToString(" "))
            append(" ")
            append(entry.location ?: "")
        }.lowercase()

        return SearchIndexItem(
            id = entry.id,
            title = entry.displayTitle,
            searchableText = searchable,
            tags = entry.tags,
            mood = entry.mood,
            date = entry.createdAt,
            favorite = entry.favorite,
            hasMedia = entry.media.isNotEmpty()
        )
    }

    fun search(
        query: String,
        moodFilter: MoodType? = null,
        tagFilter: String? = null,
        favoriteOnly: Boolean = false
    ): List<SearchIndexItem> {
        val q = query.trim().lowercase()
        return _index.value.items.filter { item ->
            val matchesQuery = q.isEmpty() || item.searchableText.contains(q)
            val matchesMood = moodFilter == null || item.mood.equals(moodFilter.key, ignoreCase = true)
            val matchesTag = tagFilter == null || item.tags.any { it.equals(tagFilter, ignoreCase = true) }
            val matchesFavorite = !favoriteOnly || item.favorite
            matchesQuery && matchesMood && matchesTag && matchesFavorite
        }
    }
}
