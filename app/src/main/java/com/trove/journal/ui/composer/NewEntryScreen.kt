package com.trove.journal.ui.composer

import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.trove.journal.audio.AudioRecordingService
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.trove.journal.R
import com.trove.journal.data.local.DiscoverRepository
import com.trove.journal.data.local.FileStorageService
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.MoodBadge
import com.trove.journal.ui.components.InlineAudioPlayerCard
import com.trove.journal.ui.components.InlineImageCard
import com.trove.journal.ui.theme.JournalBody
import com.trove.journal.ui.theme.JournalTitle
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.util.DateFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Quiet autosave states shown in the composer top bar. */
private enum class SaveStatus { IDLE, SAVING, SAVED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewEntryScreen(
    entryId: String?,
    promptId: String?,
    initialMoodKey: String? = null,
    journalRepository: JournalRepository,
    moodRepository: MoodRepository,
    discoverRepository: DiscoverRepository,
    fileStorageService: FileStorageService,
    onNavigateBack: () -> Unit
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val initialEntryId = remember { entryId ?: UUID.randomUUID().toString() }
    var entryCreatedAt by remember { mutableStateOf(DateFormatter.nowIsoString()) }
    var entryFavorite by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var blocks by remember { mutableStateOf<List<JournalBlock>>(listOf(JournalBlock.Text())) }
    var activeBlockId by remember { mutableStateOf<String?>(null) }

    var selectedMood by remember { mutableStateOf<MoodType?>(MoodType.fromKey(initialMoodKey)) }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var location by remember { mutableStateOf<String?>(null) }
    var mediaPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoaded by remember { mutableStateOf(false) }

    // Live active format states (toggled on/off when typing)
    var activeBold by remember { mutableStateOf(false) }
    var activeItalic by remember { mutableStateOf(false) }
    var activeUnderline by remember { mutableStateOf(false) }

    var showMoodPickerSheet by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var locationInput by remember { mutableStateOf("") }
    var showToolbarOverflow by remember { mutableStateOf(false) }

    val attachedPrompt = remember(promptId) {
        if (promptId != null) discoverRepository.getPromptById(promptId) else null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = fileStorageService.saveMediaFile(initialEntryId, uri)
                if (savedPath != null) {
                    mediaPaths = mediaPaths + savedPath
                    val newBlocks = blocks.toMutableList()
                    val activeIdx = newBlocks.indexOfFirst { it.id == activeBlockId }.let { if (it == -1) newBlocks.size - 1 else it }

                    val imgBlock = JournalBlock.Image(relativePath = savedPath)
                    val nextBlock = JournalBlock.Text()

                    if (activeIdx >= 0 && activeIdx < newBlocks.size && newBlocks[activeIdx] is JournalBlock.Text) {
                        val activeTxt = newBlocks[activeIdx] as JournalBlock.Text
                        val cursor = activeTxt.content.selection.start.coerceIn(0, activeTxt.content.text.length)
                        val before = activeTxt.content.annotatedString.subSequence(0, cursor)
                        val after = activeTxt.content.annotatedString.subSequence(cursor, activeTxt.content.text.length)

                        newBlocks[activeIdx] = JournalBlock.Text(content = TextFieldValue(before, TextRange(before.length)))
                        newBlocks.add(activeIdx + 1, imgBlock)
                        newBlocks.add(activeIdx + 2, JournalBlock.Text(content = TextFieldValue(after, TextRange.Zero)))
                        activeBlockId = newBlocks[activeIdx + 2].id
                    } else {
                        newBlocks.add(imgBlock)
                        newBlocks.add(nextBlock)
                        activeBlockId = nextBlock.id
                    }
                    blocks = newBlocks
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            }
        }
    }

