package com.trove.journal.ui.calendar

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.local.DiscoverRepository
import com.trove.journal.data.local.JournalRepository
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.MoodBadge
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.journal.JournalEntryCard
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.util.DateFormatter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarInsightsScreen(
    journalRepository: JournalRepository,
    moodRepository: MoodRepository,
    discoverRepository: DiscoverRepository,
    preferencesRepository: PreferencesRepository,
    onMenuClick: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToPromptDetail: (String) -> Unit
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val entries by journalRepository.entries.collectAsState()
    val moodHistory by moodRepository.moodHistory.collectAsState()

    var currentYearMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var selectedTimeframeDays by remember { mutableIntStateOf(7) } // 7, 14, or 30 days
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val daysInMonth = currentYearMonth.lengthOfMonth()
    val firstDayOfWeek = currentYearMonth.atDay(1).dayOfWeek.value % 7

    val monthlyMoodCounts = remember(currentYearMonth, moodHistory) {
        moodRepository.getMonthlyDistribution(currentYearMonth.atDay(1))
    }
    val totalMonthlyCheckIns = remember(monthlyMoodCounts) { monthlyMoodCounts.values.sum() }
    val mostCommonMood = remember(monthlyMoodCounts) {
        monthlyMoodCounts.filter { it.value > 0 }.maxByOrNull { it.value }?.key ?: MoodType.GOOD
    }

    val selectedDayEntries = remember(entries, selectedDate) {
        val dateStr = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        entries.filter { it.createdAt.startsWith(dateStr) }
    }

    val entryDates = remember(entries) {
        entries.mapNotNull {
            try { LocalDate.parse(it.createdAt.take(10), DateTimeFormatter.ISO_LOCAL_DATE) } catch (e: Exception) { null }
        }.toSet()
    }
    val streakStats = remember(moodHistory, entryDates) { moodRepository.getStreakStats(entryDates) }
    val today = LocalDate.now()

    // Timeline data for Mood Graph
    val timelineData = remember(moodHistory, selectedTimeframeDays) {
        (selectedTimeframeDays - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val mood = moodRepository.getMoodForDate(date)
            date to mood
        }
    }

    val recordedPoints = timelineData.filter { it.second != null }
    val averageMoodLevel = remember(recordedPoints) {
        if (recordedPoints.isNotEmpty()) {
            recordedPoints.map { it.second!!.level }.average().toFloat()
        } else null
    }

    val startDateStr = remember(selectedTimeframeDays) {
        today.minusDays((selectedTimeframeDays - 1).toLong()).format(DateTimeFormatter.ofPattern("MMM d"))
    }
    val endDateStr = remember { today.format(DateTimeFormatter.ofPattern("MMM d")) }

    val dailyPrompt = remember { discoverRepository.getDailyPrompt() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Insights",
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
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ==========================================
            // 1. INTERACTIVE MOOD GRAPH & WAVEFORM CARD
            // ==========================================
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
                    // Header & Timeframe Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Mood Trend",
                                fontFamily = LoraFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "$startDateStr – $endDateStr",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }

                        // Timeframe Pill Selector (7D / 14D / 30D)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceVariant)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(7 to "7D", 14 to "14D", 30 to "30D").forEach { (days, label) ->
                                val isSelected = selectedTimeframeDays == days
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(if (isSelected) colors.sage else Color.Transparent)
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            selectedTimeframeDays = days
                                            selectedPointIndex = null
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Selected Point Info Banner (if tapped)
                    if (selectedPointIndex != null && selectedPointIndex in timelineData.indices) {
                        val (pointDate, pointMood) = timelineData[selectedPointIndex!!]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceVariant.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = pointDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            if (pointMood != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MoodBadge(mood = pointMood, size = 22.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = pointMood.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.sage
                                    )
                                }
                            } else {
                                Text(
                                    text = "No check-in",
                                    fontSize = 11.sp,
                                    color = colors.textTertiary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Main Mood Visualization Canvas
                    val hasAnyRecordedMoods = remember(timelineData) {
                        timelineData.any { it.second != null }
                    }

                    if (!hasAnyRecordedMoods) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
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
                                text = "No Mood Data in Last $selectedTimeframeDays Days",
                                fontFamily = LoraFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Start adding moods to get your emotional horizon and trend wave.",
                                fontSize = 12.sp,
                                color = colors.textTertiary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                        ) {
                            // Y-Axis: 5 Mood Artwork Icons
                            Column(
                                modifier = Modifier
                                    .height(140.dp)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                MoodType.entries.forEach { mood ->
                                    Image(
                                        painter = painterResource(id = mood.iconRes),
                                        contentDescription = mood.title,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Graph Canvas with Spline Curve + Gradient Fill
                            val sageColor = colors.sage
                            val peachColor = colors.peach
                            val gridLineColor = colors.border.copy(alpha = 0.45f)
                            val numPoints = timelineData.size

                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(140.dp)
                                    .pointerInput(timelineData) {
                                        detectTapGestures { tapOffset ->
                                            val stepX = size.width / (numPoints - 1).coerceAtLeast(1)
                                            val clickedIdx = (tapOffset.x / stepX).toInt().coerceIn(0, numPoints - 1)
                                            selectedPointIndex = clickedIdx
                                        }
                                    }
                            ) {
                                val width = size.width
                                val height = size.height
                                val stepX = width / (numPoints - 1).coerceAtLeast(1)

                                // 5 Horizontal Grid Lines for the 5 moods
                                for (i in 0..4) {
                                    val y = (height / 4f) * i
                                    drawLine(
                                        color = gridLineColor,
                                        start = Offset(0f, y),
                                        end = Offset(width, y),
                                        strokeWidth = 1f
                                    )
                                }

                                // Average Mood Level Dashed Line
                                if (averageMoodLevel != null) {
                                    val avgY = height - ((averageMoodLevel - 1) / 4f) * height
                                    drawLine(
                                        color = peachColor.copy(alpha = 0.7f),
                                        start = Offset(0f, avgY),
                                        end = Offset(width, avgY),
                                        strokeWidth = 2f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                    )
                                }

                                // Build Data Coordinates
                                val points = timelineData.mapIndexed { idx, pair ->
                                    val mood = pair.second
                                    val level = mood?.level?.toFloat() ?: 3f
                                    val x = idx * stepX
                                    val y = height - ((level - 1) / 4f) * height
                                    Offset(x, y)
                                }

                                // Smooth Spline Curve Path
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

                                    // Draw Gradient Area Fill Underneath
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                sageColor.copy(alpha = 0.35f),
                                                sageColor.copy(alpha = 0.05f),
                                                Color.Transparent
                                            )
                                        )
                                    )

                                    // Draw Main Spline Line
                                    drawPath(
                                        path = linePath,
                                        color = sageColor,
                                        style = Stroke(
                                            width = 4.5f,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )

                                    // Draw Circular Node Points
                                    points.forEachIndexed { idx, point ->
                                        val hasRecordedMood = timelineData[idx].second != null
                                        val isHighlighted = selectedPointIndex == idx

                                        if (hasRecordedMood || isHighlighted) {
                                            drawCircle(
                                                color = if (isHighlighted) sageColor else peachColor,
                                                radius = if (isHighlighted) 7f else 5f,
                                                center = point
                                            )
                                            drawCircle(
                                                color = Color.White,
                                                radius = if (isHighlighted) 3.5f else 2.5f,
                                                center = point
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // X-Axis Date Labels (First, Middle, Last)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 32.dp, top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = timelineData.first().first.format(DateTimeFormatter.ofPattern("MMM d")),
                                fontSize = 10.sp,
                                color = colors.textTertiary
                            )
                            if (timelineData.size > 7) {
                                Text(
                                    text = timelineData[timelineData.size / 2].first.format(DateTimeFormatter.ofPattern("MMM d")),
                                    fontSize = 10.sp,
                                    color = colors.textTertiary
                                )
                            }
                            Text(
                                text = timelineData.last().first.format(DateTimeFormatter.ofPattern("MMM d")),
                                fontSize = 10.sp,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 2. MOOD SPECTRUM & DISTRIBUTION BAR
            // ==========================================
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
                    Text(
                        text = "Mood Spectrum",
                        fontFamily = LoraFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Multi-segment Proportional Distribution Bar
                    if (totalMonthlyCheckIns > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            val moodColors = mapOf(
                                MoodType.GREAT to Color(0xFF6B7E66),
                                MoodType.GOOD to Color(0xFF8FA388),
                                MoodType.OKAY to Color(0xFFD4A373),
                                MoodType.LOW to Color(0xFFB8A9C9),
                                MoodType.STRUGGLING to Color(0xFF9E8A78)
                            )

                            MoodType.entries.forEach { mood ->
                                val count = monthlyMoodCounts[mood] ?: 0
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(count.toFloat())
                                            .height(16.dp)
                                            .background(moodColors[mood] ?: colors.sage)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 5 Mood Count Columns with Percentages
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MoodType.entries.forEach { mood ->
                            val count = monthlyMoodCounts[mood] ?: 0
                            val pct = if (totalMonthlyCheckIns > 0) (count * 100) / totalMonthlyCheckIns else 0

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                MoodBadge(mood = mood, size = 36.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "$count",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "$pct%",
                                    fontSize = 10.sp,
                                    color = colors.textTertiary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Most Common Mood Summary Tag
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceVariant)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Most frequent mood: ",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                            Text(
                                text = mostCommonMood.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.sage
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 3. CALENDAR MONTH GRID CARD
            // ==========================================
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Month navigation header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { currentYearMonth = currentYearMonth.minusMonths(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous Month",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = DateFormatter.formatMonthYear(currentYearMonth.atDay(1)),
                            fontFamily = LoraFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { currentYearMonth = currentYearMonth.plusMonths(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next Month",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Days of week header: S M T W T F S
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                            Text(
                                text = day,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textTertiary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Calendar Grid
                    val totalCells = firstDayOfWeek + daysInMonth
                    val numRows = (totalCells + 6) / 7

                    for (row in 0 until numRows) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            for (col in 0..6) {
                                val cellIndex = row * 7 + col
                                val dayNumber = cellIndex - firstDayOfWeek + 1

                                if (dayNumber in 1..daysInMonth) {
                                    val date = currentYearMonth.atDay(dayNumber)
                                    val isSelected = date == selectedDate
                                    val dayMood = moodRepository.getMoodForDate(date)
                                    val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    val dateEntries = entries.filter { it.createdAt.startsWith(dateStr) }
                                    val hasEntry = dateEntries.isNotEmpty()
                                    val entryMood = dateEntries.firstNotNullOfOrNull { MoodType.fromKey(it.mood) } ?: dayMood

                                    val moodThemeColor = when (entryMood) {
                                        MoodType.GREAT -> Color(0xFF6B7E66)
                                        MoodType.GOOD -> Color(0xFF8FA388)
                                        MoodType.OKAY -> Color(0xFFD4A373)
                                        MoodType.LOW -> Color(0xFFB8A9C9)
                                        MoodType.STRUGGLING -> Color(0xFFC47C62)
                                        null -> colors.sage
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> moodThemeColor
                                                    hasEntry -> moodThemeColor.copy(alpha = 0.18f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (hasEntry && !isSelected) 1.5.dp else 0.dp,
                                                color = if (hasEntry && !isSelected) moodThemeColor.copy(alpha = 0.6f) else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                selectedDate = date
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNumber.toString(),
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected || hasEntry) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> Color.White
                                                    hasEntry -> if (colors.isDark) Color.White else Color(0xFF2C2523)
                                                    else -> colors.textSecondary
                                                }
                                            )
                                            if (hasEntry && !isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(moodThemeColor)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.size(38.dp))
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 4. STREAKS 2x2 GRID
            // ==========================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Current Streak Card
                TroveCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Current Streak", fontSize = 11.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${streakStats.currentStreak} days",
                            fontFamily = LoraFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = when {
                                streakStats.currentStreak == 0 -> "Log a mood or memory"
                                streakStats.currentStreak == 1 -> "Active today 🌿"
                                else -> "Going strong 🔥"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (streakStats.currentStreak > 0) colors.sage else colors.textTertiary
                        )
                    }
                }

                // Longest Streak Card
                TroveCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Longest Streak", fontSize = 11.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${streakStats.longestStreak} days",
                            fontFamily = LoraFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (streakStats.longestStreak > 0) "Personal best 🏆" else "Build your habit",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (streakStats.longestStreak > 0) colors.peach else colors.textTertiary
                        )
                    }
                }
            }

            // ==========================================
            // 5. SELECTED DATE ENTRIES
            // ==========================================
            if (selectedDayEntries.isNotEmpty()) {
                Text(
                    text = "Entries for ${DateFormatter.formatEntryDate(selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE))}",
                    fontFamily = LoraFontFamily,
                    fontSize = 16.sp,
                    color = colors.textPrimary
                )
                selectedDayEntries.forEach { entry ->
                    JournalEntryCard(
                        entry = entry,
                        onClick = { onNavigateToDetail(entry.id) },
                        onToggleFavorite = {},
                        onDelete = {}
                    )
                }
            }

            // ==========================================
            // 6. REFLECTIVE PROMPT
            // ==========================================
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                backgroundColor = colors.surfaceCard,
                onClick = { onNavigateToPromptDetail(dailyPrompt.id) }
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Reflective Prompt",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.sage
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dailyPrompt.title,
                        fontFamily = LoraFontFamily,
                        fontSize = 16.sp,
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
