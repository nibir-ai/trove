package com.trove.journal.data.models

import androidx.annotation.DrawableRes
import com.trove.journal.R
import kotlinx.serialization.Serializable

enum class MoodType(
    val title: String,
    val level: Int,
    @DrawableRes val iconRes: Int,
    val key: String
) {
    GREAT("Great", 5, R.drawable.mood_great, "great"),
    GOOD("Good", 4, R.drawable.mood_good, "good"),
    OKAY("Okay", 3, R.drawable.mood_okay, "okay"),
    LOW("Low", 2, R.drawable.mood_sad, "low"),
    STRUGGLING("Struggling", 1, R.drawable.mood_struggling, "struggling");

    companion object {
        fun fromKey(key: String?): MoodType? {
            if (key == null) return null
            return entries.find { it.key.equals(key, ignoreCase = true) || it.title.equals(key, ignoreCase = true) }
        }

        fun fromLevel(level: Int): MoodType {
            return entries.find { it.level == level } ?: OKAY
        }
    }
}

@Serializable
data class JournalEntry(
    val id: String,
    val createdAt: String,
    val updatedAt: String,
    val title: String? = null,
    val content: String = "",
    val mood: String? = null,
    val tags: List<String> = emptyList(),
    val promptId: String? = null,
    val promptQuestion: String? = null,
    val location: String? = null,
    val favorite: Boolean = false,
    val media: List<String> = emptyList()
) {
    val displayTitle: String
        get() = when {
            !title.isNullOrBlank() -> title
            content.isNotBlank() -> content.lines().firstOrNull { it.isNotBlank() }?.take(40) ?: "Untitled Entry"
            else -> "Untitled Entry"
        }

    val excerpt: String
        get() = if (content.isNotBlank()) {
            val lines = content.lines().filter { it.isNotBlank() }
            if (!title.isNullOrBlank() || lines.size <= 1) {
                lines.joinToString(" ").take(140)
            } else {
                lines.drop(1).joinToString(" ").take(140)
            }
        } else {
            "No content"
        }

    val wordCount: Int
        get() = content.split("\\s+".toRegex()).count { it.isNotBlank() }
}

@Serializable
data class DailyMood(
    val date: String, // YYYY-MM-DD
    val mood: String, // "great", "good", etc.
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class MoodHistory(
    val checkIns: Map<String, DailyMood> = emptyMap()
)

@Serializable
data class TagRegistry(
    val tags: List<String> = listOf("gratitude", "growth", "reflection", "peace", "self-care", "clarity")
)

@Serializable
data class SearchIndexItem(
    val id: String,
    val title: String,
    val searchableText: String,
    val tags: List<String> = emptyList(),
    val mood: String? = null,
    val date: String,
    val favorite: Boolean = false,
    val hasMedia: Boolean = false
)

@Serializable
data class SearchIndex(
    val items: List<SearchIndexItem> = emptyList(),
    val lastIndexedAt: Long = System.currentTimeMillis()
)

@Serializable
data class JournalMetadata(
    val createdAt: String,
    val entryCount: Int = 0,
    val totalWords: Int = 0,
    val lastModifiedAt: String,
    val appVersion: String = "1.1.0"
)

@Serializable
data class WordOfTheDay(
    val word: String,
    val phonetic: String? = null,
    val partOfSpeech: String,
    val definition: String,
    val quote: String? = null,
    val date: String,
    val backgroundAsset: String
)

enum class DiscoverCategoryType {
    REFLECTION,
    SELF_CARE,
    GUIDED_JOURNEYS
}

@Serializable
data class DiscoverPrompt(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val reflectionNotes: String,
    val supportingQuestions: List<String>,
    val categoryType: String = DiscoverCategoryType.REFLECTION.name
)

@Serializable
data class BackupManifest(
    val format: String = "trove-backup",
    val version: Int = 1,
    val createdAt: String,
    val entryCount: Int,
    val appVersion: String = "1.1.0",
    val mediaCount: Int = 0
)
