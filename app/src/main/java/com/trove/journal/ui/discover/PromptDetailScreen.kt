package com.trove.journal.ui.discover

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.data.local.DiscoverRepository
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors

@Composable
fun PromptDetailScreen(
    promptId: String,
    discoverRepository: DiscoverRepository,
    onNavigateBack: () -> Unit,
    onStartWriting: (promptId: String) -> Unit
) {
    val colors = LocalTroveColors.current
    val scrollState = rememberScrollState()

    val prompt = remember(promptId) {
        discoverRepository.getPromptById(promptId) ?: discoverRepository.getDailyPrompt()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            onBackClick = onNavigateBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            // Category Tag
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = prompt.category,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.sage
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main Title
            Text(
                text = prompt.title,
                fontFamily = LoraFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textPrimary,
                lineHeight = 34.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Description Paragraph
            Text(
                text = prompt.reflectionNotes,
                fontFamily = SansFontFamily,
                fontSize = 14.sp,
                color = colors.textSecondary,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Consider These Section
            Text(
                text = "Consider these",
                fontFamily = LoraFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            )

            Spacer(modifier = Modifier.height(14.dp))

            prompt.supportingQuestions.forEach { question ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.sage)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = question,
                        fontFamily = SansFontFamily,
                        fontSize = 14.sp,
                        color = colors.textPrimary,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Start Writing Button
            Button(
                onClick = { onStartWriting(prompt.id) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.sage,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start writing",
                        fontFamily = SansFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}
