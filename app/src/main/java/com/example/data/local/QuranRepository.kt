package com.example.data.local

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import com.example.data.model.Ayah
import com.example.data.model.AyahWithTranslation
import com.example.data.model.Surah
import com.example.data.model.SurahWithTranslation
import com.example.data.model.TranslationAyah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

class QuranRepository(
    private val context: Context,
    private val bookmarkDao: BookmarkDao,
    private val lastReadDao: LastReadDao
) {
    private data class SearchEntry(
        val surah: Surah,
        val idString: String,
        val lowerTransliteration: String,
        val normalizedTransliteration: String
    )

    private val surahsMutex = Mutex()
    private val translationsMutex = Mutex()
    private val bookmarkMutex = Mutex()

    @Volatile
    private var cachedSurahs: List<Surah>? = null

    @Volatile
    private var cachedSurahsById: Map<Int, Surah>? = null

    @Volatile
    private var cachedSearchIndex: List<SearchEntry>? = null

    @Volatile
    private var cachedTranslations: Map<Int, List<TranslationAyah>>? = null

    private val cachedSurahsWithTranslation = ConcurrentHashMap<Int, SurahWithTranslation>()

    // 30 Juz Start Points: (SurahId, AyahId)
    private val juzStarts = listOf(
        Pair(1, 1),
        Pair(2, 142),
        Pair(2, 253),
        Pair(3, 93),
        Pair(4, 24),
        Pair(4, 148),
        Pair(5, 82),
        Pair(6, 111),
        Pair(7, 88),
        Pair(8, 41),
        Pair(9, 93),
        Pair(11, 6),
        Pair(12, 53),
        Pair(15, 1),
        Pair(17, 1),
        Pair(18, 75),
        Pair(21, 1),
        Pair(23, 1),
        Pair(25, 21),
        Pair(27, 56),
        Pair(29, 46),
        Pair(33, 31),
        Pair(36, 28),
        Pair(39, 32),
        Pair(41, 47),
        Pair(46, 1),
        Pair(51, 31),
        Pair(58, 1),
        Pair(67, 1),
        Pair(78, 1)
    )

    fun calculateJuz(surahId: Int, ayahId: Int): Int {
        for (i in juzStarts.indices.reversed()) {
            val start = juzStarts[i]
            if (surahId > start.first || (surahId == start.first && ayahId >= start.second)) {
                return i + 1
            }
        }
        return 1
    }

    suspend fun getSurahs(): List<Surah> {
        cachedSurahs?.let { return it }
        return surahsMutex.withLock {
            cachedSurahs?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val surahs = ArrayList<Surah>(114)
                val byId = HashMap<Int, Surah>(114)
                val searchIndex = ArrayList<SearchEntry>(114)

                context.assets.open("quran/quran.json").use { inputStream ->
                    JsonReader(BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 16 * 1024)).use { reader ->
                        reader.beginArray()
                        while (reader.hasNext()) {
                            var id = 0
                            var name = ""
                            var transliteration = ""
                            var type = ""
                            var totalVerses = 0
                            var verses: ArrayList<Ayah> = ArrayList()

                            reader.beginObject()
                            while (reader.hasNext()) {
                                when (reader.nextName()) {
                                    "id" -> id = reader.nextInt()
                                    "name" -> name = reader.nextString()
                                    "transliteration" -> transliteration = reader.nextString()
                                    "type" -> type = reader.nextString()
                                    "total_verses" -> totalVerses = reader.nextInt()
                                    "verses" -> {
                                        val parsedVerses = ArrayList<Ayah>(if (totalVerses > 0) totalVerses else 16)
                                        reader.beginArray()
                                        while (reader.hasNext()) {
                                            var vId = 0
                                            var vText = ""
                                            reader.beginObject()
                                            while (reader.hasNext()) {
                                                when (reader.nextName()) {
                                                    "id" -> vId = reader.nextInt()
                                                    "text" -> vText = reader.nextString()
                                                    else -> reader.skipValue()
                                                }
                                            }
                                            reader.endObject()
                                            parsedVerses.add(Ayah(id = vId, text = vText, juz = calculateJuz(id, vId)))
                                        }
                                        reader.endArray()
                                        verses = parsedVerses
                                    }
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()

                            val surah = Surah(
                                id = id,
                                name = name,
                                transliteration = transliteration,
                                type = type,
                                totalVerses = totalVerses,
                                verses = verses
                            )
                            val lowerTrans = transliteration.lowercase()
                            surahs.add(surah)
                            byId[id] = surah
                            searchIndex.add(
                                SearchEntry(
                                    surah = surah,
                                    idString = id.toString(),
                                    lowerTransliteration = lowerTrans,
                                    normalizedTransliteration = lowerTrans.replace("-", "").replace("'", "")
                                )
                            )
                        }
                        reader.endArray()
                    }
                }

                cachedSurahsById = byId
                cachedSearchIndex = searchIndex
                cachedSurahs = surahs
                surahs
            }
        }
    }

    suspend fun getSurahById(surahId: Int): Surah? {
        cachedSurahsById?.let { return it[surahId] }
        getSurahs()
        return cachedSurahsById?.get(surahId)
    }

    fun searchSurahsInMemory(query: String): List<Surah>? {
        val index = cachedSearchIndex ?: return null
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return cachedSurahs ?: index.map { it.surah }

        val numberQuery = trimmed.toIntOrNull()
        if (numberQuery != null) {
            val exact = cachedSurahsById?.get(numberQuery)
            if (exact != null) return listOf(exact)
        }

        val lowerQuery = trimmed.lowercase()
        val normalizedQuery = lowerQuery.replace("-", "").replace("'", "")
        return index.mapNotNull { entry ->
            if (
                entry.idString == trimmed ||
                entry.lowerTransliteration.contains(lowerQuery) ||
                entry.surah.name.contains(trimmed) ||
                entry.normalizedTransliteration.contains(normalizedQuery)
            ) {
                entry.surah
            } else {
                null
            }
        }
    }

    suspend fun searchSurahs(query: String): List<Surah> {
        searchSurahsInMemory(query)?.let { return it }
        getSurahs()
        return searchSurahsInMemory(query) ?: emptyList()
    }

    // Bookmarks
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.getAllBookmarks()

    fun isBookmarked(surahId: Int, ayahId: Int): Flow<Boolean> =
        bookmarkDao.isBookmarked(surahId, ayahId)

    suspend fun toggleBookmark(
        surahId: Int,
        surahNameEnglish: String,
        surahNameArabic: String,
        ayahId: Int,
        ayahText: String,
        readingMode: String = ReadingModes.READING_ARABIC,
        translationText: String? = null
    ): Boolean = bookmarkMutex.withLock {
        val existing = bookmarkDao.getBookmark(surahId, ayahId)
        if (existing != null) {
            bookmarkDao.deleteBookmark(surahId, ayahId)
            false
        } else {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    surahId = surahId,
                    surahNameEnglish = surahNameEnglish,
                    surahNameArabic = surahNameArabic,
                    ayahId = ayahId,
                    ayahText = ayahText,
                    readingMode = readingMode,
                    translationText = translationText
                )
            )
            true
        }
    }

    suspend fun removeBookmarkById(id: Int) = bookmarkDao.deleteBookmarkById(id)

    // Last Read
    val lastRead: Flow<LastReadEntity?> = lastReadDao.getLastRead()
    val lastReadArabic: Flow<LastReadEntity?> = lastReadDao.getLastReadArabic()
    val lastReadTranslation: Flow<LastReadEntity?> = lastReadDao.getLastReadTranslation()

    suspend fun saveLastRead(
        surahId: Int,
        surahNameEnglish: String,
        surahNameArabic: String,
        ayahId: Int,
        readingMode: String = ReadingModes.READING_ARABIC
    ) {
        val entityId = if (readingMode == ReadingModes.READING_WITH_TRANSLATION) 2 else 1
        lastReadDao.saveLastRead(
            LastReadEntity(
                id = entityId,
                surahId = surahId,
                surahNameEnglish = surahNameEnglish,
                surahNameArabic = surahNameArabic,
                ayahId = ayahId,
                timestamp = System.currentTimeMillis(),
                readingMode = readingMode
            )
        )
    }

    suspend fun clearLastRead() = lastReadDao.clearLastRead()

    // Quran with Translation (Muhammad Junagarhi - QuranEnc.com)
    // Stream-parsed once lazily on Dispatchers.IO to avoid blocking cold startup or spiking RAM.
    suspend fun getAllTranslations(): Map<Int, List<TranslationAyah>> {
        cachedTranslations?.let { return it }
        return translationsMutex.withLock {
            cachedTranslations?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val map = HashMap<Int, List<TranslationAyah>>(114)
                context.assets.open("quran/translation_urdu_junagarhi.json").use { inputStream ->
                    JsonReader(BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024)).use { reader ->
                        reader.beginArray()
                        while (reader.hasNext()) {
                            var sid = 0
                            var ayahsList = ArrayList<TranslationAyah>()

                            reader.beginObject()
                            while (reader.hasNext()) {
                                when (reader.nextName()) {
                                    "surah_id" -> sid = reader.nextInt()
                                    "ayahs" -> {
                                        val parsedAyahs = ArrayList<TranslationAyah>()
                                        reader.beginArray()
                                        while (reader.hasNext()) {
                                            var aid = 0
                                            var text = ""
                                            var notes: String? = null
                                            reader.beginObject()
                                            while (reader.hasNext()) {
                                                when (reader.nextName()) {
                                                    "ayah_id" -> aid = reader.nextInt()
                                                    "translation" -> text = reader.nextString()
                                                    "footnotes" -> {
                                                        if (reader.peek() == JsonToken.NULL) {
                                                            reader.nextNull()
                                                            notes = null
                                                        } else {
                                                            notes = reader.nextString()
                                                        }
                                                    }
                                                    else -> reader.skipValue()
                                                }
                                            }
                                            reader.endObject()
                                            parsedAyahs.add(
                                                TranslationAyah(
                                                    surahId = sid,
                                                    ayahId = aid,
                                                    translationText = text,
                                                    footnotes = notes
                                                )
                                            )
                                        }
                                        reader.endArray()
                                        ayahsList = parsedAyahs
                                    }
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()
                            map[sid] = ayahsList
                        }
                        reader.endArray()
                    }
                }
                cachedTranslations = map
                map
            }
        }
    }

    suspend fun getTranslationForSurah(surahId: Int): List<TranslationAyah> {
        val all = getAllTranslations()
        return all[surahId] ?: emptyList()
    }

    suspend fun getSurahWithTranslation(surahId: Int): SurahWithTranslation? {
        cachedSurahsWithTranslation[surahId]?.let { return it }
        return withContext(Dispatchers.IO) {
            cachedSurahsWithTranslation[surahId]?.let { return@withContext it }
            val surah = getSurahById(surahId) ?: return@withContext null
            val translations = getTranslationForSurah(surahId).associateBy { it.ayahId }

            val pairedAyahs = ArrayList<AyahWithTranslation>(surah.verses.size)
            for (verse in surah.verses) {
                val trans = translations[verse.id]
                pairedAyahs.add(
                    AyahWithTranslation(
                        surahId = surah.id,
                        ayahId = verse.id,
                        arabicText = verse.text,
                        translationText = trans?.translationText ?: "",
                        footnotes = trans?.footnotes,
                        juz = verse.juz,
                        displayTranslation = trans?.displayTranslation ?: ""
                    )
                )
            }

            val result = SurahWithTranslation(
                id = surah.id,
                name = surah.name,
                transliteration = surah.transliteration,
                type = surah.type,
                totalVerses = surah.totalVerses,
                ayahs = pairedAyahs
            )
            cachedSurahsWithTranslation[surahId] = result
            result
        }
    }
}
