package com.trove.journal.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.MoodBadge
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun MoodInsightsScreen(
    moodRepository: MoodRepository,
    onNavigateToMenu: () -> Unit
) {
    val colors = LocalTroveColors.current
    val scrollState = rememberScrollState()

    val moodHistory by moodRepository.moodHistory.collectAsState()
    val streakStats = remember(moodHistory) { moodRepository.getStreakStats() }

    // Last 7 days data
    val today = LocalDate.now()
    val last7Days = remember(moodHistory) {
        (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val mood = moodRepository.getMoodForDate(date)
            date to mood
        }
    }

    val startDateStr = remember { today.minusDays(6).format(DateTimeFormatter.ofPattern("MMM d")) }
    val endDateStr = remember { today.format(DateTimeFormatter.ofPattern("MMM d")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Mood Insights",
            subtitle = "Your emotional journey",
            onMenuClick = onNavigateToMenu
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Weekly Mood Chart Card
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "This Week",
                            fontFamily = LoraFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )

                        Text(
                            text = "$startDateStr – $endDateStr ›",
                            fontSize = 11.sp,
                            color = colors.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Line Chart Area
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        // Y-Axis Mood Icons
                        Column(
                            modifier = Modifier
                                .height(130.dp)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MoodType.entries.forEach { mood ->
                                Image(
                                    painter = painterResource(id = mood.iconRes),
                                    contentDescription = mood.title,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Chart Canvas
                        val sageColor = colors.sage
                        val peachColor = colors.peach
                        val gridColor = colors.border.copy(alpha = 0.5f)

                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(130.dp)
                        ) {
                            val width = size.width
                            val height = size.height
                            val numPoints = last7Days.size
                            val stepX = width / (numPoints - 1).coerceAtLeast(1)

                            // Horizontal grid guidelines
                            for (i in 0..4) {
                                val y = (height / 4) * i
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(width, y),
                                    strokeWidth = 1f
                                )
                            }

                            // Calculate points
                            val points = last7Days.mapIndexed { idx, pair ->
                                val mood = pair.second
                                val level = mood?.level ?: 3 // default middle
                                val x = idx * stepX
                                // Level 5 is top (0), Level 1 is bottom (height)
                                val y = height - ((level - 1) / 4f) * height
                                Offset(x, y)
                            }

                            // Draw connected line path
                            val path = Path()
                            points.forEachIndexed { index, point ->
                                if (index == 0) path.moveTo(point.x, point.y)
                                else path.lineTo(point.x, point.y)
                            }

                            drawPath(
                                path = path,
                                color = sageColor,
                                style = Stroke(width = 4f, cap = StrokeCap.Round)
                            )

                            // Draw data point circles
                            points.forEach { point ->
                                drawCircle(
                                    color = peachColor,
                                    radius = 5f,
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

                    // X-Axis Day Labels
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 28.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        last7Days.forEach { (date, _) ->
                            val dayLetter = date.dayOfWeek.name.take(1)
                            Text(
                                text = dayLetter,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Stats 2x2 Grid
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
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                streakStats.currentStreak == 0 -> "Log a mood to start"
                                streakStats.currentStreak == 1 -> "Great start 🌿"
                                else -> "Keep it going! 🔥"
                            },
                            fontSize = 11.sp,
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
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (streakStats.longestStreak > 0) "Personal best 🏆" else "Build your habit",
                            fontSize = 11.sp,
                            color = if (streakStats.longestStreak > 0) colors.peach else colors.textTertiary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Check-ins This Month
                TroveCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Check-ins This Month", fontSize = 11.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${streakStats.checkInsThisMonth}",
                            fontFamily = LoraFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                    }
                }

                // Average Mood
                TroveCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surfaceCard
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Average Mood", fontSize = 11.sp, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = streakStats.mostCommonMood.title,
                                fontFamily = LoraFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            MoodBadge(mood = streakStats.mostCommonMood, size = 20.dp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
