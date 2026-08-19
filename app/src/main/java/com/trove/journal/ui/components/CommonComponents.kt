package com.trove.journal.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.R
import com.trove.journal.data.models.MoodType
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.TroveMotion
import com.trove.journal.ui.theme.TrovePillText
import com.trove.journal.ui.theme.TroveTitle
import java.time.LocalTime

object TimeGreetingHelper {
    fun getGreeting(time: LocalTime = LocalTime.now()): String = when (time.hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }
}

@Composable
fun TroveTopBar(
    title: String? = null,
    onBackClick: (() -> Unit)? = null,
    startContent: (@Composable () -> Unit)? = null,
    endContent: (@Composable () -> Unit)? = null,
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
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.CenterStart) {
                when {
                    onBackClick != null -> TroveIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBackClick
                    )
                    startContent != null -> startContent()
                    showLogo -> {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = if (colors.isDark) R.drawable.trove_logo_dark else R.drawable.trove_logo_light),
                            contentDescription = "Trove",
                            modifier = Modifier.size(width = 96.dp, height = 28.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            if (title != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = TroveTitle.copy(color = colors.textPrimary),
                        maxLines = 1
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            color = colors.textTertiary
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.CenterEnd) {
                if (endContent != null) endContent()
            }
        }
    }
}

@Composable
fun TroveIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalTroveColors.current.textPrimary,
    containerColor: Color = LocalTroveColors.current.surface,
    size: Dp = 40.dp
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = TroveMotion.tactilePressSpring(),
        label = "btn_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, colors.border.copy(alpha = 0.5f), CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun TroveCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = LocalTroveColors.current.surfaceCard,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = LocalTroveColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cardScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1.0f,
        animationSpec = TroveMotion.tactilePressSpring(),
        label = "card_scale"
    )

    val animatedBgColor by animateColorAsState(
        targetValue = backgroundColor,
        animationSpec = tween(TroveMotion.Deliberate),
        label = "bg_color"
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
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(animatedBgColor)
            .border(width = 1.dp, color = colors.border.copy(alpha = 0.55f), shape = RoundedCornerShape(cornerRadius))
            .then(clickableModifier)
    ) {
        content()
    }
}

@Composable
fun TrovePillToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTroveColors.current
    val view = LocalView.current

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.border.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.94f else 1.0f,
                animationSpec = TroveMotion.tactilePressSpring(),
                label = "pill_scale"
            )

            Box(
                modifier = Modifier
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) (if (colors.isDark) colors.surfaceVariant else colors.surfaceCard) else Color.Transparent)
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) colors.border.copy(alpha = 0.6f) else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onSelectIndex(index)
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = TrovePillText.copy(
                        color = if (isSelected) colors.textPrimary else colors.textTertiary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
fun TagPill(
    tag: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    isSelected: Boolean = false
) {
    val colors = LocalTroveColors.current
    val clickableMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) colors.sageContainer else colors.surfaceVariant.copy(alpha = 0.7f))
            .border(
                1.dp,
                if (isSelected) colors.sage.copy(alpha = 0.5f) else colors.border.copy(alpha = 0.4f),
                RoundedCornerShape(12.dp)
            )
            .then(clickableMod)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = "#$tag",
            fontFamily = SansFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (isSelected) colors.sage else colors.textSecondary
        )
    }
}

@Composable
fun MoodBadge(
    mood: MoodType,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(id = mood.iconRes),
            contentDescription = mood.title,
            modifier = Modifier.size(size)
        )
    }
}
