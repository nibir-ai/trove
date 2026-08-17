package com.trove.journal.ui.navigation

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.trove.journal.R
import com.trove.journal.ui.theme.LocalTroveColors

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val iconRes: Int
) {
    data object Home : BottomNavItem(Screen.Home.route, "Home", R.drawable.ic_home)
    data object Journal : BottomNavItem(Screen.Journal.route, "Journal", R.drawable.ic_journal)
    data object Create : BottomNavItem(Screen.Create.createRoute(), "Create", R.drawable.ic_pen)
    data object Discover : BottomNavItem(Screen.Discover.route, "Discover", R.drawable.ic_discover)
    data object Me : BottomNavItem(Screen.Me.route, "Me", R.drawable.ic_profile)
}

@Composable
fun TroveBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTroveColors.current
    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.Journal,
        BottomNavItem.Create,
        BottomNavItem.Discover,
        BottomNavItem.Me
    )

    // Smooth organic river pebble shape
    val pebbleShape = remember {
        RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 16.dp,
            bottomEnd = 26.dp,
            bottomStart = 18.dp
        )
    }

    // Warm terracotta clay pebble tone
    val pebbleBackground = if (colors.isDark) {
        Color(0xFF3E312B)
    } else {
        Color(0xFFE8D7C6)
    }

    val pebbleBorder = if (colors.isDark) {
        Color(0xFF5A483E)
    } else {
        Color(0xFFD0BCAB)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bg)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(colors.surface.copy(alpha = 0.95f))
                .border(
                    width = 1.dp,
                    color = colors.border.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(32.dp)
                )
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                if (item == BottomNavItem.Create) {
                    // Center Pebble Pen Button with smooth spring press animation
                    val penScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.90f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "pen_scale"
                    )

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .graphicsLayer {
                                scaleX = penScale
                                scaleY = penScale
                            }
                            .shadow(elevation = 3.dp, shape = pebbleShape)
                            .clip(pebbleShape)
                            .background(pebbleBackground)
                            .border(width = 1.5.dp, color = pebbleBorder, shape = pebbleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                onNavigate(Screen.Create.createRoute())
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_pen),
                            contentDescription = "Create Entry",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                } else {
                    val tabScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.88f
                            isSelected -> 1.14f
                            else -> 1.0f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tab_scale"
                    )

                    val animatedTabBg by animateColorAsState(
                        targetValue = if (isSelected) colors.surfaceVariant.copy(alpha = 0.85f) else Color.Transparent,
                        animationSpec = tween(240),
                        label = "tab_bg"
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = tabScale
                                scaleY = tabScale
                            }
                            .clip(CircleShape)
                            .background(animatedTabBg)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                onNavigate(item.route)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = item.iconRes),
                            contentDescription = item.title,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}