    // Audio Voice Note Recording
    val audioRecorderService = remember { AudioRecordingService(context) }
    val isRecordingAudio by audioRecorderService.isRecording.collectAsState()
    val recordingSeconds by audioRecorderService.elapsedSeconds.collectAsState()
    val recordingAmplitude by audioRecorderService.amplitude.collectAsState()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val audioFile = fileStorageService.createAudioRecordingFile(initialEntryId)
                audioRecorderService.startRecording(audioFile)
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
    }

    fun handleRecordClick() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (isRecordingAudio) {
            val recordedFile = audioRecorderService.stopRecording()
            if (recordedFile != null && recordedFile.exists()) {
                val relativePath = "audio/$initialEntryId/${recordedFile.name}"
                mediaPaths = mediaPaths + relativePath
                val formattedDur = String.format("%d:%02d", recordingSeconds / 60, recordingSeconds % 60)

                val newBlocks = blocks.toMutableList()
                val activeIdx = newBlocks.indexOfFirst { it.id == activeBlockId }.let { if (it == -1) newBlocks.size - 1 else it }

                val audioBlock = JournalBlock.Audio(relativePath = relativePath, durationText = formattedDur)
                val nextBlock = JournalBlock.Text()

                if (activeIdx >= 0 && activeIdx < newBlocks.size && newBlocks[activeIdx] is JournalBlock.Text) {
                    val activeTxt = newBlocks[activeIdx] as JournalBlock.Text
                    val cursor = activeTxt.content.selection.start.coerceIn(0, activeTxt.content.text.length)
                    val before = activeTxt.content.annotatedString.subSequence(0, cursor)
                    val after = activeTxt.content.annotatedString.subSequence(cursor, activeTxt.content.text.length)

                    newBlocks[activeIdx] = JournalBlock.Text(content = TextFieldValue(before, TextRange(before.length)))
                    newBlocks.add(activeIdx + 1, audioBlock)
                    newBlocks.add(activeIdx + 2, JournalBlock.Text(content = TextFieldValue(after, TextRange.Zero)))
                    activeBlockId = newBlocks[activeIdx + 2].id
                } else {
                    newBlocks.add(audioBlock)
                    newBlocks.add(nextBlock)
                    activeBlockId = nextBlock.id
                }
                blocks = newBlocks
            }
        } else {
            audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(entryId) {
        if (entryId != null) {
            val existing = journalRepository.getEntry(entryId)
            if (existing != null) {
                title = existing.title ?: ""
                blocks = RichTextHelper.parseMarkdownToBlocks(existing.content)
                activeBlockId = blocks.firstOrNull { it is JournalBlock.Text }?.id
                selectedMood = MoodType.fromKey(existing.mood)
                tags = existing.tags
                location = existing.location
                mediaPaths = existing.media
                entryCreatedAt = existing.createdAt
                entryFavorite = existing.favorite
            }
        } else if (attachedPrompt != null) {
            title = attachedPrompt.title
        } else if (initialMoodKey != null) {
            selectedMood = MoodType.fromKey(initialMoodKey)
        }
        isLoaded = true
    }

    var debounceJob by remember { mutableStateOf<Job?>(null) }

    // Autosave whisper state: drives the quiet "Saving… / Saved" top-bar indicator
    var saveStatus by remember { mutableStateOf(SaveStatus.IDLE) }

    fun triggerAutosave() {
        if (!isLoaded) return
        val markdown = RichTextHelper.blocksToMarkdown(blocks)
        val currentMedia = blocks.mapNotNull { block ->
            when (block) {
                is JournalBlock.Image -> block.relativePath
                is JournalBlock.Audio -> block.relativePath
                else -> null
            }
        }.ifEmpty { mediaPaths }
        if (title.isBlank() && markdown.isBlank() && currentMedia.isEmpty()) return

        debounceJob?.cancel()
        saveStatus = SaveStatus.SAVING
        debounceJob = scope.launch {
            delay(1200)
            val entry = JournalEntry(
                id = initialEntryId,
                createdAt = entryCreatedAt,
                updatedAt = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                title = title.ifBlank { null },
                content = markdown,
                mood = selectedMood?.key,
                tags = tags,
                promptId = promptId,
                location = location,
                favorite = entryFavorite,
                media = currentMedia
            )
            journalRepository.saveEntry(entry)
            saveStatus = SaveStatus.SAVED
        }
    }

    LaunchedEffect(title, blocks, selectedMood, tags, location, mediaPaths) {
        if (isLoaded) {
            triggerAutosave()
        }
    }

    fun handleFormatAction(format: RichFormatType) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val activeIdx = blocks.indexOfFirst { it.id == activeBlockId }.let { if (it == -1) blocks.indexOfFirst { b -> b is JournalBlock.Text } else it }
        if (activeIdx != -1 && blocks[activeIdx] is JournalBlock.Text) {
            val activeTxt = blocks[activeIdx] as JournalBlock.Text
            val sel = activeTxt.content.selection
            if (sel.min < sel.max) {
                val updated = RichTextHelper.toggleFormat(activeTxt.content, format, colors)
                val newBlocks = blocks.toMutableList()
                newBlocks[activeIdx] = activeTxt.copy(content = updated)
                blocks = newBlocks
            } else {
                when (format) {
                    RichFormatType.BOLD -> activeBold = !activeBold
                    RichFormatType.ITALIC -> activeItalic = !activeItalic
                    RichFormatType.UNDERLINE -> activeUnderline = !activeUnderline
                    RichFormatType.QUOTE,
                    RichFormatType.BULLET,
                    RichFormatType.NUMBERED,
                    RichFormatType.CHECKBOX -> {
                        val updated = RichTextHelper.toggleFormat(activeTxt.content, format, colors)
                        val newBlocks = blocks.toMutableList()
                        newBlocks[activeIdx] = activeTxt.copy(content = updated)
                        blocks = newBlocks
                    }
                }
            }
        }
    }

    fun saveAndExit() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        scope.launch {
            val markdown = RichTextHelper.blocksToMarkdown(blocks)
            val currentMedia = blocks.mapNotNull { block ->
                when (block) {
                    is JournalBlock.Image -> block.relativePath
                    is JournalBlock.Audio -> block.relativePath
                    else -> null
                }
            }.ifEmpty { mediaPaths }
            if (title.isNotBlank() || markdown.isNotBlank() || currentMedia.isNotEmpty()) {
                val entry = JournalEntry(
                    id = initialEntryId,
                    createdAt = entryCreatedAt,
                    updatedAt = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    title = title.ifBlank { null },
                    content = markdown,
                    mood = selectedMood?.key,
                    tags = tags,
                    promptId = promptId,
                    location = location,
                    favorite = entryFavorite,
                    media = currentMedia
                )
                journalRepository.saveEntry(entry)
            }
            onNavigateBack()
        }
    }

    // System back must flush pending autosave too — a journal never loses words
    BackHandler { saveAndExit() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border.copy(alpha = 0.5f), CircleShape)
                    .clickable { saveAndExit() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = when (saveStatus) {
                    SaveStatus.SAVING -> "Saving…"
                    SaveStatus.SAVED -> "Saved"
                    SaveStatus.IDLE -> if (entryId != null) "Edit entry" else "New entry"
                },
                fontFamily = SansFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (saveStatus == SaveStatus.SAVED) colors.sage else colors.textTertiary
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.sage)
                    .clickable { saveAndExit() }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Done",
                    fontFamily = SansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            // Smart aesthetic top header with selected mood & date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Mood capsule placed neatly at the top
                if (selectedMood != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceVariant.copy(alpha = 0.8f))
                            .border(
                                width = 1.dp,
                                color = colors.border.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showMoodPickerSheet = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Image(
                            painter = painterResource(id = selectedMood!!.iconRes),
                            contentDescription = selectedMood!!.title,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedMood!!.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.sage
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceVariant)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showMoodPickerSheet = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "+ Add feeling",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                    }
                }

                // Date subtitle
                Text(
                    text = DateFormatter.formatEntryDate(entryCreatedAt),
                    fontSize = 12.sp,
                    color = colors.textTertiary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = JournalTitle.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.sage),
                decorationBox = { innerTextField ->
                    if (title.isEmpty()) {
                        Text(
                            text = "Title (optional)",
                            style = JournalTitle,
                            color = colors.textTertiary
                        )
                    }
                    innerTextField()
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Tags & Location display
            if (tags.isNotEmpty() || location != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (location != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = location!!,
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                    tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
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
            }

            // Interactive Block-based Document Canvas (Text, Inline Audio Players, and Resizable Images)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                blocks.forEachIndexed { index, block ->
                    when (block) {
                        is JournalBlock.Text -> {
                            key(block.id) {
                                TextBlockField(
                                    block = block,
                                    isSingleBlock = blocks.size == 1,
                                    onFocus = { activeBlockId = block.id },
                                    onValueChange = { newValue ->
                                        activeBlockId = block.id
                                        val formatted = RichTextHelper.onKeystrokeChange(
                                            oldValue = block.content,
                                            newValue = newValue,
                                            activeBold = activeBold,
                                            activeItalic = activeItalic,
                                            activeUnderline = activeUnderline
                                        )
                                        val newBlocks = blocks.toMutableList()
                                        newBlocks[index] = block.copy(content = formatted)
                                        blocks = newBlocks
                                    },
                                    onSelectRange = { range ->
                                        val newBlocks = blocks.toMutableList()
                                        newBlocks[index] = block.copy(content = block.content.copy(selection = range))
                                        blocks = newBlocks
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    },
                                    onSelectAll = {
                                        val newBlocks = blocks.toMutableList()
                                        newBlocks[index] = block.copy(content = block.content.copy(selection = TextRange(0, block.content.text.length)))
                                        blocks = newBlocks
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    }
                                )
                            }
                        }
                        is JournalBlock.Image -> {
                            val imageFile = File(fileStorageService.rootDir, block.relativePath)
                            if (imageFile.exists()) {
                                InlineImageCard(
                                    imageFile = imageFile,
                                    initialWidthFraction = block.widthFraction,
                                    onWidthFractionChange = { newFrac ->
                                        val newBlocks = blocks.toMutableList()
                                        newBlocks[index] = block.copy(widthFraction = newFrac)
                                        blocks = newBlocks
                                    },
                                    onDelete = {
                                        val newBlocks = blocks.toMutableList()
                                        val removed = newBlocks.removeAt(index)
                                        if (removed is JournalBlock.Image) {
                                            mediaPaths = mediaPaths.filter { it != removed.relativePath }
                                        }
                                        if (newBlocks.isEmpty()) newBlocks.add(JournalBlock.Text())
                                        blocks = newBlocks
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    }
                                )
                            }
                        }
                        is JournalBlock.Audio -> {
                            val audioFile = File(fileStorageService.rootDir, block.relativePath)
                            if (audioFile.exists()) {
                                InlineAudioPlayerCard(
                                    audioFile = audioFile,
                                    title = "Voice Note (${block.durationText})",
                                    onDelete = {
                                        val newBlocks = blocks.toMutableList()
                                        val removed = newBlocks.removeAt(index)
                                        if (removed is JournalBlock.Audio) {
                                            mediaPaths = mediaPaths.filter { it != removed.relativePath }
                                        }
                                        if (newBlocks.isEmpty()) newBlocks.add(JournalBlock.Text())
                                        blocks = newBlocks
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    }
                                )
                            }
                        }
                    }
                }

                // Tap target at the bottom to continue writing below any media
                if (blocks.lastOrNull() !is JournalBlock.Text || (blocks.last() as JournalBlock.Text).content.text.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val newBlocks = blocks.toMutableList()
                                if (newBlocks.lastOrNull() !is JournalBlock.Text) {
                                    val newText = JournalBlock.Text()
                                    newBlocks.add(newText)
                                    blocks = newBlocks
                                    activeBlockId = newText.id
                                } else {
                                    activeBlockId = newBlocks.last().id
                                }
                            }
                    )
                }
            }
        }

        // Floating Formatting Pill Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (!isRecordingAudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComposerToolButton(active = activeBold, onClick = { handleFormatAction(RichFormatType.BOLD) }) {
                        Icon(
                            imageVector = Icons.Outlined.FormatBold,
                            contentDescription = "Bold",
                            tint = if (activeBold) colors.sage else colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    ComposerToolButton(active = activeItalic, onClick = { handleFormatAction(RichFormatType.ITALIC) }) {
                        Icon(
                            imageVector = Icons.Outlined.FormatItalic,
                            contentDescription = "Italic",
                            tint = if (activeItalic) colors.sage else colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    ComposerToolButton(active = activeUnderline, onClick = { handleFormatAction(RichFormatType.UNDERLINE) }) {
                        Icon(
                            imageVector = Icons.Outlined.FormatUnderlined,
                            contentDescription = "Underline",
                            tint = if (activeUnderline) colors.sage else colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    ComposerToolButton(onClick = { handleFormatAction(RichFormatType.BULLET) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                            contentDescription = "Bullet list",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    ComposerToolButton(onClick = { handleFormatAction(RichFormatType.CHECKBOX) }) {
                        Icon(
                            imageVector = Icons.Outlined.CheckBox,
                            contentDescription = "Checkbox",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    ComposerToolButton(onClick = { photoPickerLauncher.launch("image/*") }) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Add photo",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    ComposerToolButton(onClick = { handleRecordClick() }) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice note",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        ComposerToolButton(onClick = { showToolbarOverflow = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showToolbarOverflow,
                            onDismissRequest = { showToolbarOverflow = false },
                            modifier = Modifier.background(colors.surfaceCard)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.FormatQuote, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Quote", color = colors.textPrimary, fontSize = 13.sp)
                                    }
                                },
                                onClick = {
                                    showToolbarOverflow = false
                                    handleFormatAction(RichFormatType.QUOTE)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("1.", fontFamily = SansFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Numbered list", color = colors.textPrimary, fontSize = 13.sp)
                                    }
                                },
                                onClick = {
                                    showToolbarOverflow = false
                                    handleFormatAction(RichFormatType.NUMBERED)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.LocalOffer, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(if (tags.isNotEmpty()) "Tags (${tags.size})" else "Tags", color = colors.textPrimary, fontSize = 13.sp)
                                    }
                                },
                                onClick = {
                                    showToolbarOverflow = false
                                    showTagSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Place, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(location ?: "Location", color = colors.textPrimary, fontSize = 13.sp, maxLines = 1)
                                    }
                                },
                                onClick = {
                                    showToolbarOverflow = false
                                    showLocationDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // Live recording bar replaces the toolbar while capturing audio
            if (isRecordingAudio) {
                RecordingBar(
                    recordingSeconds = recordingSeconds,
                    amplitude = (recordingAmplitude / 32767f).coerceIn(0f, 1f),
                    onCancel = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        audioRecorderService.cancelRecording()
                    },
                    onAttach = { handleRecordClick() }
                )
            }
        }
    }

    // Mood Selector Bottom Sheet
    if (showMoodPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoodPickerSheet = false },
            containerColor = colors.surfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "How are you feeling?",
                    fontFamily = LoraFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MoodType.entries.forEach { mood ->
                        val isSelected = selectedMood == mood
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    selectedMood = mood
                                    showMoodPickerSheet = false
                                }
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.sage.copy(alpha = 0.25f) else Color.Transparent)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.dp,
                                        color = if (isSelected) colors.sage else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = mood.iconRes),
                                    contentDescription = mood.title,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = mood.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) colors.sage else colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Tag Editor Bottom Sheet
    if (showTagSheet) {
        var newTagInput by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showTagSheet = false },
            containerColor = colors.surfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "Add Tags",
                    fontFamily = LoraFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        placeholder = { Text("e.g. gratitude, nature") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (newTagInput.isNotBlank() && !tags.contains(newTagInput.trim())) {
                                tags = tags + newTagInput.trim().lowercase()
                                newTagInput = ""
                            }
                        }
                    ) {
                        Text("Add", color = colors.sage, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Display active tags
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceVariant)
                                .clickable {
                                    tags = tags - tag
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "#$tag ✕",
                                fontSize = 12.sp,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Location Dialog
    if (showLocationDialog) {
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text("Add Location", fontFamily = LoraFontFamily) },
            text = {
                TextField(
                    value = locationInput,
                    onValueChange = { locationInput = it },
                    placeholder = { Text("e.g. Kyoto, Japan") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        location = locationInput.ifBlank { null }
                        showLocationDialog = false
                    }
                ) {
                    Text("Done", color = colors.sage)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

/** Compact 36.dp composer toolbar button with a quiet active (sage) state. */
@Composable
private fun ComposerToolButton(
    onClick: () -> Unit,
    active: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tool_scale"
    )

    val bg by animateColorAsState(
        targetValue = if (active) colors.sage.copy(alpha = 0.25f) else Color.Transparent,
        animationSpec = tween(200),
        label = "tool_bg"
    )
    Box(
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                width = if (active) 1.5.dp else 0.dp,
                color = if (active) colors.sage else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun TextBlockField(
    block: JournalBlock.Text,
    isSingleBlock: Boolean,
    onFocus: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    onSelectRange: (TextRange) -> Unit,
    onSelectAll: () -> Unit
) {
    val colors = LocalTroveColors.current
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(block.id) {
                var lastTapTime = 0L
                var tapCount = 0

                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
                    onFocus()
                    val now = System.currentTimeMillis()
                    if (now - lastTapTime < 350L) tapCount++ else tapCount = 1
                    lastTapTime = now

                    val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    if (up != null) {
                        if (tapCount == 2) {
                            val charOffset = textLayoutResult?.getOffsetForPosition(down.position)
                                ?: block.content.selection.start
                            onSelectRange(RichTextHelper.getWordRangeAt(block.content.text, charOffset))
                        } else if (tapCount >= 3) {
                            onSelectAll()
                            tapCount = 0
                        }
                    }
                }
            }
    ) {
        BasicTextField(
            value = block.content,
            onValueChange = onValueChange,
            onTextLayout = { textLayoutResult = it },
            textStyle = JournalBody.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.sage),
            decorationBox = { innerTextField ->
                if (block.content.text.isEmpty() && isSingleBlock) {
                    Text(
                        text = "Start writing…",
                        style = JournalBody,
                        color = colors.textTertiary
                    )
                }
                innerTextField()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RecordingBar(
    recordingSeconds: Int,
    amplitude: Float,
    onCancel: () -> Unit,
    onAttach: () -> Unit
) {
    val colors = LocalTroveColors.current
    val samples = remember { mutableStateListOf<Float>() }

    LaunchedEffect(Unit) {
        while (true) {
            samples.add(amplitude.coerceIn(0.06f, 1f))
            if (samples.size > 24) samples.removeAt(0)
            delay(90)
        }
    }

    val pulse = rememberInfiniteTransition(label = "rec_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "rec_dot_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.danger.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(colors.danger.copy(alpha = dotAlpha))
        )

        Text(
            text = String.format("%d:%02d", recordingSeconds / 60, recordingSeconds % 60),
            fontFamily = SansFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            modifier = Modifier.width(38.dp)
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .height(24.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val display = if (samples.isEmpty()) List(24) { 0.3f } else samples.toList()
            display.forEach { sample ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height((6 + sample * 18).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.sage.copy(alpha = 0.3f + sample * 0.7f))
                )
            }
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancel recording",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(colors.sage)
                .clickable(onClick = onAttach)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Attach",
                fontFamily = SansFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}
