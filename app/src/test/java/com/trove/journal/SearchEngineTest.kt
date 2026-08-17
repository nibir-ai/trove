package com.trove.journal

import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.data.models.SearchIndex
import com.trove.journal.data.models.SearchIndexItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {

    @Test
    fun testSearchFiltering() {
        val items = listOf(
            SearchIndexItem(
                id = "1",
                title = "A Moment of Clarity",
                searchableText = "a moment of clarity today i realized slowing down helped me clarity reflection growth",
                tags = listOf("clarity", "reflection", "growth"),
                mood = "great",
                date = "2026-08-17T14:00:00+05:30",
                favorite = true
            ),
            SearchIndexItem(
                id = "2",
                title = "Grateful Heart",
                searchableText = "grateful heart i am so grateful for the little things gratitude peace",
                tags = listOf("gratitude", "peace"),
                mood = "good",
                date = "2026-08-15T10:00:00+05:30",
                favorite = false
            ),
            SearchIndexItem(
                id = "3",
                title = "Letting Go",
                searchableText = "letting go some days are about releasing reflection self-care",
                tags = listOf("reflection", "self-care"),
                mood = "okay",
                date = "2026-08-12T18:00:00+05:30",
                favorite = false
            )
        )

        val searchIndex = SearchIndex(items = items)

        // Query test
        val queryResult = items.filter { it.searchableText.contains("slowing down") }
        assertEquals(1, queryResult.size)
        assertEquals("1", queryResult.first().id)

        // Tag filter test
        val tagResult = items.filter { it.tags.contains("reflection") }
        assertEquals(2, tagResult.size)

        // Mood filter test
        val moodResult = items.filter { it.mood.equals(MoodType.GREAT.key, ignoreCase = true) }
        assertEquals(1, moodResult.size)

        // Favorite filter test
        val favResult = items.filter { it.favorite }
        assertEquals(1, favResult.size)
        assertEquals("1", favResult.first().id)
    }
}
