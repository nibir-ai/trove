package com.trove.journal.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.data.models.AvatarOption
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.journal.JournalEntryCard
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ProfileScreen(
    journalRepository: JournalRepository,
    moodRepository: MoodRepository,
    preferencesRepository: PreferencesRepository,
    onMenuClick: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val colors = LocalTroveColors.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val displayName by preferencesRepository.displayName.collectAsState(initial = "You")
    val intention by preferencesRepository.personalIntention.collectAsState(initial = "Mindful • Curious • Growing")
    val memberSince by preferencesRepository.memberSince.collectAsState(initial = "May 2025")
    val selectedAvatar by preferencesRepository.selectedAvatar.collectAsState(initial = "avatar_bunny")

    val entries by journalRepository.entries.collectAsState()
    val moodHistory by moodRepository.moodHistory.collectAsState()

    val favoriteEntries = remember(entries) { entries.filter { it.favorite } }
    val totalWords = remember(entries) { entries.sumOf { it.wordCount } }

    val entryDates = remember(entries) {
        entries.mapNotNull {
            try { LocalDate.parse(it.createdAt.take(10), DateTimeFormatter.ISO_LOCAL_DATE) } catch (e: Exception) { null }
        }.toSet()
    }
    val streakStats = remember(moodHistory, entryDates) { moodRepository.getStreakStats(entryDates) }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editNameInput by remember { mutableStateOf("") }
    var editIntentionInput by remember { mutableStateOf("") }
    var editAvatarInput by remember { mutableStateOf("avatar_bunny") }

    // Real Dynamic Emotional Wave data (from actual recorded mood history)
    val today = LocalDate.now()
    val recordedDays = remember(moodHistory) {
        (13 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val mood = moodRepository.getMoodForDate(date)
            date to mood
        }
    }
    val hasRecordedMoods = remember(recordedDays) {
        recordedDays.any { it.second != null }
    }

    val wavePoints = remember(recordedDays, hasRecordedMoods) {
        if (!hasRecordedMoods) {
            emptyList()
        } else {
            var lastKnownLevel = recordedDays.firstOrNull { it.second != null }?.second?.level?.toFloat() ?: 3f
            recordedDays.map { (_, mood) ->
                if (mood != null) {
                    lastKnownLevel = mood.level.toFloat()
                    lastKnownLevel
                } else {
                    lastKnownLevel
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Profile",
            onMenuClick = onMenuClick,
            onToggleTheme = {
                scope.launch {
                    val nextTheme = if (colors.isDark) "light" else "dark"
                    preferencesRepository.setThemeMode(nextTheme)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. User Identity Card
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Profile Avatar with botanical ring
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.surfaceVariant)
                                .border(width = 1.5.dp, color = colors.sage.copy(alpha = 0.5f), shape = RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = AvatarOption.getDrawable(selectedAvatar)),
                                contentDescription = "Profile Avatar",
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                fontFamily = LoraFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = intention,
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Journaling since $memberSince",
                                fontSize = 10.sp,
                                color = colors.textTertiary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Edit Profile Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(colors.surfaceVariant)
                            .clickable {
                                editNameInput = displayName
                                editIntentionInput = intention
                                editAvatarInput = selectedAvatar
                                showEditProfileDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Edit Intention & Profile",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // 2. Artistic Emotional Horizon Wave (Pure Visual Flow, Less Numbers)
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Emotional Horizon",
                                fontFamily = LoraFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Your inner rhythm in gentle motion",
                                fontSize = 11.sp,
                                color = colors.textTertiary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "14-Day Flow",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.sage
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!hasRecordedMoods) {
                        // Serene Empty State
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.sage.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.mood_great),
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "No Mood Entries Yet",
                                fontFamily = LoraFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Start adding moods to get your 14-day emotional horizon.",
                                fontSize = 12.sp,
                                color = colors.textTertiary,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Quick Log Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MoodType.entries.forEach { mood ->
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceVariant)
                                            .clickable {
                                                scope.launch {
                                                    moodRepository.recordMood(mood)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = mood.iconRes),
                                            contentDescription = mood.title,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Flowing Real Wave Canvas
                        val sageColor = colors.sage
                        val peachColor = colors.peach

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val width = size.width
                                val height = size.height
                                val numPoints = wavePoints.size
                                val stepX = width / (numPoints - 1).coerceAtLeast(1)

                                val points = wavePoints.mapIndexed { idx, level ->
                                    val x = idx * stepX
                                    val normalizedY = height - ((level - 1f) / 4f) * (height * 0.75f) - (height * 0.12f)
                                    Offset(x, normalizedY)
                                }

                                val linePath = Path()
                                val fillPath = Path()

                                if (points.isNotEmpty()) {
                                    linePath.moveTo(points[0].x, points[0].y)
                                    fillPath.moveTo(points[0].x, height)
                                    fillPath.lineTo(points[0].x, points[0].y)

                                    for (i in 0 until points.size - 1) {
                                        val p0 = points[i]
                                        val p1 = points[i + 1]
                                        val controlX1 = p0.x + (p1.x - p0.x) / 2
                                        val controlY1 = p0.y
                                        val controlX2 = p0.x + (p1.x - p0.x) / 2
                                        val controlY2 = p1.y

                                        linePath.cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                                        fillPath.cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                                    }

                                    fillPath.lineTo(points.last().x, height)
                                    fillPath.close()

                                    // Soft ambient gradient flow
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                sageColor.copy(alpha = 0.35f),
                                                peachColor.copy(alpha = 0.15f),
                                                Color.Transparent
                                            )
                                        )
                                    )

                                    // Flowing horizon stroke
                                    drawPath(
                                        path = linePath,
                                        color = sageColor,
                                        style = Stroke(
                                            width = 4f,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )

                                    // Soft ambient dots for recorded points
                                    recordedDays.mapIndexedNotNull { idx, pair ->
                                        if (pair.second != null && idx < points.size) points[idx] else null
                                    }.forEach { point ->
                                        drawCircle(
                                            color = peachColor,
                                            radius = 4f,
                                            center = point
                                        )
                                        drawCircle(
                                            color = Color.White,
                                            radius = 2f,
                                            center = point
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Reflective Milestones (Memories, Streak & Treasured)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Total Memories
                TroveCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Memories", fontSize = 11.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${entries.size}",
                            fontFamily = LoraFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$totalWords words",
                            fontSize = 9.5.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                // Current Streak Card (Real)
                TroveCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Streak", fontSize = 11.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${streakStats.currentStreak}d",
                            fontFamily = LoraFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (streakStats.currentStreak > 0) "active 🔥" else "start today",
                            fontSize = 9.5.sp,
                            color = if (streakStats.currentStreak > 0) colors.sage else colors.textSecondary
                        )
                    }
                }

                // Favorite Moments Count
                TroveCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Treasured", fontSize = 11.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${favoriteEntries.size}",
                            fontFamily = LoraFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "starred",
                            fontSize = 9.5.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // 4. Treasured Moments (Favorites)
            if (favoriteEntries.isNotEmpty()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Favorite,
                            contentDescription = null,
                            tint = colors.peach,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Treasured Moments",
                            fontFamily = LoraFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    favoriteEntries.take(3).forEach { entry ->
                        JournalEntryCard(
                            entry = entry,
                            onClick = { onNavigateToDetail(entry.id) },
                            onToggleFavorite = {
                                scope.launch { journalRepository.toggleFavorite(entry.id) }
                            },
                            onDelete = {
                                scope.launch { journalRepository.deleteEntry(entry.id) }
                            },
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }
            }

            // 5. Personal Reflection Quote Card
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                backgroundColor = colors.surfaceCard
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "“The unexamined life is not worth living, but the examined life is a sanctuary of memories.”",
                        fontFamily = LoraFontFamily,
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        color = colors.textSecondary,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextField(
                        value = editNameInput,
                        onValueChange = { editNameInput = it },
                        label = { Text("Your Name") },
                        singleLine = true
                    )
                    TextField(
                        value = editIntentionInput,
                        onValueChange = { editIntentionInput = it },
                        label = { Text("Personal Intention") },
                        singleLine = true
                    )

                    Text(
                        text = "Companion Avatar",
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvatarOption.ALL.forEach { avatar ->
                            val isSelected = editAvatarInput == avatar.key
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) colors.sage.copy(alpha = 0.2f) else colors.surfaceVariant)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.sage else colors.border,
                                        shape = CircleShape
                                    )
                                    .clickable { editAvatarInput = avatar.key },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = avatar.drawableRes),
                                    contentDescription = avatar.title,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            preferencesRepository.updateProfile(
                                name = editNameInput.ifBlank { "You" },
                                intention = editIntentionInput.ifBlank { "Mindful • Curious • Growing" },
                                avatar = editAvatarInput
                            )
                        }
                        showEditProfileDialog = false
                    }
                ) {
                    Text("Save", color = colors.sage)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
