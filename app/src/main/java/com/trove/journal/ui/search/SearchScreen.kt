package com.trove.journal.ui.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.SearchRepository
import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.journal.JournalEntryCard
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    searchRepository: SearchRepository,
    journalRepository: JournalRepository,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val colors = LocalTroveColors.current
    val scope = rememberCoroutineScope()

    val entries by journalRepository.entries.collectAsState()
    val searchIndex by searchRepository.index.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var selectedMood by remember { mutableStateOf<MoodType?>(null) }
    var entryPendingDelete by remember { mutableStateOf<JournalEntry?>(null) }

    val availableTags = remember(entries) { entries.flatMap { it.tags }.distinct().sorted() }
    val availableMoods = remember(entries) {
        entries.mapNotNull { MoodType.fromKey(it.mood) }.distinct()
    }

    val searchResults = remember(searchQuery, selectedTag, selectedMood, searchIndex, entries) {
        if (searchQuery.isBlank() && selectedTag == null && selectedMood == null) {
            emptyList()
        } else {
            val matchingItems = searchRepository.search(
                query = searchQuery,
                moodFilter = selectedMood,
                tagFilter = selectedTag
            )
            val matchingIds = matchingItems.map { it.id }.toSet()
            entries.filter { matchingIds.contains(it.id) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Search",
            onBackClick = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search Input Box
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(colors.surfaceCard)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            textStyle = TextStyle(
                                fontFamily = SansFontFamily,
                                fontSize = 14.sp,
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(colors.sage),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search entries, tags, or moments…",
                                        fontFamily = SansFontFamily,
                                        fontSize = 14.sp,
                                        color = colors.textTertiary
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier.weight(1f)
                        )

                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = colors.textTertiary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }
            }

            if (availableTags.isNotEmpty() || availableMoods.isNotEmpty()) item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filters",
                            fontFamily = LoraFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )

                        if (selectedTag != null || selectedMood != null) {
                            Text(
                                text = "Clear",
                                fontSize = 12.sp,
                                color = colors.sage,
                                modifier = Modifier.clickable {
                                    selectedTag = null
                                    selectedMood = null
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (availableTags.isNotEmpty()) {
                        Text(text = "Tags", fontSize = 12.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableTags.forEach { tag ->
                                val isSelected = selectedTag == tag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) colors.sage else colors.surfaceVariant)
                                        .clickable {
                                            selectedTag = if (isSelected) null else tag
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        fontSize = 12.sp,
                                        color = if (isSelected) Color.White else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (availableMoods.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "Moods", fontSize = 12.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableMoods.forEach { mood ->
                                val isSelected = selectedMood == mood
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) colors.sage else colors.surfaceVariant)
                                        .clickable {
                                            selectedMood = if (isSelected) null else mood
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = mood.title,
                                        fontSize = 12.sp,
                                        color = if (isSelected) Color.White else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Results or Recent Moments
            if (searchQuery.isNotEmpty() || selectedTag != null || selectedMood != null) {
                item {
                    Text(
                        text = "Results (${searchResults.size})",
                        fontFamily = LoraFontFamily,
                        fontSize = 16.sp,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (searchResults.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching entries.",
                                fontSize = 13.sp,
                                color = colors.textTertiary
                            )
                        }
                    }
                } else {
                    items(searchResults, key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            highlightQuery = searchQuery,
                            onClick = { onNavigateToDetail(entry.id) },
                            onToggleFavorite = { scope.launch { journalRepository.toggleFavorite(entry.id) } },
                            onDelete = { entryPendingDelete = entry }
                        )
                    }
                }
            } else if (entries.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent entries",
                        fontFamily = LoraFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(entries.take(3), key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            onClick = { onNavigateToDetail(entry.id) },
                            onToggleFavorite = { scope.launch { journalRepository.toggleFavorite(entry.id) } },
                            onDelete = { entryPendingDelete = entry }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }

    entryPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            containerColor = colors.surfaceCard,
            title = { Text("Delete this entry?", fontFamily = LoraFontFamily, color = colors.textPrimary) },
            text = { Text("“${pending.displayTitle}” will be permanently deleted.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { journalRepository.deleteEntry(pending.id) }
                        entryPendingDelete = null
                    }
                ) { Text("Delete", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDelete = null }) {
                    Text("Keep", color = colors.textSecondary)
                }
            }
        )
    }
}
