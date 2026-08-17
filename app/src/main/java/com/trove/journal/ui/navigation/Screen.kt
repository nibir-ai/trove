package com.trove.journal.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Journal : Screen("journal")
    data object Create : Screen("create?entryId={entryId}&promptId={promptId}&mood={mood}") {
        fun createRoute(entryId: String? = null, promptId: String? = null, mood: String? = null): String {
            val builder = StringBuilder("create?")
            if (entryId != null) builder.append("entryId=$entryId&")
            if (promptId != null) builder.append("promptId=$promptId&")
            if (mood != null) builder.append("mood=$mood")
            return builder.toString().trimEnd('&', '?')
        }
    }
    data object Discover : Screen("discover")
    data object Me : Screen("me")
    data object Settings : Screen("settings")

    data object EntryDetail : Screen("entry_detail/{entryId}") {
        fun createRoute(entryId: String): String = "entry_detail/$entryId"
    }

    data object Calendar : Screen("calendar")
    data object MoodInsights : Screen("mood_insights")
    data object PromptDetail : Screen("prompt_detail/{promptId}") {
        fun createRoute(promptId: String): String = "prompt_detail/$promptId"
    }
    data object Search : Screen("search")
    data object GoogleDriveBackup : Screen("google_drive_backup")
}
