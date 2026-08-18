package com.trove.journal.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.trove.journal.R
import com.trove.journal.TroveApplication
import com.trove.journal.data.models.AvatarOption
import com.trove.journal.ui.backup.GoogleDriveBackupScreen
import com.trove.journal.ui.calendar.CalendarInsightsScreen
import com.trove.journal.ui.composer.NewEntryScreen
import com.trove.journal.ui.detail.EntryDetailScreen
import com.trove.journal.ui.discover.PromptDetailScreen
import com.trove.journal.ui.home.HomeScreen
import com.trove.journal.ui.journal.JournalListScreen
import com.trove.journal.ui.profile.ProfileScreen
import com.trove.journal.ui.search.SearchScreen
import com.trove.journal.ui.settings.SettingsScreen
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import kotlinx.coroutines.launch

@Composable
fun TroveNavHost(
    app: TroveApplication,
    navController: NavHostController
) {
    val colors = LocalTroveColors.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val displayName by app.preferencesRepository.displayName.collectAsState(initial = "You")
    val intention by app.preferencesRepository.personalIntention.collectAsState(initial = "Mindful • Curious • Growing")
    val selectedAvatar by app.preferencesRepository.selectedAvatar.collectAsState(initial = "avatar_bunny")

    val showBottomBar = currentRoute in listOf(
        Screen.Home.route,
        Screen.Journal.route,
        Screen.Discover.route,
        Screen.Me.route
    )

    fun navigateFromDrawer(targetRoute: String) {
        scope.launch {
            drawerState.close()
            navController.navigate(targetRoute) {
                popUpTo(Screen.Home.route) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showBottomBar,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.surfaceCard,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier
                    .width(300.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Section: Header & Menu Links
                    Column {
                        // Trove Logo in Drawer
                        Image(
                            painter = painterResource(id = if (colors.isDark) R.drawable.trove_logo_dark else R.drawable.trove_logo_light),
                            contentDescription = "Trove",
                            modifier = Modifier
                                .height(36.dp)
                                .padding(vertical = 2.dp),
                            contentScale = ContentScale.Fit
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Everything necessary. Nothing distracting.",
                            fontFamily = LoraFontFamily,
                            fontSize = 11.sp,
                            color = colors.textTertiary
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // User Intention Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceVariant)
                                .clickable { navigateFromDrawer(Screen.Me.route) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = AvatarOption.getDrawable(selectedAvatar)),
                                    contentDescription = "Avatar",
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        fontFamily = LoraFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = intention,
                                        fontSize = 10.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Drawer Navigation Items
                        DrawerMenuItem(
                            icon = Icons.Outlined.Home,
                            label = "Home",
                            isSelected = currentRoute == Screen.Home.route,
                            onClick = { navigateFromDrawer(Screen.Home.route) }
                        )

                        DrawerMenuItem(
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            label = "Journal",
                            isSelected = currentRoute == Screen.Journal.route,
                            onClick = { navigateFromDrawer(Screen.Journal.route) }
                        )

                        DrawerMenuItem(
                            icon = Icons.Outlined.Edit,
                            label = "Write New Entry",
                            isSelected = false,
                            onClick = {
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(Screen.Create.createRoute())
                                }
                            }
                        )

                        DrawerMenuItem(
                            icon = Icons.Outlined.Insights,
                            label = "Mood & Insights",
                            isSelected = currentRoute == Screen.Discover.route,
                            onClick = { navigateFromDrawer(Screen.Discover.route) }
                        )

                        DrawerMenuItem(
                            icon = Icons.Outlined.Search,
                            label = "Search Moments",
                            isSelected = currentRoute == Screen.Search.route,
                            onClick = {
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(Screen.Search.route)
                                }
                            }
                        )

                        DrawerMenuItem(
                            icon = Icons.Outlined.Person,
                            label = "My Profile",
                            isSelected = currentRoute == Screen.Me.route,
                            onClick = { navigateFromDrawer(Screen.Me.route) }
                        )

                        DrawerMenuItem(
                            icon = Icons.Outlined.Settings,
                            label = "Settings",
                            isSelected = currentRoute == Screen.Settings.route,
                            onClick = {
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(Screen.Settings.route)
                                }
                            }
                        )

                        DrawerMenuItem(
                            icon = Icons.Outlined.CloudUpload,
                            label = "Google Drive Backup",
                            isSelected = currentRoute == Screen.GoogleDriveBackup.route,
                            onClick = {
                                scope.launch {
                                    drawerState.close()
                                    navController.navigate(Screen.GoogleDriveBackup.route)
                                }
                            }
                        )
                    }

                    // Bottom Drawer Footer: Theme Quick Toggle & Version
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colors.border.copy(alpha = 0.4f))
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceVariant)
                                .clickable {
                                    scope.launch {
                                        val next = if (colors.isDark) "light" else "dark"
                                        app.preferencesRepository.setThemeMode(next)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (colors.isDark) "Dark Mode" else "Light Mode",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Image(
                                painter = painterResource(id = R.drawable.ic_toggle_light_dark),
                                contentDescription = "Toggle Appearance",
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Trove v1.1.2 • Local-First",
                            fontSize = 10.sp,
                            color = colors.textTertiary,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    TroveBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { targetRoute ->
                            navController.navigate(targetRoute) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            },
            containerColor = colors.bg
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg)
                    .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route,
                    enterTransition = {
                        fadeIn(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.98f, animationSpec = tween(280, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(200, easing = FastOutLinearInEasing)) +
                                scaleOut(targetScale = 0.98f, animationSpec = tween(200, easing = FastOutLinearInEasing))
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.98f, animationSpec = tween(280, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(200, easing = FastOutLinearInEasing))
                    }
                ) {
                    // 1. Home
                    composable(Screen.Home.route) {
                        HomeScreen(
                            moodRepository = app.moodRepository,
                            wordOfTheDayRepository = app.wordOfTheDayRepository,
                            preferencesRepository = app.preferencesRepository,
                            onMenuClick = {
                                scope.launch { drawerState.open() }
                            },
                            onNavigateToCreateWithMood = { moodKey ->
                                navController.navigate(Screen.Create.createRoute(mood = moodKey))
                            }
                        )
                    }

                    // 2. Journal List
                    composable(Screen.Journal.route) {
                        JournalListScreen(
                            journalRepository = app.journalRepository,
                            preferencesRepository = app.preferencesRepository,
                            exportService = app.exportService,
                            onMenuClick = {
                                scope.launch { drawerState.open() }
                            },
                            onNavigateToDetail = { entryId ->
                                navController.navigate(Screen.EntryDetail.createRoute(entryId))
                            },
                            onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                            onNavigateToCalendar = { navController.navigate(Screen.Discover.route) }
                        )
                    }

                    // 3. New Entry Composer (Smooth slide from bottom)
                    composable(
                        route = Screen.Create.route,
                        arguments = listOf(
                            navArgument("entryId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("promptId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("mood") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        ),
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { (it * 0.12f).toInt() },
                                animationSpec = tween(340, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(340))
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { (it * 0.12f).toInt() },
                                animationSpec = tween(240, easing = FastOutLinearInEasing)
                            ) + fadeOut(animationSpec = tween(240))
                        },
                        popEnterTransition = { fadeIn(animationSpec = tween(280)) },
                        popExitTransition = {
                            slideOutVertically(
                                targetOffsetY = { (it * 0.12f).toInt() },
                                animationSpec = tween(240, easing = FastOutLinearInEasing)
                            ) + fadeOut(animationSpec = tween(240))
                        }
                    ) { backStackEntry ->
                        val entryId = backStackEntry.arguments?.getString("entryId")
                        val promptId = backStackEntry.arguments?.getString("promptId")
                        val mood = backStackEntry.arguments?.getString("mood")
                        NewEntryScreen(
                            entryId = entryId,
                            promptId = promptId,
                            initialMoodKey = mood,
                            journalRepository = app.journalRepository,
                            moodRepository = app.moodRepository,
                            discoverRepository = app.discoverRepository,
                            fileStorageService = app.fileStorageService,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    // 4. Entry Detail
                    composable(
                        route = Screen.EntryDetail.route,
                        arguments = listOf(
                            navArgument("entryId") { type = NavType.StringType }
                        ),
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { (it * 0.10f).toInt() },
                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(320))
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { (it * 0.10f).toInt() },
                                animationSpec = tween(220, easing = FastOutLinearInEasing)
                            ) + fadeOut(animationSpec = tween(220))
                        }
                    ) { backStackEntry ->
                        val entryId = backStackEntry.arguments?.getString("entryId") ?: ""
                        EntryDetailScreen(
                            entryId = entryId,
                            journalRepository = app.journalRepository,
                            fileStorageService = app.fileStorageService,
                            exportService = app.exportService,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToEdit = { editEntryId ->
                                navController.navigate(Screen.Create.createRoute(entryId = editEntryId))
                            }
                        )
                    }

                    // 5. Discover (Calendar & Insights Hub)
                    composable(Screen.Discover.route) {
                        CalendarInsightsScreen(
                            journalRepository = app.journalRepository,
                            moodRepository = app.moodRepository,
                            discoverRepository = app.discoverRepository,
                            preferencesRepository = app.preferencesRepository,
                            onMenuClick = {
                                scope.launch { drawerState.open() }
                            },
                            onNavigateToDetail = { entryId ->
                                navController.navigate(Screen.EntryDetail.createRoute(entryId))
                            },
                            onNavigateToPromptDetail = { promptId ->
                                navController.navigate(Screen.PromptDetail.createRoute(promptId))
                            }
                        )
                    }

                    // 6. Calendar Screen Route
                    composable(Screen.Calendar.route) {
                        CalendarInsightsScreen(
                            journalRepository = app.journalRepository,
                            moodRepository = app.moodRepository,
                            discoverRepository = app.discoverRepository,
                            preferencesRepository = app.preferencesRepository,
                            onMenuClick = {
                                scope.launch { drawerState.open() }
                            },
                            onNavigateToDetail = { entryId ->
                                navController.navigate(Screen.EntryDetail.createRoute(entryId))
                            },
                            onNavigateToPromptDetail = { promptId ->
                                navController.navigate(Screen.PromptDetail.createRoute(promptId))
                            }
                        )
                    }

                    // 7. Prompt Detail
                    composable(
                        route = Screen.PromptDetail.route,
                        arguments = listOf(
                            navArgument("promptId") { type = NavType.StringType }
                        ),
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { (it * 0.10f).toInt() },
                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(320))
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { (it * 0.10f).toInt() },
                                animationSpec = tween(220, easing = FastOutLinearInEasing)
                            ) + fadeOut(animationSpec = tween(220))
                        }
                    ) { backStackEntry ->
                        val promptId = backStackEntry.arguments?.getString("promptId") ?: ""
                        PromptDetailScreen(
                            promptId = promptId,
                            discoverRepository = app.discoverRepository,
                            onNavigateBack = { navController.popBackStack() },
                            onStartWriting = { pid ->
                                navController.navigate(Screen.Create.createRoute(promptId = pid))
                            }
                        )
                    }

                    // 8. Search
                    composable(
                        route = Screen.Search.route,
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { (it * 0.08f).toInt() },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(300))
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { (it * 0.08f).toInt() },
                                animationSpec = tween(200, easing = FastOutLinearInEasing)
                            ) + fadeOut(animationSpec = tween(200))
                        }
                    ) {
                        SearchScreen(
                            searchRepository = app.searchRepository,
                            journalRepository = app.journalRepository,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToDetail = { entryId ->
                                navController.navigate(Screen.EntryDetail.createRoute(entryId))
                            }
                        )
                    }

                    // 9. Profile Screen
                    composable(Screen.Me.route) {
                        ProfileScreen(
                            journalRepository = app.journalRepository,
                            moodRepository = app.moodRepository,
                            preferencesRepository = app.preferencesRepository,
                            onMenuClick = {
                                scope.launch { drawerState.open() }
                            },
                            onNavigateToDetail = { entryId ->
                                navController.navigate(Screen.EntryDetail.createRoute(entryId))
                            }
                        )
                    }

                    // 10. Settings Screen
                    composable(
                        route = Screen.Settings.route,
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { (it * 0.08f).toInt() },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(300))
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { (it * 0.08f).toInt() },
                                animationSpec = tween(200, easing = FastOutLinearInEasing)
                            ) + fadeOut(animationSpec = tween(200))
                        }
                    ) {
                        SettingsScreen(
                            preferencesRepository = app.preferencesRepository,
                            exportService = app.exportService,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToBackup = {
                                navController.navigate(Screen.GoogleDriveBackup.route)
                            }
                        )
                    }

                    // 11. Google Drive Backup
                    composable(
                        route = Screen.GoogleDriveBackup.route,
                        enterTransition = {
                            slideInVertically(
                                initialOffsetY = { (it * 0.08f).toInt() },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(300))
                        },
                        exitTransition = {
                            slideOutVertically(
                                targetOffsetY = { (it * 0.08f).toInt() },
                                animationSpec = tween(200, easing = FastOutLinearInEasing)
                            ) + fadeOut(animationSpec = tween(200))
                        }
                    ) {
                        GoogleDriveBackupScreen(
                            backupService = app.backupService,
                            googleDriveManager = app.googleDriveManager,
                            restoreService = app.restoreService,
                            preferencesRepository = app.preferencesRepository,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTroveColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) colors.surfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) colors.sage else colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = label,
            fontFamily = SansFontFamily,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) colors.textPrimary else colors.textSecondary
        )
    }
}
