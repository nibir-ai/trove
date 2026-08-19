package com.trove.journal.ui.detail

import android.content.Intent
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.backup.ExportService
import com.trove.journal.data.local.FileStorageService
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.InlineAudioPlayerCard
import com.trove.journal.ui.components.InlineImageCard
import com.trove.journal.ui.components.MoodBadge
import com.trove.journal.ui.components.TagPill
import com.trove.journal.ui.components.TroveIconButton
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.composer.RichTextHelper
import com.trove.journal.ui.theme.JournalBody
import com.trove.journal.ui.theme.JournalTitle
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.TroveTitle
import com.trove.journal.util.DateFormatter
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun EntryDetailScreen(
    entryId: String,
    journalRepository: JournalRepository,
    fileStorageService: FileStorageService,
    exportService: ExportService,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit
) {
    val colors = LocalTroveColors.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val entries by journalRepository.entries.collectAsState()
    val entry = remember(entries, entryId) { entries.find { it.id == entryId } }

    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (entry == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
        ) {
            TroveTopBar(title = "Journal", onBackClick = onNavigateBack)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Entry not found", fontFamily = SansFontFamily, color = colors.textSecondary)
            }
        }
        return
    }

    val moodType = MoodType.fromKey(entry.mood)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            TroveTopBar(
                onBackClick = onNavigateBack,
                endContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TroveIconButton(
                            icon = if (entry.favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            onClick = { scope.launch { journalRepository.toggleFavorite(entry.id) } },
                            tint = if (entry.favorite) colors.coral else colors.textPrimary
                        )

                        TroveIconButton(
                            icon = Icons.Default.Share,
                            contentDescription = "Share",
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${entry.displayTitle}\n\n${entry.content}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share entry"))
                            }
                        )

                        Box {
                            TroveIconButton(
                                icon = Icons.Default.MoreVert,
                                contentDescription = "More",
                                onClick = { menuExpanded = true }
                            )

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(colors.surfaceCard)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Export as Markdown", fontFamily = SansFontFamily, fontSize = 13.sp) },
                                    onClick = {
                                        menuExpanded = false
                                        scope.launch {
                                            val result = exportService.exportEntry(entry)
                                            if (result.isSuccess) {
                                                exportService.shareExportedFile(result.getOrThrow())
                                            }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete entry", fontFamily = SansFontFamily, fontSize = 13.sp, color = colors.danger) },
                                    onClick = {
                                        menuExpanded = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = entry.displayTitle,
                    style = JournalTitle.copy(
                        fontSize = 26.sp,
                        lineHeight = 34.sp,
                        color = colors.textPrimary
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (moodType != null) {
                        MoodBadge(mood = moodType, size = 26.dp)
                        Text(
                            text = moodType.title,
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.sage
                        )
                        Text(text = "•", fontSize = 12.sp, color = colors.textTertiary)
                    }
                    Text(
                        text = DateFormatter.formatDateTime(entry.createdAt),
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        color = colors.textTertiary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (entry.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entry.tags.forEach { tag ->
                            TagPill(tag = tag)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                val unplacedMedia = entry.media.filter { relPath ->
                    !relPath.startsWith("audio/") && !entry.content.contains(relPath)
                }
                if (unplacedMedia.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        unplacedMedia.forEach { relPath ->
                            val file = File(fileStorageService.rootDir, relPath)
                            if (file.exists()) {
                                InlineImageCard(imageFile = file)
                            }
                        }
                    }
                }

                val lines = remember(entry.content) { entry.content.split("\n") }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lines.forEachIndexed { index, line ->
                        val trimmed = line.trimStart()
                        val checkbox = RichTextHelper.parseCheckboxLine(trimmed)

                        when {
                            checkbox != null -> {
                                CheckboxLineRow(
                                    checked = checkbox.checked,
                                    content = RichTextHelper.markdownToAnnotatedString(checkbox.content),
                                    onToggle = {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        val newLines = lines.toMutableList()
                                        newLines[index] = if (checkbox.checked) {
                                            "- [ ] ${checkbox.content}"
                                        } else {
                                            "- [x] ${checkbox.content}"
                                        }
                                        val updated = entry.copy(content = newLines.joinToString("\n"))
                                        scope.launch { journalRepository.saveEntry(updated) }
                                    }
                                )
                            }
                            trimmed.startsWith("> ") -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = RichTextHelper.markdownToAnnotatedString(trimmed),
                                        style = JournalBody.copy(color = colors.textPrimary)
                                    )
                                }
                            }
                            line.trim().startsWith("![Photo](") && line.trim().endsWith(")") -> {
                                val relPath = line.trim().removePrefix("![Photo](").removeSuffix(")")
                                val file = File(fileStorageService.rootDir, relPath)
                                if (file.exists()) {
                                    InlineImageCard(imageFile = file)
                                }
                            }
                            line.trim().startsWith("🎙️ [Voice Note (") -> {
                                val relPath = line.substringAfter("](").substringBefore(")")
                                val durationText = line.substringAfter("🎙️ [Voice Note (").substringBefore(")]")
                                val file = File(fileStorageService.rootDir, relPath)
                                if (file.exists()) {
                                    InlineAudioPlayerCard(audioFile = file, title = "Voice Note ($durationText)")
                                }
                            }
                            line.isBlank() -> {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            else -> {
                                Text(
                                    text = RichTextHelper.markdownToAnnotatedString(line),
                                    style = JournalBody.copy(color = colors.textPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        FloatingActionButton(
            onClick = { onNavigateToEdit(entry.id) },
            containerColor = colors.sage,
            contentColor = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit entry",
                modifier = Modifier.size(24.dp)
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surfaceCard,
            title = { Text("Delete this entry?", style = TroveTitle.copy(color = colors.textPrimary)) },
            text = { Text("“${entry.displayTitle}” will be permanently deleted.", fontFamily = SansFontFamily, fontSize = 13.sp, color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            journalRepository.deleteEntry(entry.id)
                            onNavigateBack()
                        }
                    }
                ) {
                    Text("Delete", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Keep", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun CheckboxLineRow(
    checked: Boolean,
    content: androidx.compose.ui.text.AnnotatedString,
    onToggle: () -> Unit
) {
    val colors = LocalTroveColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (checked) "☑" else "☐",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.sage
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = content,
            style = JournalBody.copy(
                color = if (checked) colors.textTertiary else colors.textPrimary,
                textDecoration = if (checked) TextDecoration.LineThrough else null
            )
        )
    }
}
