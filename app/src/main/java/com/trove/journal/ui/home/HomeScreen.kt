package com.trove.journal.ui.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.local.WordOfTheDayRepository
import com.trove.journal.data.models.JournalEntry
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.TimeGreetingHelper
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveIconButton
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.journal.JournalEntryCard
import com.trove.journal.ui.theme.JournalBody
import com.trove.journal.ui.theme.JournalMeta
import com.trove.journal.ui.theme.JournalTitle
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.TroveMotion
import com.trove.journal.ui.theme.TroveOverline
import com.trove.journal.ui.theme.TroveTitle
import com.trove.journal.util.DateFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

@Composable
fun HomeScreen(
    journalRepository: JournalRepository,
    moodRepository: MoodRepository,
    wordOfTheDayRepository: WordOfTheDayRepository,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToCreateWithMood: (String) -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val moodHistory by moodRepository.moodHistory.collectAsState()
    val todayMood = remember(moodHistory) { moodRepository.getMoodForDate(LocalDate.now()) }
    val entries by journalRepository.entries.collectAsState()
    val recentEntries = remember(entries) { entries.take(3) }
    val today = LocalDate.now()
    val onThisDayEntry = remember(entries, today) {
        entries.firstOrNull { entry ->
            parseEntryDate(entry.createdAt)?.let { date ->
                date.year != today.year && date.month == today.month && date.dayOfMonth == today.dayOfMonth
            } == true
        }
    }

    val wordOfTheDay by wordOfTheDayRepository.wordOfTheDay.collectAsState()
    val wotdBackgroundDrawable = remember { wordOfTheDayRepository.getBackgroundDrawableForDate() }
    var isWordCopied by remember { mutableStateOf(false) }

    val greetingText = remember { TimeGreetingHelper.getGreeting() }

    fun copyWordOfTheDay() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        clipboardManager.setText(AnnotatedString(wordOfTheDay.word))
        isWordCopied = true
        scope.launch {
            delay(1800)
            isWordCopied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            showLogo = true,
            endContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TroveIconButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = "Search",
                        onClick = onNavigateToSearch
                    )
                    TroveIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        onClick = onNavigateToSettings
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Greeting — plain type, no card
            item {
                Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                    Text(
                        text = greetingText,
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = DateFormatter.formatLongDate(today),
                        fontFamily = SansFontFamily,
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )
                }
            }

            // Mood check-in — the one hero card
            item {
                MoodCheckInCard(
                    todayMood = todayMood,
                    onMoodTap = { mood ->
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        scope.launch { moodRepository.recordMood(mood) }
                    },
                    onWriteAboutIt = {
                        todayMood?.let { onNavigateToCreateWithMood(it.key) }
                            ?: onNavigateToCreateWithMood(MoodType.GOOD.key)
                    }
                )
            }

            // On This Day
            if (onThisDayEntry != null) {
                item {
                    OnThisDayCard(
                        entry = onThisDayEntry,
                        onClick = { onNavigateToDetail(onThisDayEntry.id) }
                    )
                }
            }

            // Recent entries
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent entries",
                        style = TroveTitle.copy(color = colors.textPrimary)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${entries.size} total",
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        color = colors.textTertiary
                    )
                }
            }

            if (recentEntries.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Nothing here yet.",
                            fontFamily = LoraFontFamily,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            fontSize = 16.sp,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Write to start your first entry.",
                            fontFamily = SansFontFamily,
                            fontSize = 13.sp,
                            color = colors.textTertiary
                        )
                    }
                }
            } else {
                items(recentEntries.size, key = { recentEntries[it].id }) { index ->
                    JournalEntryCard(
                        entry = recentEntries[index],
                        onClick = { onNavigateToDetail(recentEntries[index].id) }
                    )
                }
            }

            // Word of the Day
            item {
                TroveCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = wotdBackgroundDrawable),
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isWordCopied) "COPIED" else "WORD OF THE DAY",
                                style = TroveOverline.copy(
                                    fontSize = 10.sp,
                                    color = colors.sage
                                )
                            )
                            Text(
                                text = buildString {
                                    append(wordOfTheDay.word)
                                    wordOfTheDay.phonetic?.let { append("  $it") }
                                },
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                lineHeight = 22.sp,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = wordOfTheDay.definition,
                                fontFamily = SansFontFamily,
                                fontSize = 13.sp,
                                color = colors.textSecondary,
                                lineHeight = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        TroveIconButton(
                            icon = if (isWordCopied) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "Copy word",
                            onClick = { copyWordOfTheDay() },
                            tint = if (isWordCopied) colors.sage else colors.textSecondary,
                            size = 36.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodCheckInCard(
    todayMood: MoodType?,
    onMoodTap: (MoodType) -> Unit,
    onWriteAboutIt: () -> Unit
) {
    val colors = LocalTroveColors.current

    TroveCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        backgroundColor = colors.sageContainer.copy(alpha = if (colors.isDark) 1f else 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = "How are you feeling?",
                style = TroveTitle.copy(color = colors.textPrimary)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Tap a mood to check in for today.",
                fontFamily = SansFontFamily,
                fontSize = 13.sp,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MoodType.entries.forEach { mood ->
                    val isSelected = todayMood == mood
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val moodScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.9f
                            isSelected -> 1.06f
                            else -> 1.0f
                        },
                        animationSpec = spring(
                            dampingRatio = if (isSelected) Spring.DampingRatioMediumBouncy else Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "mood_scale"
                    )

                    val moodBgColor by animateColorAsState(
                        targetValue = if (isSelected) colors.surfaceCard else Color.Transparent,
                        animationSpec = tween(TroveMotion.Standard),
                        label = "mood_bg"
                    )

                    val moodBorderWidth by animateDpAsState(
                        targetValue = if (isSelected) 2.dp else 0.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "mood_border"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = moodScale
                                scaleY = moodScale
                            }
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onMoodTap(mood) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(moodBgColor)
                                .border(
                                    width = moodBorderWidth,
                                    color = if (isSelected) colors.sage else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = mood.iconRes),
                                contentDescription = mood.title,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = mood.title,
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) colors.sage else colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onWriteAboutIt)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (todayMood != null) "Feeling noted." else "Prefer words?",
                    fontFamily = SansFontFamily,
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Write about it →",
                    fontFamily = SansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.sage
                )
            }
        }
    }
}

@Composable
private fun OnThisDayCard(
    entry: JournalEntry,
    onClick: () -> Unit
) {
    val colors = LocalTroveColors.current

    TroveCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        backgroundColor = colors.surfaceCard,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        color = colors.coral,
                        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                    )
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ON THIS DAY",
                        style = TroveOverline.copy(
                            fontSize = 10.sp,
                            color = colors.coral
                        )
                    )
                    Text(
                        text = DateFormatter.formatEntryDate(entry.createdAt),
                        style = JournalMeta.copy(color = colors.textTertiary)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = entry.displayTitle,
                    style = JournalTitle.copy(
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        color = colors.textPrimary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (entry.excerpt.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entry.excerpt,
                        style = JournalBody.copy(
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = colors.textSecondary
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun parseEntryDate(value: String): LocalDate? = try {
    ZonedDateTime.parse(value).toLocalDate()
} catch (_: Exception) {
    try {
        LocalDate.parse(value.take(10))
    } catch (_: Exception) {
        null
    }
}
