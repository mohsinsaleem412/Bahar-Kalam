package com.example.ui.screens.translation

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AyahWithTranslation
import com.example.data.model.SurahWithTranslation
import com.example.data.preferences.ArabicFont
import com.example.data.preferences.UrduFont
import com.example.data.preferences.UserPreferences
import com.example.ui.screens.home.QuickJumpDialog
import com.example.ui.theme.QuranFontHelper
import com.example.ui.theme.QuranFontHelper.toUrduDigits
import com.example.ui.theme.isThemeDark
import com.example.viewmodel.QuranViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun QuranTranslationScreen(
    surahId: Int,
    initialAyah: Int,
    viewModel: QuranViewModel,
    userPreferences: UserPreferences,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToSurah: (Int) -> Unit,
    onNavigateToTranslationInfo: () -> Unit,
    onSwitchToArabicReading: (surahId: Int, ayahId: Int) -> Unit,
    onUpdateArabicFontSize: (Int) -> Unit = {},
    onUpdateArabicFont: (ArabicFont) -> Unit = {},
    onUpdateUrduFontSize: (Int) -> Unit = {},
    onUpdateUrduFont: (UrduFont) -> Unit = {}
) {
    val context = LocalContext.current
    val isDark = isThemeDark(userPreferences.theme)
    val translationState by viewModel.translationReaderState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    var showQuickJumpDialog by remember { mutableStateOf(false) }
    var showTextSettingsSheet by remember { mutableStateOf(false) }
    var selectedAyahForSheet by remember { mutableStateOf<AyahWithTranslation?>(null) }
    var hasScrolledToInitialAyah by remember(surahId, initialAyah) { mutableStateOf(false) }

    // Keep Screen On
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

    // Load Surah with Translation
    LaunchedEffect(surahId) {
        viewModel.loadSurahWithTranslation(surahId, initialAyah)
        if (initialAyah <= 1) {
            lazyListState.scrollToItem(0)
        }
    }

    // Auto-scroll to initialAyah once the matching surah data is loaded
    val surah = translationState.surahWithTranslation?.takeIf { it.id == surahId }
    LaunchedEffect(surahId, surah, hasScrolledToInitialAyah, initialAyah) {
        if (surah != null && !hasScrolledToInitialAyah) {
            if (initialAyah > 1) {
                val targetIndex = initialAyah.coerceIn(1, surah.ayahs.size)
                lazyListState.scrollToItem(targetIndex)
            }
            hasScrolledToInitialAyah = true
        }
    }

    // Track Last Read reading position with debounce (avoids writing to SQLite on every scroll index)
    LaunchedEffect(lazyListState, surahId, surah, hasScrolledToInitialAyah) {
        val loadedSurah = surah ?: return@LaunchedEffect
        snapshotFlow { lazyListState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .debounce(400L)
            .collect { firstIndex ->
                if (!hasScrolledToInitialAyah && initialAyah > 1) return@collect
                // firstIndex 0 is the header card; firstIndex >= 1 corresponds to Ayah firstIndex
                val visibleAyahId = firstIndex.coerceIn(1, loadedSurah.ayahs.size)
                viewModel.saveLastReadTranslationAyah(loadedSurah.id, visibleAyahId)
            }
    }

    val bookmarkedKeys = remember(bookmarks) {
        bookmarks.mapTo(HashSet(bookmarks.size)) { it.surahId to it.ayahId }
    }
    val arabicFont = QuranFontHelper.rememberArabicFont()
    val urduFont = QuranFontHelper.rememberUrduFont(userPreferences.urduTranslationFont)
    val arabicTextColor = QuranFontHelper.getTextColor(userPreferences.textColor, isDark)
    val arabicFontSize = userPreferences.fontSizeSp.sp
    val arabicLineHeight = (userPreferences.fontSizeSp * 1.85f).sp
    val urduFontSize = userPreferences.urduTranslationFontSizeSp.sp
    val urduLineHeight = if (userPreferences.urduTranslationFont == UrduFont.NOORI_NASTALEEQ) {
        (userPreferences.urduTranslationFontSizeSp * 2.15f).sp
    } else {
        (userPreferences.urduTranslationFontSizeSp * 1.75f).sp
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = surah?.transliteration ?: "Quran with Translation",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (surah != null) "${surah.name} • ترجمہ مولانا جوناگڑھی" else "قرآن مع ترجمہ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("translation_reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Switch to Arabic-Only Reader
                    IconButton(
                        onClick = {
                            val currentAyah = lazyListState.firstVisibleItemIndex.coerceAtLeast(1)
                            onSwitchToArabicReading(surahId, currentAyah)
                        },
                        modifier = Modifier.testTag("switch_to_arabic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = "Switch to Arabic Only",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Text & Font formatting settings bottom sheet
                    IconButton(
                        onClick = { showTextSettingsSheet = true },
                        modifier = Modifier.testTag("translation_font_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatSize,
                            contentDescription = "Font & Size Settings"
                        )
                    }

                    // Quick Jump
                    IconButton(
                        onClick = { showQuickJumpDialog = true },
                        modifier = Modifier.testTag("translation_quick_jump_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Quick Jump"
                        )
                    }

                    // Translation Info
                    IconButton(
                        onClick = onNavigateToTranslationInfo,
                        modifier = Modifier.testTag("translation_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Translation Info"
                        )
                    }

                    // Settings
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.testTag("translation_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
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
        if (translationState.isLoading || surah == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("translation_loading_indicator")
                )
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .testTag("translation_reader_list"),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // Item 0: Surah Header
                item(key = "header_${surah.id}", contentType = "surah_header") {
                    SurahTranslationHeaderCard(
                        surah = surah,
                        arabicFont = arabicFont,
                        urduFont = urduFont,
                        urduFontSize = urduFontSize,
                        onTranslationInfoClick = onNavigateToTranslationInfo
                    )
                }

                // Ayahs list
                itemsIndexed(
                    items = surah.ayahs,
                    key = { _, item -> "ayah_${surah.id}_${item.ayahId}" },
                    contentType = { _, _ -> "translation_ayah" }
                ) { _, ayah ->
                    val isBookmarked = (surah.id to ayah.ayahId) in bookmarkedKeys

                    AyahTranslationItem(
                        surah = surah,
                        ayah = ayah,
                        isBookmarked = isBookmarked,
                        arabicFont = arabicFont,
                        urduFont = urduFont,
                        arabicTextColor = arabicTextColor,
                        arabicFontSize = arabicFontSize,
                        arabicLineHeight = arabicLineHeight,
                        urduFontSize = urduFontSize,
                        urduLineHeight = urduLineHeight,
                        onAyahClick = {
                            selectedAyahForSheet = ayah
                        },
                        onToggleBookmark = {
                            viewModel.selectTranslationAyah(ayah.ayahId)
                            viewModel.toggleSelectedTranslationAyahBookmark()
                        },
                        onCopyAyah = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val copyText = buildString {
                                append(ayah.arabicText)
                                append(" ﴿")
                                append(ayah.ayahId.toUrduDigits())
                                append("﴾\n\n")
                                append(ayah.displayTranslation)
                                append("\n\n— سورة ${surah.name} (${surah.transliteration} [${surah.id}:${ayah.ayahId}])")
                                append("\nاردو ترجمہ: مولانا محمد جوناگڑھی (QuranEnc.com)")
                            }
                            val clip = ClipData.newPlainText("Quran Ayah with Translation", copyText)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Ayah & translation copied", Toast.LENGTH_SHORT).show()
                        },
                        onShareAyah = {
                            val shareText = buildString {
                                append(ayah.arabicText)
                                append(" ﴿")
                                append(ayah.ayahId.toUrduDigits())
                                append("﴾\n\n")
                                append(ayah.displayTranslation)
                                append("\n\n— سورة ${surah.name} (${surah.transliteration} [${surah.id}:${ayah.ayahId}])")
                                append("\nاردو ترجمہ: مولانا محمد جوناگڑھی (QuranEnc.com)\nQuran Kareem")
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Ayah with Translation"))
                        }
                    )
                }

                // Footer: Navigation to Next / Previous Surahs
                item(key = "footer_${surah.id}") {
                    SurahTranslationNavigationFooter(
                        currentSurahId = surah.id,
                        onNavigateToSurah = onNavigateToSurah
                    )
                }
            }
        }
    }

    // Ayah Action Bottom Sheet
    selectedAyahForSheet?.let { selectedAyah ->
        val surahWithTrans = translationState.surahWithTranslation?.takeIf { it.id == surahId }
        if (surahWithTrans != null) {
            val isBookmarked = (surahWithTrans.id to selectedAyah.ayahId) in bookmarkedKeys
            AyahTranslationActionBottomSheet(
                surah = surahWithTrans,
                ayah = selectedAyah,
                isBookmarked = isBookmarked,
                arabicFont = arabicFont,
                urduFont = urduFont,
                onDismiss = { selectedAyahForSheet = null },
                onToggleBookmark = {
                    viewModel.selectTranslationAyah(selectedAyah.ayahId)
                    viewModel.toggleSelectedTranslationAyahBookmark()
                },
                onMarkLastRead = {
                    viewModel.saveLastReadTranslationAyah(surahWithTrans.id, selectedAyah.ayahId)
                }
            )
        }
    }

    // Text & Font Formatting Settings Sheet
    if (showTextSettingsSheet) {
        TranslationTextSettingsBottomSheet(
            userPreferences = userPreferences,
            onDismiss = { showTextSettingsSheet = false },
            onUpdateArabicFontSize = onUpdateArabicFontSize,
            onUpdateArabicFont = onUpdateArabicFont,
            onUpdateUrduFontSize = onUpdateUrduFontSize,
            onUpdateUrduFont = onUpdateUrduFont
        )
    }

    // Quick Jump Dialog
    if (showQuickJumpDialog) {
        QuickJumpDialog(
            onDismiss = { showQuickJumpDialog = false },
            onJumpToSurah = { targetSurahId ->
                onNavigateToSurah(targetSurahId)
            }
        )
    }
}

@Composable
private fun SurahTranslationHeaderCard(
    surah: SurahWithTranslation,
    arabicFont: FontFamily,
    urduFont: FontFamily,
    urduFontSize: TextUnit,
    onTranslationInfoClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("surah_translation_header_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        )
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
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${surah.transliteration} • Surah ${surah.id}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${if (surah.type.lowercase() == "meccan") "Makki" else "Madani"} • ${surah.totalVerses} Verses",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Translation Tag
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTranslationInfoClick() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Translation Info",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ترجمہ: مولانا محمد جوناگڑھی (QuranEnc.com)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bismillah for Surahs (except Surah 9 and Surah 1)
            if (surah.id != 9 && surah.id != 1) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = QuranFontHelper.BISMILLAH_INDOPAK,
                    fontFamily = arabicFont,
                    fontSize = 24.sp,
                    lineHeight = 44.sp,
                    letterSpacing = 0.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Rtl),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "شروع کرتا ہوں اللہ تعالیٰ کے نام سے جو بڑا مہربان نہایت رحم واﻻ ہے۔",
                        fontFamily = urduFont,
                        fontSize = (urduFontSize.value * 0.9f).sp,
                        lineHeight = (urduFontSize.value * 1.8f).sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AyahTranslationItem(
    surah: SurahWithTranslation,
    ayah: AyahWithTranslation,
    isBookmarked: Boolean,
    arabicFont: androidx.compose.ui.text.font.FontFamily,
    urduFont: androidx.compose.ui.text.font.FontFamily,
    arabicTextColor: androidx.compose.ui.graphics.Color,
    arabicFontSize: androidx.compose.ui.unit.TextUnit,
    arabicLineHeight: androidx.compose.ui.unit.TextUnit,
    urduFontSize: androidx.compose.ui.unit.TextUnit,
    urduLineHeight: androidx.compose.ui.unit.TextUnit,
    onAyahClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopyAyah: () -> Unit,
    onShareAyah: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAyahClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("translation_ayah_item_${ayah.ayahId}")
    ) {
        // Top Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ayah Badge
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${ayah.ayahId}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Quick actions (48dp accessible touch targets)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleBookmark
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onCopyAyah
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Ayah",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onShareAyah
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Ayah",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Arabic Quran Text (RTL)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = "${ayah.arabicText} ﴿${ayah.ayahId.toUrduDigits()}﴾",
                fontFamily = arabicFont,
                fontSize = arabicFontSize,
                lineHeight = arabicLineHeight,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Start,
                color = arabicTextColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Urdu Junagarhi Translation (RTL)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = ayah.displayTranslation,
                fontFamily = urduFont,
                fontSize = urduFontSize,
                lineHeight = urduLineHeight,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    }
}

@Composable
private fun SurahTranslationNavigationFooter(
    currentSurahId: Int,
    onNavigateToSurah: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (currentSurahId > 1) {
            OutlinedButton(
                onClick = { onNavigateToSurah(currentSurahId - 1) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Previous Surah")
            }
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }

        if (currentSurahId < 114) {
            OutlinedButton(
                onClick = { onNavigateToSurah(currentSurahId + 1) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Next Surah")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
