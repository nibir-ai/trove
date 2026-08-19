package com.trove.journal.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.trove.journal.TroveApplication
import com.trove.journal.ui.backup.GoogleDriveBackupScreen
import com.trove.journal.ui.calendar.CalendarInsightsScreen
import com.trove.journal.ui.composer.NewEntryScreen
import com.trove.journal.ui.detail.EntryDetailScreen
import com.trove.journal.ui.discover.PromptDetailScreen
import com.trove.journal.ui.home.HomeScreen
import com.trove.journal.ui.journal.JournalListScreen
import com.trove.journal.ui.search.SearchScreen
import com.trove.journal.ui.settings.SettingsScreen
import com.trove.journal.ui.theme.LocalTroveColors

private val TroveEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
        slideInVertically(
            initialOffsetY = { (it * 0.06f).toInt() },
            animationSpec = tween(260, easing = FastOutSlowInEasing)
        )
}

private val TroveExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(animationSpec = tween(180, easing = FastOutLinearInEasing)) +
        slideOutVertically(
            targetOffsetY = { (it * 0.06f).toInt() },
            animationSpec = tween(180, easing = FastOutLinearInEasing)
        )
}

private val TrovePopEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing))
}

private val TrovePopExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    fadeOut(animationSpec = tween(180, easing = FastOutLinearInEasing))
}

@Composable
fun TroveNavHost(
    app: TroveApplication,
    navController: NavHostController
) {
    val colors = LocalTroveColors.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in listOf(
        Screen.Home.route,
        Screen.Journal.route,
        Screen.Discover.route
    )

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
                enterTransition = TroveEnterTransition,
                exitTransition = TroveExitTransition,
                popEnterTransition = TrovePopEnterTransition,
                popExitTransition = TrovePopExitTransition
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        journalRepository = app.journalRepository,
                        moodRepository = app.moodRepository,
                        wordOfTheDayRepository = app.wordOfTheDayRepository,
                        onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                        onNavigateToCreateWithMood = { moodKey ->
                            navController.navigate(Screen.Create.createRoute(mood = moodKey))
                        },
                        onNavigateToDetail = { entryId ->
                            navController.navigate(Screen.EntryDetail.createRoute(entryId))
                        }
                    )
                }

                composable(Screen.Journal.route) {
                    JournalListScreen(
                        journalRepository = app.journalRepository,
                        onNavigateToDetail = { entryId ->
                            navController.navigate(Screen.EntryDetail.createRoute(entryId))
                        },
                        onNavigateToSearch = { navController.navigate(Screen.Search.route) }
                    )
                }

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
                    )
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

                composable(
                    route = Screen.EntryDetail.route,
                    arguments = listOf(
                        navArgument("entryId") { type = NavType.StringType }
                    )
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

                composable(Screen.Discover.route) {
                    CalendarInsightsScreen(
                        journalRepository = app.journalRepository,
                        moodRepository = app.moodRepository,
                        discoverRepository = app.discoverRepository,
                        onNavigateToDetail = { entryId ->
                            navController.navigate(Screen.EntryDetail.createRoute(entryId))
                        },
                        onNavigateToPromptDetail = { promptId ->
                            navController.navigate(Screen.PromptDetail.createRoute(promptId))
                        }
                    )
                }

                composable(
                    route = Screen.PromptDetail.route,
                    arguments = listOf(
                        navArgument("promptId") { type = NavType.StringType }
                    )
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

                composable(route = Screen.Search.route) {
                    SearchScreen(
                        searchRepository = app.searchRepository,
                        journalRepository = app.journalRepository,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToDetail = { entryId ->
                            navController.navigate(Screen.EntryDetail.createRoute(entryId))
                        }
                    )
                }

                composable(route = Screen.Settings.route) {
                    SettingsScreen(
                        preferencesRepository = app.preferencesRepository,
                        exportService = app.exportService,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToBackup = {
                            navController.navigate(Screen.GoogleDriveBackup.route)
                        }
                    )
                }

                composable(route = Screen.GoogleDriveBackup.route) {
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
