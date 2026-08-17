package com.trove.journal.ui.composer

import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.ui.text.TextStyle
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
    val formatToolbarScrollState = rememberScrollState()

    val initialEntryId = remember { entryId ?: UUID.randomUUID().toString() }
    val initialDate = remember { DateFormatter.nowIsoString() }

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
            }
        } else if (attachedPrompt != null) {
            title = attachedPrompt.title
        } else if (initialMoodKey != null) {
            selectedMood = MoodType.fromKey(initialMoodKey)
        }
        isLoaded = true
    }

    var debounceJob by remember { mutableStateOf<Job?>(null) }

    fun triggerAutosave() {
        if (!isLoaded) return
        val markdown = RichTextHelper.blocksToMarkdown(blocks)
        if (title.isBlank() && markdown.isBlank() && mediaPaths.isEmpty()) return

        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(1200)
            val entry = JournalEntry(
                id = initialEntryId,
                createdAt = initialDate,
                updatedAt = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                title = title.ifBlank { null },
                content = markdown,
                mood = selectedMood?.key,
                tags = tags,
                promptId = promptId,
                location = location,
                media = mediaPaths
            )
            journalRepository.saveEntry(entry)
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
            if (title.isNotBlank() || markdown.isNotBlank() || mediaPaths.isNotEmpty()) {
                val entry = JournalEntry(
                    id = initialEntryId,
                    createdAt = initialDate,
                    updatedAt = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    title = title.ifBlank { null },
                    content = markdown,
                    mood = selectedMood?.key,
                    tags = tags,
                    promptId = promptId,
                    location = location,
                    media = mediaPaths
                )
                journalRepository.saveEntry(entry)
            }
            onNavigateBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Close Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { onNavigateBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = "New Entry",
                fontFamily = LoraFontFamily,
                fontSize = 20.sp,
                color = colors.textPrimary
            )

            // Save Checkmark Button (Sage pill)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.sage)
                    .clickable { saveAndExit() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Save",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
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
                    text = DateFormatter.formatDateTime(initialDate),
                    fontSize = 11.sp,
                    color = colors.textTertiary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Title input
            Text(
                text = "Title",
                fontSize = 12.sp,
                color = colors.textTertiary
            )

            Spacer(modifier = Modifier.height(4.dp))

            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = TextStyle(
                    fontFamily = LoraFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(colors.sage),
                decorationBox = { innerTextField ->
                    if (title.isEmpty()) {
                        Text(
                            text = "Give your entry a title…",
                            fontFamily = LoraFontFamily,
                            fontSize = 22.sp,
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
                            var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(block.id) {
                                        var lastTapTime = 0L
                                        var tapCount = 0
                                        var lastTapPos = Offset.Zero

                                        awaitEachGesture {
                                            val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
                                            activeBlockId = block.id
                                            val now = System.currentTimeMillis()
                                            val pos = down.position

                                            if (now - lastTapTime < 350L && (pos - lastTapPos).getDistance() < 120f) {
                                                tapCount++
                                            } else {
                                                tapCount = 1
                                            }
                                            lastTapTime = now
                                            lastTapPos = pos

                                            val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                                            if (up != null) {
                                                if (tapCount == 1) {
                                                    val charOffset = textLayoutResult?.getOffsetForPosition(pos) ?: block.content.selection.start
                                                    val toggled = RichTextHelper.toggleCheckboxAt(block.content, charOffset)
                                                    if (toggled != null) {
                                                        val newBlocks = blocks.toMutableList()
                                                        newBlocks[index] = block.copy(content = toggled)
                                                        blocks = newBlocks
                                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    }
                                                } else if (tapCount == 2) {
                                                    // Double Tap -> Select Word
                                                    val charOffset = textLayoutResult?.getOffsetForPosition(pos) ?: block.content.selection.start
                                                    val wordRange = RichTextHelper.getWordRangeAt(block.content.text, charOffset)
                                                    val newBlocks = blocks.toMutableList()
                                                    newBlocks[index] = block.copy(content = block.content.copy(selection = wordRange))
                                                    blocks = newBlocks
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                } else if (tapCount >= 3) {
                                                    // Triple Tap -> Select All
                                                    val newBlocks = blocks.toMutableList()
                                                    newBlocks[index] = block.copy(content = block.content.copy(selection = TextRange(0, block.content.text.length)))
                                                    blocks = newBlocks
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    tapCount = 0
                                                }
                                            }
                                        }
                                    }
                            ) {
                                BasicTextField(
                                    value = block.content,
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
                                    onTextLayout = { textLayoutResult = it },
                                    textStyle = TextStyle(
                                        fontFamily = SansFontFamily,
                                        fontSize = 15.sp,
                                        lineHeight = 26.sp,
                                        letterSpacing = 0.4.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    ),
                                    cursorBrush = SolidColor(colors.sage),
                                    decorationBox = { innerTextField ->
                                        if (block.content.text.isEmpty() && blocks.size == 1) {
                                            Text(
                                                text = "Start writing your thoughts…",
                                                fontFamily = SansFontFamily,
                                                fontSize = 15.sp,
                                                lineHeight = 24.sp,
                                                color = colors.textTertiary
                                            )
                                        }
                                        innerTextField()
                                    },
                                    modifier = Modifier.fillMaxWidth()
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
                                        newBlocks.removeAt(index)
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
                                        newBlocks.removeAt(index)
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

        // Live WYSIWYG Formatting Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(formatToolbarScrollState)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bold Button
                val boldBg by animateColorAsState(
                    targetValue = if (activeBold) colors.sage.copy(alpha = 0.25f) else colors.surfaceVariant,
                    animationSpec = tween(200),
                    label = "bold_bg"
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(boldBg)
                        .border(
                            width = if (activeBold) 1.5.dp else 0.dp,
                            color = if (activeBold) colors.sage else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { handleFormatAction(RichFormatType.BOLD) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatBold,
                        contentDescription = "Bold",
                        tint = if (activeBold) colors.sage else colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Italic Button
                val italicBg by animateColorAsState(
                    targetValue = if (activeItalic) colors.sage.copy(alpha = 0.25f) else colors.surfaceVariant,
                    animationSpec = tween(200),
                    label = "italic_bg"
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(italicBg)
                        .border(
                            width = if (activeItalic) 1.5.dp else 0.dp,
                            color = if (activeItalic) colors.sage else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { handleFormatAction(RichFormatType.ITALIC) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatItalic,
                        contentDescription = "Italic",
                        tint = if (activeItalic) colors.sage else colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Underline Button
                val underlineBg by animateColorAsState(
                    targetValue = if (activeUnderline) colors.sage.copy(alpha = 0.25f) else colors.surfaceVariant,
                    animationSpec = tween(200),
                    label = "underline_bg"
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(underlineBg)
                        .border(
                            width = if (activeUnderline) 1.5.dp else 0.dp,
                            color = if (activeUnderline) colors.sage else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { handleFormatAction(RichFormatType.UNDERLINE) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatUnderlined,
                        contentDescription = "Underline",
                        tint = if (activeUnderline) colors.sage else colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Quote Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceVariant)
                        .clickable { handleFormatAction(RichFormatType.QUOTE) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatQuote,
                        contentDescription = "Quote",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Bullet List Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceVariant)
                        .clickable { handleFormatAction(RichFormatType.BULLET) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = "Bullet List",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Numbered List Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceVariant)
                        .clickable { handleFormatAction(RichFormatType.NUMBERED) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "1.",
                        fontFamily = SansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }

                // Checkbox Button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceVariant)
                        .clickable { handleFormatAction(RichFormatType.CHECKBOX) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckBox,
                        contentDescription = "Checkbox",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Bottom Attachments Action Bar (Photo, Voice Note, Tags, Location)
            if (isRecordingAudio) {
                // Live Apple-Style Voice Recording Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceVariant.copy(alpha = 0.9f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pulsating red recording dot
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935))
                        )
                        Text(
                            text = String.format("Recording %d:%02d", recordingSeconds / 60, recordingSeconds % 60),
                            fontFamily = SansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Cancel button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    audioRecorderService.cancelRecording()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel Recording",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Stop & Attach button
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.sage)
                                .clickable { handleRecordClick() }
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
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Add Photo Action
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { photoPickerLauncher.launch("image/*") }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Add Photo",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Photo",
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                    }

                    // Add Voice Note Action
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { handleRecordClick() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice Note",
                            tint = colors.sage,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Audio",
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.sage
                        )
                    }

                    // Tags Action
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showTagSheet = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalOffer,
                            contentDescription = "Tags",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (tags.isNotEmpty()) "${tags.size} Tags" else "Tags",
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                    }

                    // Location Action
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLocationDialog = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = "Location",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = location?.take(10) ?: "Location",
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                    }
                }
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
