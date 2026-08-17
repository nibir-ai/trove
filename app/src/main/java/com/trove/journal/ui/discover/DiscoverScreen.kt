package com.trove.journal.ui.discover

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.data.local.DiscoverRepository
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.data.models.DiscoverCategoryType
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import kotlinx.coroutines.launch

@Composable
fun DiscoverScreen(
    discoverRepository: DiscoverRepository,
    preferencesRepository: PreferencesRepository,
    onNavigateToMenu: () -> Unit,
    onNavigateToPromptDetail: (String) -> Unit,
    onStartWriting: (String) -> Unit
) {
    val colors = LocalTroveColors.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val dailyPrompt = remember { discoverRepository.getDailyPrompt() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Discover",
            onMenuClick = onNavigateToMenu,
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Daily Prompt Hero Card
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard,
                onClick = { onNavigateToPromptDetail(dailyPrompt.id) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "DAILY PROMPT",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.sage,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = dailyPrompt.title,
                        fontFamily = LoraFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.textPrimary,
                        lineHeight = 26.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = dailyPrompt.reflectionNotes,
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        lineHeight = 17.sp,
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Reflect & write →",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.sage
                    )
                }
            }

            // Categories Section
            Text(
                text = "More to Explore",
                fontFamily = LoraFontFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Category 1: Reflection
            DiscoverCategoryCard(
                title = "Reflection Prompts",
                description = "Gentle questions for quiet afternoons and self-discovery.",
                count = 4,
                onClick = {
                    val prompt = discoverRepository.getPromptsByCategory(DiscoverCategoryType.REFLECTION).firstOrNull()
                    if (prompt != null) onNavigateToPromptDetail(prompt.id)
                }
            )

            // Category 2: Self-Care
            DiscoverCategoryCard(
                title = "Self-Care Ideas",
                description = "Simple practices to ground yourself and bring peace to your mind.",
                count = 3,
                onClick = {
                    val prompt = discoverRepository.getPromptsByCategory(DiscoverCategoryType.SELF_CARE).firstOrNull()
                    if (prompt != null) onNavigateToPromptDetail(prompt.id)
                }
            )

            // Category 3: Guided Journeys
            DiscoverCategoryCard(
                title = "Guided Journeys",
                description = "Structured reflection for life transitions and inner clarity.",
                count = 3,
                onClick = {
                    val prompt = discoverRepository.getPromptsByCategory(DiscoverCategoryType.GUIDED_JOURNEYS).firstOrNull()
                    if (prompt != null) onNavigateToPromptDetail(prompt.id)
                }
            )

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun DiscoverCategoryCard(
    title: String,
    description: String,
    count: Int,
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
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = LoraFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    lineHeight = 15.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
