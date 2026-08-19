package com.trove.journal.ui.journal

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.MoodBadge
import com.trove.journal.ui.components.TroveIconButton
import com.trove.journal.ui.components.TagPill
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.JournalBody
import com.trove.journal.ui.theme.JournalTitle
import com.trove.journal.ui.theme.JournalMeta
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.TrovePillText
import com.trove.journal.ui.theme.TroveTitle
import com.trove.journal.util.DateFormatter
import kotlinx.coroutines.launch

private enum class JournalSort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    FAVORITES("Starred first")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalListScreen(
    journalRepository: JournalRepository,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToSearch: () -> Unit
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val entries by journalRepository.entries.collectAsState()
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var selectedMoodFilter by remember { mutableStateOf<MoodType?>(null) }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var selectedSort by remember { mutableStateOf(JournalSort.NEWEST) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var entryPendingDelete by remember { mutableStateOf<JournalEntry?>(null) }

    val availableTags = remember(entries) {
        entries.flatMap { it.tags }.distinct().sorted()
    }

    val filteredEntries = remember(entries, selectedCategoryFilter, selectedMoodFilter, selectedTagFilter, selectedSort) {
        val filtered = entries.filter { entry ->
            val matchesCategory = when (selectedCategoryFilter) {
                "Starred" -> entry.favorite
                "Photos" -> entry.media.any { !it.startsWith("audio/") }
                "Audio" -> entry.media.any { it.startsWith("audio/") }
                else -> true
            }
            val matchesMood = selectedMoodFilter == null || entry.mood.equals(selectedMoodFilter?.key, ignoreCase = true)
            val matchesTag = selectedTagFilter == null || entry.tags.any { it.equals(selectedTagFilter, ignoreCase = true) }
            matchesCategory && matchesMood && matchesTag
        }
        when (selectedSort) {
            JournalSort.NEWEST -> filtered.sortedByDescending { it.createdAt }
            JournalSort.OLDEST -> filtered.sortedBy { it.createdAt }
            JournalSort.FAVORITES -> filtered.sortedWith(
                compareByDescending<JournalEntry> { it.favorite }.thenByDescending { it.createdAt }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Journal",
            endContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TroveIconButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = "Search",
                        onClick = onNavigateToSearch
                    )
                    TroveIconButton(
                        icon = Icons.Outlined.FilterList,
                        contentDescription = "Filter",
                        onClick = { showFilterSheet = true },
                        containerColor = if (selectedMoodFilter != null || selectedTagFilter != null) colors.sageContainer else colors.surface,
                        tint = if (selectedMoodFilter != null || selectedTagFilter != null) colors.sage else colors.textPrimary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Category Pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val categories = listOf("All", "Starred", "Photos", "Audio")
                    categories.forEach { category ->
                        val isSelected = selectedCategoryFilter == category
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) (if (colors.isDark) colors.surfaceVariant else colors.surfaceCard) else colors.surface)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.border.copy(alpha = 0.8f) else colors.border.copy(alpha = 0.4f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    selectedCategoryFilter = category
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = when (category) {
                                    "All" -> "All (${entries.size})"
                                    else -> category
                                },
                                style = TrovePillText.copy(
                                    color = if (isSelected) colors.textPrimary else colors.textTertiary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            )
                        }
                    }

                    if (selectedMoodFilter != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.sageContainer)
                                .border(1.dp, colors.sage.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .clickable { selectedMoodFilter = null }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Mood: ${selectedMoodFilter?.title} ✕",
                                style = TrovePillText.copy(color = colors.sage)
                            )
                        }
                    }

                    if (selectedTagFilter != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.sageContainer)
                                .border(1.dp, colors.sage.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .clickable { selectedTagFilter = null }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "#$selectedTagFilter ✕",
                                style = TrovePillText.copy(color = colors.sage)
                            )
                        }
                    }
                }
            }

            // Stats & Sort Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredEntries.size} entries",
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textTertiary
                    )

                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceVariant.copy(alpha = 0.6f))
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Sort: ${selectedSort.label} ▾",
                                fontFamily = SansFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.sage
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier.background(colors.surfaceCard)
                        ) {
                            JournalSort.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = { Text(sort.label, fontFamily = SansFontFamily, fontSize = 13.sp) },
                                    onClick = {
                                        selectedSort = sort
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    TroveCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        backgroundColor = colors.surfaceCard
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp, horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No entries found",
                                    style = TroveTitle.copy(
                                        color = colors.textPrimary,
                                        fontSize = 16.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Clear filters or write something new.",
                                    fontFamily = SansFontFamily,
                                    fontSize = 12.sp,
                                    color = colors.textTertiary
                                )
                            }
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
                            entryPendingDelete = entry
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(90.dp))
            }
        }
    }

    entryPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            containerColor = colors.surfaceCard,
            title = {
                Text(
                    text = "Delete this entry?",
                    style = TroveTitle.copy(color = colors.textPrimary)
                )
            },
            text = {
                Text(
                    text = "“${pending.displayTitle}” will be permanently deleted.",
                    fontFamily = SansFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { journalRepository.deleteEntry(pending.id) }
                        entryPendingDelete = null
                    }
                ) {
                    Text("Delete", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryPendingDelete = null }) {
                    Text("Keep", color = colors.textSecondary)
                }
            }
        )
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
                    text = "Filter",
                    style = TroveTitle.copy(fontSize = 18.sp, color = colors.textPrimary)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "By Mood",
                    fontFamily = SansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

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
                                .background(if (isSelected) colors.sageContainer else Color.Transparent)
                                .clickable {
                                    selectedMoodFilter = if (isSelected) null else mood
                                }
                                .padding(6.dp)
                        ) {
                            MoodBadge(mood = mood, size = 38.dp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = mood.title,
                                fontFamily = SansFontFamily,
                                fontSize = 11.sp,
                                color = if (isSelected) colors.sage else colors.textSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                if (availableTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "By Tag",
                        fontFamily = SansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableTags.forEach { tag ->
                            val isSelected = selectedTagFilter == tag
                            TagPill(
                                tag = tag,
                                isSelected = isSelected,
                                onClick = {
                                    selectedTagFilter = if (isSelected) null else tag
                                }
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
    highlightQuery: String? = null,
    onClick: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTroveColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    val moodType = MoodType.fromKey(entry.mood)

    TroveCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        backgroundColor = colors.surfaceCard,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (moodType != null) {
                        MoodBadge(mood = moodType, size = 26.dp)
                    }

                    Text(
                        text = DateFormatter.formatEntryDate(entry.createdAt),
                        style = JournalMeta.copy(color = colors.textTertiary)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (entry.favorite) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Starred",
                            tint = colors.coral,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onToggleFavorite() }
                        )
                    }

                    Box {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = colors.textTertiary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { menuExpanded = true }
                        )

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(colors.surfaceCard)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (entry.favorite) "Unfavorite" else "Favorite",
                                        fontFamily = SansFontFamily,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleFavorite()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Delete entry",
                                        fontFamily = SansFontFamily,
                                        fontSize = 13.sp,
                                        color = colors.danger
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = highlightMatches(entry.displayTitle, highlightQuery, colors.sage.copy(alpha = 0.25f)),
                style = JournalTitle.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    color = colors.textPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (entry.excerpt.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = highlightMatches(entry.excerpt, highlightQuery, colors.sage.copy(alpha = 0.25f)),
                    style = JournalBody.copy(
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = colors.textSecondary
                    ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.tags.isNotEmpty() || entry.media.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (entry.media.any { it.startsWith("audio/") }) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.sageContainer.copy(alpha = 0.6f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = null,
                                    tint = colors.sage,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Audio",
                                    fontFamily = SansFontFamily,
                                    fontSize = 10.sp,
                                    color = colors.sage,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (entry.media.any { !it.startsWith("audio/") }) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Photo",
                                    fontFamily = SansFontFamily,
                                    fontSize = 10.sp,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    entry.tags.take(3).forEach { tag ->
                        TagPill(tag = tag)
                    }
                }
            }
        }
    }
}

private fun highlightMatches(text: String, query: String?, highlightColor: Color) = buildAnnotatedString {
    val needle = query?.trim().orEmpty()
    if (needle.isEmpty()) {
        append(text)
        return@buildAnnotatedString
    }

    var cursor = 0
    while (cursor < text.length) {
        val match = text.indexOf(needle, startIndex = cursor, ignoreCase = true)
        if (match < 0) {
            append(text.substring(cursor))
            break
        }
        append(text.substring(cursor, match))
        pushStyle(SpanStyle(background = highlightColor, fontWeight = FontWeight.SemiBold))
        append(text.substring(match, match + needle.length))
        pop()
        cursor = match + needle.length
    }
}
