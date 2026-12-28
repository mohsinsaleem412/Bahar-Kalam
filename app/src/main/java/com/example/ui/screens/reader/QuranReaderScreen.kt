package com.example.ui.screens.reader

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.UserPreferences
import com.example.ui.components.QuranContinuousTextChunk
import com.example.ui.components.QuranContinuousTextHelper
import com.example.ui.theme.QuranFontHelper
import com.example.ui.theme.isThemeDark
import com.example.viewmodel.QuranViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun QuranReaderScreen(
    surahId: Int,
    initialAyah: Int,
    viewModel: QuranViewModel,
    userPreferences: UserPreferences,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToSurah: (Int) -> Unit
) {
    val context = LocalContext.current
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    var hasScrolledToInitialAyah by remember(surahId, initialAyah) { mutableStateOf(false) }
    var currentVisibleAyah by remember(surahId, initialAyah) { mutableIntStateOf(initialAyah.coerceAtLeast(1)) }

    // Handle Keep Screen On preference
    DisposableEffect(userPreferences.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (userPreferences.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(surahId) {
        viewModel.loadSurah(surahId, initialAyah)
        if (initialAyah <= 1) {
            lazyListState.scrollToItem(0)
        }
    }

    val surah = readerState.surah?.takeIf { it.id == surahId }
    val showBismillah = surah != null && surah.id != 1 && surah.id != 9
    val headerItemCount = if (showBismillah) 2 else 1

    val ayahChunks = remember(surah) {
        surah?.verses?.chunked(QuranContinuousTextHelper.DEFAULT_CHUNK_SIZE).orEmpty()
    }

    // Jump directly to the chunk containing initialAyah once the matching surah loads
    LaunchedEffect(surahId, surah, ayahChunks, hasScrolledToInitialAyah, initialAyah) {
        if (!hasScrolledToInitialAyah && surah != null && ayahChunks.isNotEmpty()) {
            val safeAyah = initialAyah.coerceIn(1, surah.verses.size)
            currentVisibleAyah = safeAyah
            if (safeAyah > 1) {
                val targetChunkIdx = ayahChunks.indexOfFirst { chunk ->
                    chunk.any { it.id == safeAyah }
                }.coerceAtLeast(0)
                lazyListState.scrollToItem(headerItemCount + targetChunkIdx)
                viewModel.selectAyah(safeAyah)
            }
            hasScrolledToInitialAyah = true
        }
    }

    // Debounced Last Read tracking based on visible chunk index (avoids SQLite writes on every scroll pixel)
    LaunchedEffect(lazyListState, surahId, surah, ayahChunks, hasScrolledToInitialAyah) {
        val loadedSurah = surah ?: return@LaunchedEffect
        if (ayahChunks.isEmpty()) return@LaunchedEffect
        snapshotFlow { lazyListState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .debounce(400L)
            .collect { firstIndex ->
                if (!hasScrolledToInitialAyah && initialAyah > 1) return@collect
                val chunkIdx = (firstIndex - headerItemCount).coerceIn(0, ayahChunks.lastIndex)
                val visibleAyahId = ayahChunks[chunkIdx].firstOrNull()?.id ?: 1
                currentVisibleAyah = visibleAyahId
                viewModel.saveLastReadAyah(loadedSurah.id, visibleAyahId)
            }
    }

    // Persist Last Read upon exiting the reader
    DisposableEffect(surahId) {
        onDispose {
            val lastAyah = currentVisibleAyah
            if (lastAyah > 0) {
                viewModel.saveLastReadAyah(surahId, lastAyah)
            }
        }
    }

    val arabicFont = QuranFontHelper.rememberArabicFont()
    val isDark = isThemeDark(userPreferences.theme)
    val textColor = QuranFontHelper.getTextColor(userPreferences.textColor, isDark)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (surah != null) {
                        Column {
                            Text(
                                text = surah.transliteration,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${surah.name} • Surah ${surah.id} of 114",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = "Quran Kareem",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.testTag("reader_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Reading Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        if (readerState.isLoading || surah == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("reader_loading_indicator")
                )
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .testTag("reader_lazy_list"),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // 1. Decorative Surah Header Card
                item(key = "header_${surah.id}", contentType = "surah_header") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("surah_header_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = surah.name,
                                fontFamily = arabicFont,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = surah.transliteration,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${surah.formattedType} • ${surah.totalVerses} Verses",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                )
                                if (surah.verses.isNotEmpty()) {
                                    Text(
                                        text = " • Juz ${surah.verses.first().juz}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Bismillah Header (Except Surah 1 and Surah 9 At-Tawbah)
                if (showBismillah) {
                    item(key = "bismillah_${surah.id}", contentType = "bismillah") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = QuranFontHelper.BISMILLAH_INDOPAK,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = arabicFont,
                                    fontSize = 24.sp,
                                    lineHeight = 44.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    textDirection = TextDirection.Rtl
                                ),
                                modifier = Modifier.testTag("bismillah_header")
                            )
                        }
                    }
                }

                // 3. CONTINUOUS MUSHAF TEXT (seamlessly chunked for fast opening & 60fps scrolling)
                itemsIndexed(
                    items = ayahChunks,
                    key = { index, _ -> "chunk_${surah.id}_$index" },
                    contentType = { _, _ -> "mushaf_chunk" }
                ) { index, chunkVerses ->
                    val isFirst = index == 0
                    val isLast = index == ayahChunks.lastIndex
                    val selectedInThisChunk = readerState.selectedAyahNumber?.takeIf { sel ->
                        chunkVerses.any { it.id == sel }
                    }
                    val shape = RoundedCornerShape(
                        topStart = if (isFirst) 16.dp else 0.dp,
                        topEnd = if (isFirst) 16.dp else 0.dp,
                        bottomStart = if (isLast) 16.dp else 0.dp,
                        bottomEnd = if (isLast) 16.dp else 0.dp
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = if (isFirst) 8.dp else 0.dp,
                                bottom = if (isLast) 8.dp else 0.dp
                            ),
                        shape = shape,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        QuranContinuousTextChunk(
                            verses = chunkVerses,
                            selectedAyahNumber = selectedInThisChunk,
                            fontFamily = arabicFont,
                            fontSizeSp = userPreferences.fontSizeSp,
                            textColor = textColor,
                            onAyahClick = { ayahNumber ->
                                viewModel.selectAyah(ayahNumber)
                            },
                            testTagValue = if (isFirst) "continuous_quran_text" else "continuous_quran_text_chunk_$index",
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = if (isFirst) 20.dp else 4.dp,
                                bottom = if (isLast) 20.dp else 4.dp
                            )
                        )
                    }
                }

                // 4. Bottom Previous / Next Surah Navigation Buttons
                item(key = "nav_footer_${surah.id}", contentType = "nav_footer") {
                    Column {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (surah.id > 1) {
                                OutlinedButton(
                                    onClick = { onNavigateToSurah(surah.id - 1) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("prev_surah_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Surah")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Previous Surah")
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            if (surah.id < 114) {
                                OutlinedButton(
                                    onClick = { onNavigateToSurah(surah.id + 1) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("next_surah_button")
                                ) {
                                    Text("Next Surah")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Surah")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ayah Action Bottom Sheet when an Ayah is tapped
        val selectedAyahNumber = readerState.selectedAyahNumber
        if (surah != null && selectedAyahNumber != null) {
            val selectedAyah = surah.verses.find { it.id == selectedAyahNumber }
            if (selectedAyah != null) {
                AyahActionBottomSheet(
                    surah = surah,
                    ayah = selectedAyah,
                    isBookmarked = readerState.isSelectedAyahBookmarked,
                    arabicFont = arabicFont,
                    onDismiss = { viewModel.dismissAyahSelection() },
                    onToggleBookmark = { viewModel.toggleSelectedAyahBookmark() },
                    onMarkLastRead = { viewModel.markSelectedAyahAsLastRead() }
                )
            }
        }
    }
}
