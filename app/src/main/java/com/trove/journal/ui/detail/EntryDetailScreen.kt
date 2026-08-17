package com.trove.journal.ui.detail

import android.content.Intent
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.trove.journal.R
import com.trove.journal.backup.ExportFormat
import com.trove.journal.backup.ExportService
import com.trove.journal.data.local.FileStorageService
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.MoodBadge
import com.trove.journal.ui.components.InlineAudioPlayerCard
import com.trove.journal.ui.components.InlineImageCard
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Entry not found", color = colors.textSecondary)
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
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { onNavigateBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = "Back",
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Actions: Share & More Menu
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${entry.displayTitle}\n\n${entry.content}\n\n— Trove Journal"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Entry"))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(colors.surfaceCard)
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (entry.favorite) "Unfavorite" else "Favorite") },
                                onClick = {
                                    menuExpanded = false
                                    scope.launch { journalRepository.toggleFavorite(entry.id) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Markdown") },
                                onClick = {
                                    menuExpanded = false
                                    scope.launch {
                                        val result = exportService.exportJournal(ExportFormat.MARKDOWN_BUNDLE)
                                        if (result.isSuccess) {
                                            exportService.shareExportedFile(result.getOrThrow())
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Entry", color = Color(0xFFD32F2F)) },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            }

            // Scrollable Entry Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                // Header Title
                Text(
                    text = entry.displayTitle,
                    fontFamily = LoraFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    lineHeight = 34.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Mood and Date
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (moodType != null) {
                        MoodBadge(mood = moodType, size = 30.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = moodType.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.sage
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = "•", fontSize = 12.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = DateFormatter.formatDateTime(entry.createdAt),
                        fontSize = 12.sp,
                        color = colors.textTertiary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Tag Pills
                if (entry.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entry.tags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    fontSize = 11.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Attached media images if present
                if (entry.media.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        entry.media.forEach { relPath ->
                            val file = File(fileStorageService.rootDir, relPath)
                            Box(
                                modifier = Modifier
                                    .size(110.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            ) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = "Attached Photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }

                // Body content formatted cleanly with interactive checkboxes and comfortable spacing
                val lines = entry.content.split("\n")
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    lines.forEachIndexed { index, line ->
                        val trimmed = line.trimStart()
                        when {
                            trimmed.startsWith("- [ ] ") || trimmed.startsWith("☐   ") || trimmed.startsWith("☐ ") -> {
                                val textContent = when {
                                    trimmed.startsWith("- [ ] ") -> trimmed.removePrefix("- [ ] ")
                                    trimmed.startsWith("☐   ") -> trimmed.removePrefix("☐   ")
                                    else -> trimmed.removePrefix("☐ ")
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            val newLines = lines.toMutableList()
                                            newLines[index] = "- [x] $textContent"
                                            val updated = entry.copy(content = newLines.joinToString("\n"))
                                            scope.launch { journalRepository.saveEntry(updated) }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "☐",
                                        fontFamily = SansFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.sage
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = parseInlineMarkdown(textContent),
                                        fontFamily = SansFontFamily,
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp,
                                        letterSpacing = 0.3.sp,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                            trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") || trimmed.startsWith("☑   ") || trimmed.startsWith("☑ ") -> {
                                val textContent = when {
                                    trimmed.startsWith("- [x] ") -> trimmed.removePrefix("- [x] ")
                                    trimmed.startsWith("- [X] ") -> trimmed.removePrefix("- [X] ")
                                    trimmed.startsWith("☑   ") -> trimmed.removePrefix("☑   ")
                                    else -> trimmed.removePrefix("☑ ")
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            val newLines = lines.toMutableList()
                                            newLines[index] = "- [ ] $textContent"
                                            val updated = entry.copy(content = newLines.joinToString("\n"))
                                            scope.launch { journalRepository.saveEntry(updated) }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "☑",
                                        fontFamily = SansFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.sage
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = parseInlineMarkdown(textContent),
                                        fontFamily = SansFontFamily,
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp,
                                        letterSpacing = 0.3.sp,
                                        color = colors.textTertiary,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                }
                            }
                            trimmed.startsWith("> ") -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = parseInlineMarkdown(trimmed.removePrefix("> ")),
                                        fontFamily = SansFontFamily,
                                        fontSize = 15.sp,
                                        fontStyle = FontStyle.Italic,
                                        letterSpacing = 0.3.sp,
                                        color = colors.sage,
                                        lineHeight = 24.sp
                                    )
                                }
                            }
                            trimmed.startsWith("![") && trimmed.contains("](") -> {
                                val path = trimmed.substringAfter("](").substringBefore(")")
                                val file = File(fileStorageService.rootDir, path)
                                if (file.exists()) {
                                    InlineImageCard(
                                        imageFile = file,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                            trimmed.contains("(audio/") || trimmed.startsWith("🎙️") -> {
                                val path = if (trimmed.contains("](")) trimmed.substringAfter("](").substringBefore(")") else ""
                                val file = File(fileStorageService.rootDir, path)
                                if (file.exists()) {
                                    InlineAudioPlayerCard(
                                        audioFile = file,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                            else -> {
                                Text(
                                    text = com.trove.journal.ui.composer.RichTextHelper.markdownToAnnotatedString(line),
                                    fontFamily = SansFontFamily,
                                    fontSize = 15.sp,
                                    color = colors.textPrimary,
                                    lineHeight = 26.sp,
                                    letterSpacing = 0.3.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        // Floating Edit Pen FAB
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
                contentDescription = "Edit Entry",
                modifier = Modifier.size(24.dp)
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Entry?", fontFamily = LoraFontFamily) },
            text = { Text("This entry will be permanently removed from your journal files.") },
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
                    Text("Delete", color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

fun parseInlineMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            when {
                // Bold: **text**
                text.startsWith("**", cursor) -> {
                    val end = text.indexOf("**", cursor + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(text.substring(cursor + 2, end))
                        pop()
                        cursor = end + 2
                    } else {
                        append(text[cursor])
                        cursor++
                    }
                }
                // Underline: <u>text</u>
                text.startsWith("<u>", cursor) -> {
                    val end = text.indexOf("</u>", cursor + 3)
                    if (end != -1) {
                        pushStyle(SpanStyle(textDecoration = TextDecoration.Underline))
                        append(text.substring(cursor + 3, end))
                        pop()
                        cursor = end + 4
                    } else {
                        append(text[cursor])
                        cursor++
                    }
                }
                // Italic: *text*
                text.startsWith("*", cursor) -> {
                    val end = text.indexOf("*", cursor + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(text.substring(cursor + 1, end))
                        pop()
                        cursor = end + 1
                    } else {
                        append(text[cursor])
                        cursor++
                    }
                }
                else -> {
                    append(text[cursor])
                    cursor++
                }
            }
        }
    }
}
