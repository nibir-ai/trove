package com.trove.journal.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import java.time.LocalTime

object TimeGreetingHelper {
    data class GreetingInfo(
        val title: String,
        val subtitle: String,
        val bannerDrawable: Int
    )

    fun getGreeting(time: LocalTime = LocalTime.now()): GreetingInfo {
        val hour = time.hour
        return when (hour) {
            in 5..10 -> GreetingInfo(
                title = "Good Morning",
                subtitle = "Take a moment to check in with yourself and start your day with intention.",
                bannerDrawable = R.drawable.greeting_good_morning
            )
            in 11..12 -> GreetingInfo(
                title = "Good Noon",
                subtitle = "Pause for a quiet breath in the middle of your day.",
                bannerDrawable = R.drawable.greeting_good_noon
            )
            in 13..16 -> GreetingInfo(
                title = "Good Afternoon",
                subtitle = "Let your thoughts settle as the gentle daylight shifts.",
                bannerDrawable = R.drawable.greeting_good_afternoon
            )
            in 17..20 -> GreetingInfo(
                title = "Good Evening",
                subtitle = "Take a moment to check in with yourself and end your day with intention.",
                bannerDrawable = R.drawable.greeting_good_evening
            )
            else -> GreetingInfo(
                title = "Good Night",
                subtitle = "Release the day and find restful stillness beside the window.",
                bannerDrawable = R.drawable.greeting_good_night
            )
        }
    }
}

@Composable
fun TroveTopBar(
    title: String? = null,
    onMenuClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    subtitle: String? = null,
    showLogo: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalTroveColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Action: Back or Menu with tactile spring animation
            if (onBackClick != null) {
                val backInteractionSource = remember { MutableInteractionSource() }
                val isBackPressed by backInteractionSource.collectIsPressedAsState()
                val backScale by animateFloatAsState(
                    targetValue = if (isBackPressed) 0.88f else 1.0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "back_scale"
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .graphicsLayer { scaleX = backScale; scaleY = backScale }
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = backInteractionSource,
                            indication = null,
                            onClick = onBackClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = "Back",
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else if (onMenuClick != null) {
                val menuInteractionSource = remember { MutableInteractionSource() }
                val isMenuPressed by menuInteractionSource.collectIsPressedAsState()
                val menuScale by animateFloatAsState(
                    targetValue = if (isMenuPressed) 0.88f else 1.0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "menu_scale"
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .graphicsLayer { scaleX = menuScale; scaleY = menuScale }
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = menuInteractionSource,
                            indication = null,
                            onClick = onMenuClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_menu),
                        contentDescription = "Menu",
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(44.dp))
            }

            // Center Content: Logo or Title
            if (showLogo) {
                Image(
                    painter = painterResource(id = if (colors.isDark) R.drawable.trove_logo_dark else R.drawable.trove_logo_light),
                    contentDescription = "Trove",
                    modifier = Modifier
                        .height(34.dp)
                        .padding(vertical = 2.dp),
                    contentScale = ContentScale.Fit
                )
            } else if (title != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        fontFamily = LoraFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = colors.textTertiary
                        )
                    }
                }
            }

            // Right Action: Theme Switcher with smooth rotation/scale micro-interaction
            val themeInteractionSource = remember { MutableInteractionSource() }
            val isThemePressed by themeInteractionSource.collectIsPressedAsState()
            val themeScale by animateFloatAsState(
                targetValue = if (isThemePressed) 0.84f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "theme_scale"
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer { scaleX = themeScale; scaleY = themeScale }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = themeInteractionSource,
                        indication = null
                    ) {
                        onToggleTheme?.invoke()
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_toggle_light_dark),
                    contentDescription = "Toggle Light / Dark Mode",
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
fun TroveCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalTroveColors.current.surfaceCard,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = LocalTroveColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cardScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.965f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "card_scale"
    )

    val animatedBgColor by animateColorAsState(
        targetValue = backgroundColor,
        animationSpec = tween(300),
        label = "card_bg"
    )

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(animatedBgColor)
            .border(width = 1.dp, color = colors.border.copy(alpha = 0.5f), shape = RoundedCornerShape(cornerRadius))
            .then(clickableModifier)
    ) {
        content()
    }
}

@Composable
fun MoodBadge(
    mood: MoodType,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = mood.iconRes),
            contentDescription = mood.title,
            modifier = Modifier.size(size)
        )
    }
}
