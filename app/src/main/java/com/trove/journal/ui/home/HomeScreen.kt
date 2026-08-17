package com.trove.journal.ui.home

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.trove.journal.ui.theme.SansFontFamily
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.local.MoodRepository
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.data.local.WordOfTheDayRepository
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.components.TimeGreetingHelper
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HomeScreen(
    moodRepository: MoodRepository,
    wordOfTheDayRepository: WordOfTheDayRepository,
    preferencesRepository: PreferencesRepository,
    onMenuClick: () -> Unit,
    onNavigateToCreateWithMood: (String) -> Unit
) {
    val colors = LocalTroveColors.current
    val context = LocalContext.current
    val view = LocalView.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val displayName by preferencesRepository.displayName.collectAsState(initial = "You")
    val moodHistory by moodRepository.moodHistory.collectAsState()
    val todayMood = remember(moodHistory) { moodRepository.getMoodForDate(LocalDate.now()) }

    val wordOfTheDay by wordOfTheDayRepository.wordOfTheDay.collectAsState()
    val wotdBackgroundDrawable = remember { wordOfTheDayRepository.getBackgroundDrawableForDate() }

    var isWordCopied by remember { mutableStateOf(false) }

    val greetingInfo = remember { TimeGreetingHelper.getGreeting() }
    val greetingText = greetingInfo.title
    val greetingSubtitle = greetingInfo.subtitle
    val greetingDrawable = greetingInfo.bannerDrawable

    fun copyWordOfTheDay() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        clipboardManager.setText(AnnotatedString(wordOfTheDay.word))
        Toast.makeText(context, "“${wordOfTheDay.word}” copied to clipboard", Toast.LENGTH_SHORT).show()
        isWordCopied = true
        scope.launch {
            delay(2000)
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
            // 1. Time-Aware Header Greeting Card
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 195.dp)
                ) {
                    // Full-size rich background artwork spanning the right side
                    Image(
                        painter = painterResource(id = greetingDrawable),
                        contentDescription = "Greeting Artwork",
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .matchParentSize()
                            .align(Alignment.CenterEnd)
                            .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)),
                        contentScale = ContentScale.Crop
                    )

                    // Soft gradient overlay to ensure text readability without compromising artwork
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to colors.surfaceCard,
                                    0.42f to colors.surfaceCard.copy(alpha = 0.95f),
                                    0.60f to colors.surfaceCard.copy(alpha = 0.4f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )

                    // Text strictly confined to the left
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .padding(horizontal = 22.dp, vertical = 22.dp)
                            .align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (displayName.isNotBlank() && displayName != "You") "$greetingText, $displayName" else greetingText,
                            fontFamily = SansFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            lineHeight = 25.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = greetingSubtitle,
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.textSecondary,
                            lineHeight = 17.sp,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
            }

            // 2. Mood Check-in Card (Tapping creates entry!)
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
                    Text(
                        text = "How are you feeling?",
                        fontFamily = SansFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MoodType.entries.forEach { mood ->
                            val isSelected = todayMood == mood
                            val moodInteractionSource = remember { MutableInteractionSource() }
                            val isMoodPressed by moodInteractionSource.collectIsPressedAsState()

                            val moodScale by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = when {
                                    isMoodPressed -> 0.88f
                                    isSelected -> 1.12f
                                    else -> 1.0f
                                },
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                ),
                                label = "mood_scale"
                            )

                            val moodBgColor by androidx.compose.animation.animateColorAsState(
                                targetValue = if (isSelected) colors.sage.copy(alpha = 0.25f) else Color.Transparent,
                                animationSpec = androidx.compose.animation.core.tween(240),
                                label = "mood_bg"
                            )

                            val moodBorderWidth by androidx.compose.animation.core.animateDpAsState(
                                targetValue = if (isSelected) 2.dp else 0.dp,
                                animationSpec = androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMedium),
                                label = "mood_border"
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = moodScale
                                        scaleY = moodScale
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(
                                        interactionSource = moodInteractionSource,
                                        indication = null
                                    ) {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        scope.launch {
                                            moodRepository.recordMood(mood)
                                            onNavigateToCreateWithMood(mood.key)
                                        }
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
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
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = mood.title,
                                    fontFamily = SansFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) colors.sage else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 3. Word of the Day Card (Tapping copies the word!)
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard,
                onClick = { copyWordOfTheDay() }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 205.dp)
                ) {
                    // Full-size rich botanical artwork on the right side
                    Image(
                        painter = painterResource(id = wotdBackgroundDrawable),
                        contentDescription = "Word of the Day Artwork",
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .matchParentSize()
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)),
                        contentScale = ContentScale.Crop
                    )

                    // Soft gradient overlay to ensure text readability without compromising artwork
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to colors.surfaceCard,
                                    0.44f to colors.surfaceCard.copy(alpha = 0.95f),
                                    0.62f to colors.surfaceCard.copy(alpha = 0.35f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )

                    // Text content strictly on the left - automatically expands if description is long!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .padding(horizontal = 22.dp, vertical = 20.dp)
                            .align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Tag with Copied notification
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "WORD OF THE DAY",
                                    fontFamily = SansFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.sage,
                                    letterSpacing = 0.8.sp
                                )
                            }

                            AnimatedVisibility(
                                visible = isWordCopied,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.sage)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Copied",
                                        fontFamily = SansFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = wordOfTheDay.word,
                            fontFamily = SansFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )

                        if (wordOfTheDay.phonetic != null) {
                            Text(
                                text = wordOfTheDay.phonetic!!,
                                fontFamily = SansFontFamily,
                                fontSize = 12.sp,
                                fontStyle = FontStyle.Italic,
                                color = colors.sage
                            )
                        }

                        Text(
                            text = wordOfTheDay.definition,
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.textSecondary,
                            lineHeight = 17.sp,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}
