package com.trove.journal.data.local

import android.content.Context
import com.trove.journal.R
import com.trove.journal.data.models.WordOfTheDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class WordOfTheDayRepository(
    private val context: Context,
    private val fileStorage: FileStorageService
) {
    private val cacheFile = File(fileStorage.metadataDir, "wotd-cache.json")
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val _wordOfTheDay = MutableStateFlow<WordOfTheDay>(getCuratedWordForDate(LocalDate.now()))
    val wordOfTheDay: StateFlow<WordOfTheDay> = _wordOfTheDay.asStateFlow()

    private val bgDrawables = listOf(
        R.drawable.wotd_bg_1, R.drawable.wotd_bg_2, R.drawable.wotd_bg_3, R.drawable.wotd_bg_4,
        R.drawable.wotd_bg_5, R.drawable.wotd_bg_6, R.drawable.wotd_bg_7, R.drawable.wotd_bg_8,
        R.drawable.wotd_bg_9, R.drawable.wotd_bg_10, R.drawable.wotd_bg_11, R.drawable.wotd_bg_12,
        R.drawable.wotd_bg_13, R.drawable.wotd_bg_14, R.drawable.wotd_bg_15, R.drawable.wotd_bg_16,
        R.drawable.wotd_bg_17, R.drawable.wotd_bg_18, R.drawable.wotd_bg_19, R.drawable.wotd_bg_20
    )

    fun getBackgroundDrawableForDate(date: LocalDate = LocalDate.now()): Int {
        val index = (date.dayOfYear - 1).mod(bgDrawables.size)
        return bgDrawables[index]
    }

    suspend fun getOrFetchTodayWord(): WordOfTheDay = withContext(Dispatchers.IO) {
        val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

        // 1. Check disk cache
        val cachedContent = fileStorage.readFile(cacheFile)
        if (cachedContent != null) {
            try {
                val cached = fileStorage.json.decodeFromString<WordOfTheDay>(cachedContent)
                if (cached.date == todayStr) {
                    _wordOfTheDay.value = cached
                    return@withContext cached
                }
            } catch (e: Exception) {
                // Ignore parse failure
            }
        }

        // 2. Fetch or generate new for today
        val fallback = getCuratedWordForDate(LocalDate.now())
        var result = fallback

        try {
            val url = "https://api.dictionaryapi.dev/api/v2/entries/en/${fallback.word.lowercase()}"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string()
                if (!body.isNullOrBlank()) {
                    val jsonArray = JSONArray(body)
                    if (jsonArray.length() > 0) {
                        val first = jsonArray.getJSONObject(0)
                        val word = first.optString("word", fallback.word).replaceFirstChar { it.uppercase() }
                        val phonetic = first.optString("phonetic", fallback.phonetic)
                        val meanings = first.optJSONArray("meanings")
                        var partOfSpeech = fallback.partOfSpeech
                        var definition = fallback.definition

                        if (meanings != null && meanings.length() > 0) {
                            val firstMeaning = meanings.getJSONObject(0)
                            partOfSpeech = firstMeaning.optString("partOfSpeech", partOfSpeech)
                            val defs = firstMeaning.optJSONArray("definitions")
                            if (defs != null && defs.length() > 0) {
                                definition = defs.getJSONObject(0).optString("definition", definition)
                            }
                        }

                        result = WordOfTheDay(
                            word = word,
                            phonetic = phonetic,
                            partOfSpeech = partOfSpeech,
                            definition = definition,
                            quote = fallback.quote,
                            date = todayStr,
                            backgroundAsset = "wotd_bg_${((LocalDate.now().dayOfYear - 1) % 20) + 1}.png"
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // Keep fallback
        }

        // Save to cache
        try {
            val jsonStr = fileStorage.json.encodeToString(result)
            fileStorage.atomicWrite(cacheFile, jsonStr)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        _wordOfTheDay.value = result
        result
    }

    private fun getCuratedWordForDate(date: LocalDate): WordOfTheDay {
        val curatedList = listOf(
            WordOfTheDay(
                word = "Serenity",
                phonetic = "/səˈrɛn.ɪ.ti/",
                partOfSpeech = "noun",
                definition = "The state of being calm, peaceful, and untroubled; a quiet clarity of mind.",
                quote = "A gentle reminder to slow down.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_1.png"
            ),
            WordOfTheDay(
                word = "Sonder",
                phonetic = "/ˈsɒn.dər/",
                partOfSpeech = "noun",
                definition = "The realization that each random passerby is living a life as vivid and complex as your own.",
                quote = "We are all walking our own quiet journeys.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_2.png"
            ),
            WordOfTheDay(
                word = "Solitude",
                phonetic = "/ˈsɒl.ɪ.tjuːd/",
                partOfSpeech = "noun",
                definition = "The state or situation of being alone, especially when pleasant and restful.",
                quote = "Silence is where the soul catches its breath.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_3.png"
            ),
            WordOfTheDay(
                word = "Equanimity",
                phonetic = "/ˌiː.kwəˈnɪm.ə.ti/",
                partOfSpeech = "noun",
                definition = "Mental calmness, composure, and evenness of temper, especially in a difficult situation.",
                quote = "Still water reflects the world clearly.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_4.png"
            ),
            WordOfTheDay(
                word = "Petrichor",
                phonetic = "/ˈpɛt.rɪ.kɔːr/",
                partOfSpeech = "noun",
                definition = "A pleasant, earthy smell that frequently accompanies the first rain after a long period of warm, dry weather.",
                quote = "Renewal begins with a quiet drop.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_5.png"
            ),
            WordOfTheDay(
                word = "Komorebi",
                phonetic = "/ko-mo-re-bi/",
                partOfSpeech = "noun",
                definition = "Sunlight filtering through the leaves of trees, casting gentle dancing shadows on the earth.",
                quote = "Light finds a way through every canopy.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_6.png"
            ),
            WordOfTheDay(
                word = "Halcyon",
                phonetic = "/ˈhæl.si.ən/",
                partOfSpeech = "adjective",
                definition = "Denoting a period of time in the past that was idyllically happy and peaceful.",
                quote = "Golden moments stay within us.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_7.png"
            ),
            WordOfTheDay(
                word = "Epiphany",
                phonetic = "/ɪˈpɪf.ən.i/",
                partOfSpeech = "noun",
                definition = "A moment of sudden revelation, insight, or intuitive realization.",
                quote = "Truth arrives softly when we listen.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_8.png"
            ),
            WordOfTheDay(
                word = "Meraki",
                phonetic = "/may-rah-kee/",
                partOfSpeech = "adjective",
                definition = "Doing something with soul, creativity, or love; putting a piece of yourself into your work.",
                quote = "Create with heart.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_9.png"
            ),
            WordOfTheDay(
                word = "Apricity",
                phonetic = "/æˈprɪs.ɪ.ti/",
                partOfSpeech = "noun",
                definition = "The warmth of the sun in winter; finding gentleness amidst coldness.",
                quote = "Even in winter, warmth is present.",
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                backgroundAsset = "wotd_bg_10.png"
            )
        )
        val index = (date.dayOfYear - 1).mod(curatedList.size)
        return curatedList[index]
    }
}
