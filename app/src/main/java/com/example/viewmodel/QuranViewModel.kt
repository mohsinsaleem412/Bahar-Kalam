package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookmarkEntity
import com.example.data.local.LastReadEntity
import com.example.data.local.QuranRepository
import com.example.data.local.ReadingModes
import com.example.data.model.Surah
import com.example.data.model.SurahWithTranslation
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val surahs: List<Surah> = emptyList(),
    val filteredSurahs: List<Surah> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val selectedTab: Int = 0 // 0 = Reading (Arabic), 1 = Quran with Translation
)

data class ReaderUiState(
    val surah: Surah? = null,
    val isLoading: Boolean = true,
    val selectedAyahNumber: Int? = null,
    val isSelectedAyahBookmarked: Boolean = false
)

data class TranslationReaderUiState(
    val surahWithTranslation: SurahWithTranslation? = null,
    val isLoading: Boolean = true,
    val selectedAyahNumber: Int? = null,
    val isSelectedAyahBookmarked: Boolean = false
)

class QuranViewModel(
    private val quranRepository: QuranRepository
) : ViewModel() {

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _readerState = MutableStateFlow(ReaderUiState())
    val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

    private val _translationReaderState = MutableStateFlow(TranslationReaderUiState())
    val translationReaderState: StateFlow<TranslationReaderUiState> = _translationReaderState.asStateFlow()

    val lastRead: StateFlow<LastReadEntity?> = quranRepository.lastReadArabic
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val lastReadArabic: StateFlow<LastReadEntity?> = lastRead

    val lastReadTranslation: StateFlow<LastReadEntity?> = quranRepository.lastReadTranslation
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val bookmarks: StateFlow<List<BookmarkEntity>> = quranRepository.bookmarks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var searchJob: Job? = null
    private var loadSurahJob: Job? = null
    private var loadTranslationSurahJob: Job? = null
    private var lastSavedArabicKey: Pair<Int, Int>? = null
    private var lastSavedTranslationKey: Pair<Int, Int>? = null

    init {
        loadAllSurahs()
    }

    fun loadAllSurahs() {
        viewModelScope.launch {
            if (_homeState.value.surahs.isEmpty()) {
                _homeState.value = _homeState.value.copy(isLoading = true)
            }
            val list = quranRepository.getSurahs()
            val query = _homeState.value.searchQuery
            val filtered = if (query.isBlank()) list else (quranRepository.searchSurahsInMemory(query) ?: list)
            _homeState.value = _homeState.value.copy(
                surahs = list,
                filteredSurahs = filtered,
                isLoading = false
            )
        }
    }

    fun setSelectedTab(index: Int) {
        val clamped = index.coerceIn(0, 1)
        if (_homeState.value.selectedTab != clamped) {
            _homeState.value = _homeState.value.copy(selectedTab = clamped)
        }
    }

    fun onSearchQueryChanged(query: String) {
        val inMemory = quranRepository.searchSurahsInMemory(query)
        if (inMemory != null) {
            searchJob?.cancel()
            _homeState.value = _homeState.value.copy(
                searchQuery = query,
                filteredSurahs = inMemory
            )
            return
        }
        _homeState.value = _homeState.value.copy(searchQuery = query)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val results = quranRepository.searchSurahs(query)
            if (_homeState.value.searchQuery == query) {
                _homeState.value = _homeState.value.copy(filteredSurahs = results)
            }
        }
    }

    fun loadSurah(surahId: Int, initialAyah: Int = 1) {
        loadSurahJob?.cancel()
        loadSurahJob = viewModelScope.launch {
            val existing = _readerState.value.surah
            _readerState.value = ReaderUiState(
                surah = if (existing?.id == surahId) existing else null,
                isLoading = existing?.id != surahId
            )
            val surah = quranRepository.getSurahById(surahId)
            _readerState.value = ReaderUiState(
                surah = surah,
                isLoading = false,
                selectedAyahNumber = null,
                isSelectedAyahBookmarked = false
            )
            if (surah != null && surah.verses.isNotEmpty()) {
                val safeAyah = initialAyah.coerceIn(1, surah.verses.size)
                saveLastReadInternal(surah.id, surah.transliteration, surah.name, safeAyah, ReadingModes.READING_ARABIC)
            }
        }
    }

    fun selectAyah(ayahNumber: Int) {
        val currentSurah = _readerState.value.surah ?: return
        val bookmarked = bookmarks.value.any { it.surahId == currentSurah.id && it.ayahId == ayahNumber }
        _readerState.value = _readerState.value.copy(
            selectedAyahNumber = ayahNumber,
            isSelectedAyahBookmarked = bookmarked
        )
    }

    fun dismissAyahSelection() {
        if (_readerState.value.selectedAyahNumber != null) {
            _readerState.value = _readerState.value.copy(selectedAyahNumber = null)
        }
    }

    fun toggleSelectedAyahBookmark() {
        val currentSurah = _readerState.value.surah ?: return
        val ayahNumber = _readerState.value.selectedAyahNumber ?: return
        val ayah = currentSurah.verses.find { it.id == ayahNumber } ?: return

        viewModelScope.launch {
            val isNowBookmarked = quranRepository.toggleBookmark(
                surahId = currentSurah.id,
                surahNameEnglish = currentSurah.transliteration,
                surahNameArabic = currentSurah.name,
                ayahId = ayahNumber,
                ayahText = ayah.text,
                readingMode = ReadingModes.READING_ARABIC
            )
            if (_readerState.value.surah?.id == currentSurah.id && _readerState.value.selectedAyahNumber == ayahNumber) {
                _readerState.value = _readerState.value.copy(
                    isSelectedAyahBookmarked = isNowBookmarked
                )
            }
        }
    }

    fun markSelectedAyahAsLastRead() {
        val currentSurah = _readerState.value.surah ?: return
        val ayahNumber = _readerState.value.selectedAyahNumber ?: return
        viewModelScope.launch {
            saveLastReadInternal(
                currentSurah.id,
                currentSurah.transliteration,
                currentSurah.name,
                ayahNumber.coerceIn(1, currentSurah.verses.size.coerceAtLeast(1)),
                ReadingModes.READING_ARABIC,
                force = true
            )
        }
    }

    fun saveLastReadAyah(surahId: Int, ayahId: Int) {
        val currentSurah = _readerState.value.surah ?: return
        if (currentSurah.id == surahId && ayahId in 1..currentSurah.verses.size) {
            if (lastSavedArabicKey == surahId to ayahId) return
            viewModelScope.launch {
                saveLastReadInternal(
                    currentSurah.id,
                    currentSurah.transliteration,
                    currentSurah.name,
                    ayahId,
                    ReadingModes.READING_ARABIC
                )
            }
        }
    }

    // Translation Reader Functions
    fun loadSurahWithTranslation(surahId: Int, initialAyah: Int = 1) {
        loadTranslationSurahJob?.cancel()
        loadTranslationSurahJob = viewModelScope.launch {
            val existing = _translationReaderState.value.surahWithTranslation
            _translationReaderState.value = TranslationReaderUiState(
                surahWithTranslation = if (existing?.id == surahId) existing else null,
                isLoading = existing?.id != surahId
            )
            val surahWithTrans = quranRepository.getSurahWithTranslation(surahId)
            _translationReaderState.value = TranslationReaderUiState(
                surahWithTranslation = surahWithTrans,
                isLoading = false,
                selectedAyahNumber = null,
                isSelectedAyahBookmarked = false
            )
            if (surahWithTrans != null && surahWithTrans.ayahs.isNotEmpty()) {
                val safeAyah = initialAyah.coerceIn(1, surahWithTrans.ayahs.size)
                saveLastReadInternal(
                    surahWithTrans.id,
                    surahWithTrans.transliteration,
                    surahWithTrans.name,
                    safeAyah,
                    ReadingModes.READING_WITH_TRANSLATION
                )
            }
        }
    }

    fun selectTranslationAyah(ayahNumber: Int) {
        val currentSurah = _translationReaderState.value.surahWithTranslation ?: return
        val bookmarked = bookmarks.value.any { it.surahId == currentSurah.id && it.ayahId == ayahNumber }
        _translationReaderState.value = _translationReaderState.value.copy(
            selectedAyahNumber = ayahNumber,
            isSelectedAyahBookmarked = bookmarked
        )
    }

    fun dismissTranslationAyahSelection() {
        if (_translationReaderState.value.selectedAyahNumber != null) {
            _translationReaderState.value = _translationReaderState.value.copy(selectedAyahNumber = null)
        }
    }

    fun toggleSelectedTranslationAyahBookmark() {
        val currentSurah = _translationReaderState.value.surahWithTranslation ?: return
        val ayahNumber = _translationReaderState.value.selectedAyahNumber ?: return
        val ayah = currentSurah.ayahs.find { it.ayahId == ayahNumber } ?: return

        viewModelScope.launch {
            val isNowBookmarked = quranRepository.toggleBookmark(
                surahId = currentSurah.id,
                surahNameEnglish = currentSurah.transliteration,
                surahNameArabic = currentSurah.name,
                ayahId = ayahNumber,
                ayahText = ayah.arabicText,
                readingMode = ReadingModes.READING_WITH_TRANSLATION,
                translationText = ayah.displayTranslation
            )
            if (_translationReaderState.value.surahWithTranslation?.id == currentSurah.id &&
                _translationReaderState.value.selectedAyahNumber == ayahNumber
            ) {
                _translationReaderState.value = _translationReaderState.value.copy(
                    isSelectedAyahBookmarked = isNowBookmarked
                )
            }
        }
    }

    fun markSelectedTranslationAyahAsLastRead() {
        val currentSurah = _translationReaderState.value.surahWithTranslation ?: return
        val ayahNumber = _translationReaderState.value.selectedAyahNumber ?: return
        viewModelScope.launch {
            saveLastReadInternal(
                currentSurah.id,
                currentSurah.transliteration,
                currentSurah.name,
                ayahNumber.coerceIn(1, currentSurah.ayahs.size.coerceAtLeast(1)),
                ReadingModes.READING_WITH_TRANSLATION,
                force = true
            )
        }
    }

    fun saveLastReadTranslationAyah(surahId: Int, ayahId: Int) {
        val currentSurah = _translationReaderState.value.surahWithTranslation ?: return
        if (currentSurah.id == surahId && ayahId in 1..currentSurah.ayahs.size) {
            if (lastSavedTranslationKey == surahId to ayahId) return
            viewModelScope.launch {
                saveLastReadInternal(
                    currentSurah.id,
                    currentSurah.transliteration,
                    currentSurah.name,
                    ayahId,
                    ReadingModes.READING_WITH_TRANSLATION
                )
            }
        }
    }

    private suspend fun saveLastReadInternal(
        surahId: Int,
        surahNameEnglish: String,
        surahNameArabic: String,
        ayahId: Int,
        readingMode: String,
        force: Boolean = false
    ) {
        val key = surahId to ayahId
        if (readingMode == ReadingModes.READING_WITH_TRANSLATION) {
            if (!force && lastSavedTranslationKey == key) return
            lastSavedTranslationKey = key
        } else {
            if (!force && lastSavedArabicKey == key) return
            lastSavedArabicKey = key
        }
        quranRepository.saveLastRead(
            surahId = surahId,
            surahNameEnglish = surahNameEnglish,
            surahNameArabic = surahNameArabic,
            ayahId = ayahId,
            readingMode = readingMode
        )
    }

    fun removeBookmark(bookmarkId: Int) {
        viewModelScope.launch {
            quranRepository.removeBookmarkById(bookmarkId)
        }
    }

    class Factory(private val repository: QuranRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuranViewModel(repository) as T
        }
    }
}
