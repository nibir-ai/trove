package com.trove.journal

import com.trove.journal.data.models.BackupManifest
import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ModelsAndSerializationTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun testJournalEntrySerialization() {
        val entry = JournalEntry(
            id = UUID.randomUUID().toString(),
            createdAt = "2026-08-17T14:00:00+05:30",
            updatedAt = "2026-08-17T14:10:00+05:30",
            title = "A quiet afternoon",
            content = "Today I felt strangely peaceful walking among the quiet trees.",
            mood = "great",
            tags = listOf("reflection", "peace"),
            promptId = null,
            location = "Botanical Garden",
            favorite = true,
            media = listOf("media/uuid/image-1.jpg")
        )

        val serialized = json.encodeToString(entry)
        assertTrue(serialized.contains("A quiet afternoon"))
        assertTrue(serialized.contains("Botanical Garden"))

        val deserialized = json.decodeFromString<JournalEntry>(serialized)
        assertEquals(entry.id, deserialized.id)
        assertEquals(entry.title, deserialized.title)
        assertEquals(entry.content, deserialized.content)
        assertEquals(entry.mood, deserialized.mood)
        assertEquals(entry.tags, deserialized.tags)
        assertTrue(deserialized.favorite)
        assertEquals(1, deserialized.media.size)
        assertEquals(10, deserialized.wordCount)
    }

    @Test
    fun testMoodTypeParsing() {
        assertEquals(MoodType.GREAT, MoodType.fromKey("great"))
        assertEquals(MoodType.GOOD, MoodType.fromKey("Good"))
        assertEquals(MoodType.OKAY, MoodType.fromKey("okay"))
        assertEquals(MoodType.LOW, MoodType.fromKey("low"))
        assertEquals(MoodType.STRUGGLING, MoodType.fromKey("struggling"))

        assertEquals(MoodType.GREAT, MoodType.fromLevel(5))
        assertEquals(MoodType.STRUGGLING, MoodType.fromLevel(1))
    }

    @Test
    fun testBackupManifestSerialization() {
        val manifest = BackupManifest(
            format = "trove-backup",
            version = 1,
            createdAt = "2026-08-17T14:00:00+05:30",
            entryCount = 427,
            appVersion = "1.1.2",
            mediaCount = 12
        )

        val serialized = json.encodeToString(manifest)
        assertTrue(serialized.contains("trove-backup"))
        assertTrue(serialized.contains("427"))

        val deserialized = json.decodeFromString<BackupManifest>(serialized)
        assertEquals("trove-backup", deserialized.format)
        assertEquals(1, deserialized.version)
        assertEquals(427, deserialized.entryCount)
        assertEquals(12, deserialized.mediaCount)
    }

    @Test
    fun testEntryExcerptGeneration() {
        val entryWithTitle = JournalEntry(
            id = "1",
            createdAt = "2026-08-17T14:00:00+05:30",
            updatedAt = "2026-08-17T14:00:00+05:30",
            title = "A Moment of Clarity",
            content = "Line one of the entry.\nLine two is also here."
        )
        assertEquals("A Moment of Clarity", entryWithTitle.displayTitle)
        assertTrue(entryWithTitle.excerpt.contains("Line one"))

        val untitledEntry = JournalEntry(
            id = "2",
            createdAt = "2026-08-17T14:00:00+05:30",
            updatedAt = "2026-08-17T14:00:00+05:30",
            title = null,
            content = "A gentle morning thought.\nThe rest of the story unfolds."
        )
        assertEquals("A gentle morning thought.", untitledEntry.displayTitle)
        assertEquals("The rest of the story unfolds.", untitledEntry.excerpt)
    }
}
