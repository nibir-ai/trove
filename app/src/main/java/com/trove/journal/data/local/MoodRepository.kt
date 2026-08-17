package com.trove.journal.data.local

import com.trove.journal.data.models.DailyMood
import com.trove.journal.data.models.MoodHistory
import com.trove.journal.data.models.MoodType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MoodRepository(
    private val fileStorage: FileStorageService,
    private val scope: CoroutineScope
) {
    private val moodFile = File(fileStorage.moodsDir, "mood-history.json")
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private val _moodHistory = MutableStateFlow<MoodHistory>(MoodHistory())
    val moodHistory: StateFlow<MoodHistory> = _moodHistory.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            loadMoodHistory()
        }
    }

    suspend fun loadMoodHistory(): MoodHistory = withContext(Dispatchers.IO) {
        val content = fileStorage.readFile(moodFile)
        if (content != null) {
            try {
                val loaded = fileStorage.json.decodeFromString<MoodHistory>(content)
                _moodHistory.value = loaded
                return@withContext loaded
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        val empty = MoodHistory()
        _moodHistory.value = empty
        empty
    }

    suspend fun recordMood(mood: MoodType, date: LocalDate = LocalDate.now()): Boolean = withContext(Dispatchers.IO) {
        val dateKey = date.format(dateFormatter)
        val dailyMood = DailyMood(
            date = dateKey,
            mood = mood.key,
            timestamp = System.currentTimeMillis()
        )
        val current = _moodHistory.value.checkIns.toMutableMap()
        current[dateKey] = dailyMood
        val updated = MoodHistory(checkIns = current)

        val jsonStr = fileStorage.json.encodeToString(updated)
        val success = fileStorage.atomicWrite(moodFile, jsonStr)
        if (success) {
            _moodHistory.value = updated
        }
        success
    }

    fun getTodayMood(): MoodType? {
        val todayKey = LocalDate.now().format(dateFormatter)
        val daily = _moodHistory.value.checkIns[todayKey] ?: return null
        return MoodType.fromKey(daily.mood)
    }

    fun getMoodForDate(date: LocalDate): MoodType? {
        val key = date.format(dateFormatter)
        val daily = _moodHistory.value.checkIns[key] ?: return null
        return MoodType.fromKey(daily.mood)
    }

    fun getMonthlyDistribution(yearMonth: LocalDate = LocalDate.now()): Map<MoodType, Int> {
        val counts = mutableMapOf<MoodType, Int>()
        MoodType.entries.forEach { counts[it] = 0 }

        val checkIns = _moodHistory.value.checkIns
        for ((dateStr, daily) in checkIns) {
            try {
                val date = LocalDate.parse(dateStr, dateFormatter)
                if (date.year == yearMonth.year && date.monthValue == yearMonth.monthValue) {
                    val type = MoodType.fromKey(daily.mood)
                    if (type != null) {
                        counts[type] = (counts[type] ?: 0) + 1
                    }
                }
            } catch (e: Exception) {
                // Ignore parse issues
            }
        }
        return counts
    }

    fun getStreakStats(entryDates: Set<LocalDate> = emptySet()): StreakStats {
        val checkIns = _moodHistory.value.checkIns
        val moodDates = checkIns.keys.mapNotNull {
            try { LocalDate.parse(it, dateFormatter) } catch (e: Exception) { null }
        }.toSet()

        val allActiveDates = (moodDates + entryDates).sorted()

        if (allActiveDates.isEmpty()) {
            return StreakStats(
                currentStreak = 0,
                longestStreak = 0,
                checkInsThisMonth = 0,
                mostCommonMood = MoodType.GOOD
            )
        }

        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val activeSet = allActiveDates.toSet()

        val hasActivityToday = activeSet.contains(today)
        val hasActivityYesterday = activeSet.contains(yesterday)

        var currentStreak = 0
        if (hasActivityToday || hasActivityYesterday) {
            var checkDate = if (hasActivityToday) today else yesterday
            while (activeSet.contains(checkDate)) {
                currentStreak++
                checkDate = checkDate.minusDays(1)
            }
        }

        var longestStreak = 0
        var tempStreak = 0
        var prevDate: LocalDate? = null
        for (d in allActiveDates) {
            if (prevDate == null) {
                tempStreak = 1
            } else if (d == prevDate.plusDays(1)) {
                tempStreak++
            } else if (d != prevDate) {
                tempStreak = 1
            }
            if (tempStreak > longestStreak) {
                longestStreak = tempStreak
            }
            prevDate = d
        }
        longestStreak = maxOf(longestStreak, currentStreak)

        val currentMonthCounts = getMonthlyDistribution(today)
        val checkInsThisMonth = allActiveDates.count { it.year == today.year && it.monthValue == today.monthValue }
        val mostCommon = currentMonthCounts.filter { it.value > 0 }.maxByOrNull { it.value }?.key ?: MoodType.GOOD

        return StreakStats(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            checkInsThisMonth = checkInsThisMonth,
            mostCommonMood = mostCommon
        )
    }

    data class StreakStats(
        val currentStreak: Int,
        val longestStreak: Int,
        val checkInsThisMonth: Int,
        val mostCommonMood: MoodType
    )
}
