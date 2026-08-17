package com.trove.journal.ui.journal

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.backup.ExportService
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.MoodBadge
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.util.DateFormatter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalListScreen(
    journalRepository: JournalRepository,
    preferencesRepository: PreferencesRepository,
    exportService: ExportService,
    onMenuClick: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToCalendar: () -> Unit
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val entries by journalRepository.entries.collectAsState()
    var selectedMoodFilter by remember { mutableStateOf<MoodType?>(null) }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val filteredEntries = remember(entries, selectedMoodFilter, selectedTagFilter) {
        entries.filter { entry ->
            val matchesMood = selectedMoodFilter == null || entry.mood.equals(selectedMoodFilter?.key, ignoreCase = true)
            val matchesTag = selectedTagFilter == null || entry.tags.any { it.equals(selectedTagFilter, ignoreCase = true) }
            matchesMood && matchesTag
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Journal",
            onMenuClick = onMenuClick,
            onToggleTheme = {
                scope.launch {
                    val nextTheme = if (colors.isDark) "light" else "dark"
                    preferencesRepository.setThemeMode(nextTheme)
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Search Bar & Filter trigger
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Search bar pill
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(colors.surfaceCard)
                            .clickable { onNavigateToSearch() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_search),
                                contentDescription = "Search",
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Search your entries…",
                                fontSize = 13.sp,
                                color = colors.textTertiary
                            )
                        }
                    }

                    // Filter Button
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (selectedMoodFilter != null || selectedTagFilter != null) colors.sage.copy(alpha = 0.2f) else colors.surfaceCard)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showFilterSheet = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_filter),
                            contentDescription = "Filter",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Entries",
                        fontFamily = LoraFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )

                    if (selectedMoodFilter != null || selectedTagFilter != null) {
                        Text(
                            text = "Clear filter",
                            fontSize = 12.sp,
                            color = colors.sage,
                            modifier = Modifier.clickable {
                                selectedMoodFilter = null
                                selectedTagFilter = null
                            }
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No entries yet",
                                fontFamily = LoraFontFamily,
                                fontSize = 18.sp,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap the pen below to write your first thought.",
                                fontSize = 12.sp,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    JournalEntryCard(
                        entry = entry,
                        onClick = { onNavigateToDetail(entry.id) },
                        onToggleFavorite = {
                            scope.launch { journalRepository.toggleFavorite(entry.id) }
                        },
                        onDelete = {
                            scope.launch { journalRepository.deleteEntry(entry.id) }
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(90.dp))
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = colors.surfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Filter Journal",
                    fontFamily = LoraFontFamily,
                    fontSize = 20.sp,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "By Mood",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MoodType.entries.forEach { mood ->
                        val isSelected = selectedMoodFilter == mood
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedMoodFilter = if (isSelected) null else mood
                                }
                                .padding(4.dp)
                        ) {
                            MoodBadge(mood = mood, size = 42.dp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = mood.title,
                                fontSize = 11.sp,
                                color = if (isSelected) colors.sage else colors.textSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "By Tag",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                val availableTags = listOf("clarity", "reflection", "growth", "gratitude", "peace", "self-care")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableTags.take(4).forEach { tag ->
                        val isSelected = selectedTagFilter == tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) colors.sage else colors.surfaceVariant)
                                .clickable {
                                    selectedTagFilter = if (isSelected) null else tag
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "#$tag",
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White else colors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
fun JournalEntryCard(
    entry: JournalEntry,
    onClick: UnitFunction = {},
    onToggleFavorite: UnitFunction = {},
    onDelete: UnitFunction = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTroveColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    TroveCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        backgroundColor = colors.surfaceCard,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = DateFormatter.formatEntryDate(entry.createdAt),
                    fontSize = 11.sp,
                    color = colors.textTertiary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = entry.displayTitle,
                    fontFamily = LoraFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = entry.excerpt,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    Text(
                        text = "•••",
                        fontSize = 14.sp,
                        color = colors.textTertiary,
                        modifier = Modifier
                            .clickable { menuExpanded = true }
                            .padding(4.dp)
                    )

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(colors.surfaceCard)
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (entry.favorite) "Unfavorite" else "Favorite") },
                            onClick = {
                                menuExpanded = false
                                onToggleFavorite()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Entry", color = Color(0xFFD32F2F)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val moodType = MoodType.fromKey(entry.mood)
                if (moodType != null) {
                    MoodBadge(mood = moodType, size = 36.dp)
                } else {
                    Spacer(modifier = Modifier.size(36.dp))
                }
            }
        }
    }
}

typealias UnitFunction = () -> Unit
