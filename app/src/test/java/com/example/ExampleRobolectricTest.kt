package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Quran Kareem", appName)
  }

  @Test
  fun `verify arabic font enum only contains PDMS Saleem and loads typeface`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fonts = com.example.data.preferences.ArabicFont.entries
    assertEquals("Only PDMS Saleem must be available as Arabic mushaf font", 1, fonts.size)
    val pdms = fonts.single()
    assertEquals(com.example.data.preferences.ArabicFont.PDMS_SALEEM, pdms)
    assertEquals("PDMS Saleem", pdms.displayName)
    assertEquals("fonts/pdms_saleem.ttf", pdms.assetPath)

    // Verify QuranFontHelper loads the font from assets without error
    val pdmsFamily = com.example.ui.theme.QuranFontHelper.getFontFamily(context, com.example.data.preferences.ArabicFont.PDMS_SALEEM)
    org.junit.Assert.assertNotNull(pdmsFamily)
  }

  @Test
  fun `verify ayah markers use Urdu digits`() {
    assertEquals(" ﴿۱﴾ ", com.example.ui.theme.QuranFontHelper.formatAyahMarker(1))
    assertEquals(" ﴿۲﴾ ", com.example.ui.theme.QuranFontHelper.formatAyahMarker(2))
    assertEquals(" ﴿۳﴾ ", com.example.ui.theme.QuranFontHelper.formatAyahMarker(3))
    assertEquals(" ﴿۱۲۳﴾ ", com.example.ui.theme.QuranFontHelper.formatAyahMarker(123))
    assertEquals(" ﴿۲۸۶﴾ ", com.example.ui.theme.QuranFontHelper.formatAyahMarker(286))
  }

  @Test
  fun `verify translation dataset loads and pairs correctly`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    // Verify Surahs count
    val surahs = repo.getSurahs()
    assertEquals(114, surahs.size)

    // Verify Surah 1 with translation
    val surah1 = repo.getSurahWithTranslation(1)
    org.junit.Assert.assertNotNull(surah1)
    assertEquals(7, surah1?.ayahs?.size)
    assertEquals("الفاتحة", surah1?.name)
    org.junit.Assert.assertTrue(surah1?.ayahs?.first()?.translationText?.isNotEmpty() == true)

    // Verify Surah 114 with translation
    val surah114 = repo.getSurahWithTranslation(114)
    org.junit.Assert.assertNotNull(surah114)
    assertEquals(6, surah114?.ayahs?.size)
    assertEquals("الناس", surah114?.name)
    org.junit.Assert.assertTrue(surah114?.ayahs?.first()?.translationText?.isNotEmpty() == true)
  }

  @Test
  fun `verify footnotes and footnote markers are hidden from UI display translation`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    // Surah Al-Fatihah (Surah 1)
    val surah1 = repo.getSurahWithTranslation(1)!!
    for (ayah in surah1.ayahs) {
      org.junit.Assert.assertFalse(
        "Display translation must not contain footnote markers like [1], [2]",
        ayah.displayTranslation.contains(Regex("""\[\d+\]"""))
      )
      // Original source structure preserves footnotes field without modification
      if (ayah.footnotes != null) {
        org.junit.Assert.assertFalse(
          "Display translation must not contain the Hawashi/footnote text",
          ayah.displayTranslation.contains("محذوف ہے")
        )
      }
    }

    // Surah Al-Baqarah (Surah 2)
    val surah2 = repo.getSurahWithTranslation(2)!!
    assertEquals(286, surah2.ayahs.size)
    for (ayah in surah2.ayahs) {
      org.junit.Assert.assertFalse(
        "Ayah ${ayah.ayahId} in Surah 2 must not have footnote markers in display translation",
        ayah.displayTranslation.contains(Regex("""\[\d+\]"""))
      )
    }

    // Verify Surah 2:1 is "الم" exactly
    assertEquals("الم", surah2.ayahs[0].displayTranslation)
    // Verify Surah 1:1 is clean
    assertEquals(
      "شروع کرتا ہوں اللہ تعالیٰ کے نام سے جو بڑا مہربان نہایت رحم واﻻ ہے۔",
      surah1.ayahs[0].displayTranslation
    )

    // Verify Surah Al-Kahf (18)
    val surah18 = repo.getSurahWithTranslation(18)!!
    assertEquals(110, surah18.ayahs.size)
    for (ayah in surah18.ayahs) {
      org.junit.Assert.assertFalse(ayah.displayTranslation.contains(Regex("""\[\d+\]""")))
    }

    // Verify Surah Ya-Sin (36)
    val surah36 = repo.getSurahWithTranslation(36)!!
    assertEquals(83, surah36.ayahs.size)
    for (ayah in surah36.ayahs) {
      org.junit.Assert.assertFalse(ayah.displayTranslation.contains(Regex("""\[\d+\]""")))
    }

    // Verify Surah Al-Ikhlas (112)
    val surah112 = repo.getSurahWithTranslation(112)!!
    assertEquals(4, surah112.ayahs.size)
    for (ayah in surah112.ayahs) {
      org.junit.Assert.assertFalse(ayah.displayTranslation.contains(Regex("""\[\d+\]""")))
    }

    // Verify Surah Al-Falaq (113)
    val surah113 = repo.getSurahWithTranslation(113)!!
    assertEquals(5, surah113.ayahs.size)
    for (ayah in surah113.ayahs) {
      org.junit.Assert.assertFalse(ayah.displayTranslation.contains(Regex("""\[\d+\]""")))
    }

    // Verify Surah An-Nas (114)
    val surahAnNas = repo.getSurahWithTranslation(114)!!
    assertEquals(6, surahAnNas.ayahs.size)
    for (ayah in surahAnNas.ayahs) {
      org.junit.Assert.assertFalse(ayah.displayTranslation.contains(Regex("""\[\d+\]""")))
    }
  }

  @Test
  fun `verify UrduFont enum and assets`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val fonts = com.example.data.preferences.UrduFont.entries
    assertEquals(3, fonts.size)

    val noori = fonts.find { it == com.example.data.preferences.UrduFont.NOORI_NASTALEEQ }
    org.junit.Assert.assertNotNull(noori)
    assertEquals("Noori Nastaliq", noori?.displayName)
    assertEquals("fonts/noori_nastaleeq.ttf", noori?.assetPath)

    val lateef = fonts.find { it == com.example.data.preferences.UrduFont.LATEEF }
    org.junit.Assert.assertNotNull(lateef)
    assertEquals("Lateef", lateef?.displayName)

    val harmattan = fonts.find { it == com.example.data.preferences.UrduFont.HARMATTAN }
    org.junit.Assert.assertNotNull(harmattan)
    assertEquals("Harmattan", harmattan?.displayName)

    // Verify QuranFontHelper loads Urdu fonts smoothly
    val nooriFamily = com.example.ui.theme.QuranFontHelper.getUrduFontFamily(context, com.example.data.preferences.UrduFont.NOORI_NASTALEEQ)
    org.junit.Assert.assertNotNull(nooriFamily)

    val lateefFamily = com.example.ui.theme.QuranFontHelper.getUrduFontFamily(context, com.example.data.preferences.UrduFont.LATEEF)
    org.junit.Assert.assertNotNull(lateefFamily)

    val harmattanFamily = com.example.ui.theme.QuranFontHelper.getUrduFontFamily(context, com.example.data.preferences.UrduFont.HARMATTAN)
    org.junit.Assert.assertNotNull(harmattanFamily)
  }

  @Test
  fun `verify independent Arabic and Urdu font size preferences`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.preferences.UserPreferencesRepository(context)

    // Initial defaults
    var prefs = repo.userPreferencesFlow.first()
    assertEquals(28, prefs.fontSizeSp)
    assertEquals(18, prefs.urduTranslationFontSizeSp)
    assertEquals(com.example.data.preferences.UrduFont.NOORI_NASTALEEQ, prefs.urduTranslationFont)

    // Update Arabic font size to 36sp
    repo.setFontSize(36)
    prefs = repo.userPreferencesFlow.first()
    assertEquals("Arabic font size must change to 36", 36, prefs.fontSizeSp)
    assertEquals("Urdu font size must remain untouched at 18", 18, prefs.urduTranslationFontSizeSp)

    // Update Urdu font size to 24sp
    repo.setUrduTranslationFontSize(24)
    prefs = repo.userPreferencesFlow.first()
    assertEquals("Arabic font size must still be 36", 36, prefs.fontSizeSp)
    assertEquals("Urdu font size must change to 24", 24, prefs.urduTranslationFontSizeSp)

    val initialArabicFont = prefs.font
    // Update Urdu font to Lateef
    repo.setUrduTranslationFont(com.example.data.preferences.UrduFont.LATEEF)
    prefs = repo.userPreferencesFlow.first()
    assertEquals(com.example.data.preferences.UrduFont.LATEEF, prefs.urduTranslationFont)
    assertEquals("Arabic font must not change", initialArabicFont, prefs.font)
  }

  @Test
  fun `verify PDMS Saleem is enforced as the only Arabic font`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.preferences.UserPreferencesRepository(context)

    val defaultPrefs = com.example.data.preferences.UserPreferences()
    assertEquals("Default Arabic font must be PDMS Saleem", com.example.data.preferences.ArabicFont.PDMS_SALEEM, defaultPrefs.font)

    repo.setFont(com.example.data.preferences.ArabicFont.PDMS_SALEEM)
    val prefs = repo.userPreferencesFlow.first()
    assertEquals(com.example.data.preferences.ArabicFont.PDMS_SALEEM, prefs.font)
  }

  @Test
  fun `verify PDMS Saleem selection persists and preserves independent Urdu settings`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.preferences.UserPreferencesRepository(context)

    val initialUrduFont = repo.userPreferencesFlow.first().urduTranslationFont
    val initialUrduFontSize = repo.userPreferencesFlow.first().urduTranslationFontSizeSp

    // Set font to PDMS Saleem
    repo.setFont(com.example.data.preferences.ArabicFont.PDMS_SALEEM)
    val prefs = repo.userPreferencesFlow.first()
    assertEquals(com.example.data.preferences.ArabicFont.PDMS_SALEEM, prefs.font)

    // Verify Urdu font and size are not affected
    assertEquals(initialUrduFont, prefs.urduTranslationFont)
    assertEquals(initialUrduFontSize, prefs.urduTranslationFontSizeSp)
  }

  @Test
  fun `verify IndoPak Quran text dataset integrity and test surahs`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    // 1. Total Surahs & Ayahs
    val surahs = repo.getSurahs()
    assertEquals("Exactly 114 Surahs must be present", 114, surahs.size)
    var totalAyahs = 0
    for (surah in surahs) {
      val fullSurah = repo.getSurahById(surah.id)
      org.junit.Assert.assertNotNull(fullSurah)
      assertEquals("Surah ${surah.id} verse count must match total_verses", surah.totalVerses, fullSurah?.verses?.size)
      totalAyahs += fullSurah?.verses?.size ?: 0
      // Check every ayah is non-empty
      for (verse in fullSurah?.verses.orEmpty()) {
        org.junit.Assert.assertTrue("Verse text must not be empty", verse.text.isNotBlank())
      }
    }
    assertEquals("Exactly 6236 Ayahs must be present", 6236, totalAyahs)

    // 2. Specific test Surahs required by prompt:
    // Al-Fatihah (1), Al-Baqarah (2), Al-Kahf (18), Ya-Sin (36), Al-Ikhlas (112), Al-Falaq (113), An-Nas (114)
    val fatihah = repo.getSurahById(1)!!
    assertEquals(7, fatihah.verses.size)
    assertEquals(
      "BISMILLAH_INDOPAK must exactly match quran.json ayah 1:1",
      fatihah.verses[0].text,
      com.example.ui.theme.QuranFontHelper.BISMILLAH_INDOPAK
    )
    assertEquals(
      "AL_FATIHAH_AYAH_2_INDOPAK must exactly match quran.json ayah 1:2",
      fatihah.verses[1].text,
      com.example.ui.theme.QuranFontHelper.AL_FATIHAH_AYAH_2_INDOPAK
    )

    val baqarah = repo.getSurahById(2)!!
    assertEquals(286, baqarah.verses.size)
    org.junit.Assert.assertTrue("Al-Baqarah Ayah 1 IndoPak text", baqarah.verses[0].text.contains("الٓمّٓ"))

    val kahf = repo.getSurahById(18)!!
    assertEquals(110, kahf.verses.size)
    org.junit.Assert.assertTrue("Al-Kahf Ayah 1 IndoPak text", kahf.verses[0].text.contains("لِلّٰهِ"))

    val yasin = repo.getSurahById(36)!!
    assertEquals(83, yasin.verses.size)
    org.junit.Assert.assertTrue("Ya-Sin Ayah 1 IndoPak text", yasin.verses[0].text.contains("يٰسٓ"))

    val ikhlas = repo.getSurahById(112)!!
    assertEquals(4, ikhlas.verses.size)
    org.junit.Assert.assertTrue("Al-Ikhlas Ayah 1 IndoPak text", ikhlas.verses[0].text.contains("اللّٰهُ اَحَدٌ"))

    val falaq = repo.getSurahById(113)!!
    assertEquals(5, falaq.verses.size)
    org.junit.Assert.assertTrue("Al-Falaq Ayah 1 IndoPak text", falaq.verses[0].text.contains("الۡفَلَقِ"))

    val nas = repo.getSurahById(114)!!
    assertEquals(6, nas.verses.size)
    org.junit.Assert.assertTrue("An-Nas Ayah 1 IndoPak text", nas.verses[0].text.contains("النَّاسِ"))

    // First Ayah (1:1), Middle Ayah (approx 3118), Final Ayah (114:6)
    val firstAyah = fatihah.verses[0].text
    org.junit.Assert.assertTrue(firstAyah.isNotBlank())
    val lastAyah = nas.verses[5].text
    org.junit.Assert.assertTrue(lastAyah.contains("مِنَ الۡجِنَّةِ وَالنَّاسِ"))
  }

  @Test
  fun `verify exactly four themes are configured and functional`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.preferences.UserPreferencesRepository(context)

    // Check AppTheme enum entries
    val themes = com.example.data.preferences.AppTheme.entries
    assertEquals("There must be exactly 4 themes", 4, themes.size)
    org.junit.Assert.assertTrue(themes.contains(com.example.data.preferences.AppTheme.DEFAULT))
    org.junit.Assert.assertTrue(themes.contains(com.example.data.preferences.AppTheme.DARK_BLUE))
    org.junit.Assert.assertTrue(themes.contains(com.example.data.preferences.AppTheme.EMERALD_DARK))
    org.junit.Assert.assertTrue(themes.contains(com.example.data.preferences.AppTheme.BLUE))

    // Verify ColorSchemes load for all 4 themes
    themes.forEach { theme ->
      val scheme = com.example.ui.theme.getAppColorScheme(theme)
      org.junit.Assert.assertNotNull(scheme)
    }

    // Verify isThemeDark
    org.junit.Assert.assertFalse(com.example.ui.theme.isThemeDark(com.example.data.preferences.AppTheme.DEFAULT))
    org.junit.Assert.assertTrue(com.example.ui.theme.isThemeDark(com.example.data.preferences.AppTheme.DARK_BLUE))
    org.junit.Assert.assertTrue(com.example.ui.theme.isThemeDark(com.example.data.preferences.AppTheme.EMERALD_DARK))
    org.junit.Assert.assertFalse(com.example.ui.theme.isThemeDark(com.example.data.preferences.AppTheme.BLUE))

    // Test setting and persisting each theme
    repo.setTheme(com.example.data.preferences.AppTheme.DARK_BLUE)
    var prefs = repo.userPreferencesFlow.first()
    assertEquals(com.example.data.preferences.AppTheme.DARK_BLUE, prefs.theme)

    repo.setTheme(com.example.data.preferences.AppTheme.EMERALD_DARK)
    prefs = repo.userPreferencesFlow.first()
    assertEquals(com.example.data.preferences.AppTheme.EMERALD_DARK, prefs.theme)

    repo.setTheme(com.example.data.preferences.AppTheme.BLUE)
    prefs = repo.userPreferencesFlow.first()
    assertEquals(com.example.data.preferences.AppTheme.BLUE, prefs.theme)

    repo.setTheme(com.example.data.preferences.AppTheme.DEFAULT)
    prefs = repo.userPreferencesFlow.first()
    assertEquals(com.example.data.preferences.AppTheme.DEFAULT, prefs.theme)
  }

  @Test
  fun `verify theme color palettes follow exact base and accent specifications without gold`() {
    // 1. DEFAULT: Base Maroon / Red, Accent Light Blue / Soft Blue
    val defaultScheme = com.example.ui.theme.getAppColorScheme(com.example.data.preferences.AppTheme.DEFAULT)
    assertEquals(com.example.ui.theme.DefaultPrimary, defaultScheme.primary)
    assertEquals(com.example.ui.theme.DefaultSecondary, defaultScheme.secondary)
    assertEquals(com.example.ui.theme.DefaultTertiary, defaultScheme.tertiary)
    // Verify no gold: secondary and tertiary blue tones have higher blue than red
    org.junit.Assert.assertTrue("Default secondary must be soft blue", defaultScheme.secondary.blue > defaultScheme.secondary.red)
    org.junit.Assert.assertTrue("Default tertiary must be light blue", defaultScheme.tertiary.blue > defaultScheme.tertiary.red)

    // 2. DARK BLUE: Base Deep Navy, Accent Light Blue / Soft Cyan
    val darkBlueScheme = com.example.ui.theme.getAppColorScheme(com.example.data.preferences.AppTheme.DARK_BLUE)
    assertEquals(com.example.ui.theme.DarkBluePrimary, darkBlueScheme.primary)
    assertEquals(com.example.ui.theme.DarkBlueSecondary, darkBlueScheme.secondary)
    assertEquals(com.example.ui.theme.DarkBlueTertiary, darkBlueScheme.tertiary)
    org.junit.Assert.assertTrue("Dark Blue secondary must be cyan/blue", darkBlueScheme.secondary.blue > 0.8f)

    // 3. EMERALD DARK: Base Deep Forest, Accent Soft Emerald / Mint (no gold)
    val emeraldScheme = com.example.ui.theme.getAppColorScheme(com.example.data.preferences.AppTheme.EMERALD_DARK)
    assertEquals(com.example.ui.theme.EmeraldDarkPrimary, emeraldScheme.primary)
    assertEquals(com.example.ui.theme.EmeraldDarkSecondary, emeraldScheme.secondary)
    assertEquals(com.example.ui.theme.EmeraldDarkTertiary, emeraldScheme.tertiary)
    org.junit.Assert.assertTrue("Emerald Dark secondary must be mint/emerald", emeraldScheme.secondary.green > emeraldScheme.secondary.red)
    org.junit.Assert.assertTrue("Emerald Dark tertiary must be aquamarine/mint", emeraldScheme.tertiary.green > emeraldScheme.tertiary.red)

    // 4. BLUE: Base Sapphire Blue, Accent Light Blue / Azure (no gold)
    val blueScheme = com.example.ui.theme.getAppColorScheme(com.example.data.preferences.AppTheme.BLUE)
    assertEquals(com.example.ui.theme.BluePrimary, blueScheme.primary)
    assertEquals(com.example.ui.theme.BlueSecondary, blueScheme.secondary)
    assertEquals(com.example.ui.theme.BlueTertiary, blueScheme.tertiary)
    org.junit.Assert.assertTrue("Blue secondary must be azure/light blue", blueScheme.secondary.blue > blueScheme.secondary.red)
    org.junit.Assert.assertTrue("Blue tertiary must be azure/light blue", blueScheme.tertiary.blue > blueScheme.tertiary.red)

    // Verify all 4 themes have readable text contrast
    listOf(defaultScheme, darkBlueScheme, emeraldScheme, blueScheme).forEach { scheme ->
      org.junit.Assert.assertNotEquals(scheme.background, scheme.onBackground)
      org.junit.Assert.assertNotEquals(scheme.surface, scheme.onSurface)
      org.junit.Assert.assertNotEquals(scheme.primary, scheme.onPrimary)
    }
  }

  @Test
  fun `verify Last Read stores Surah and Ayah accurately for both Arabic and Translation modes`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    // Save Arabic Last Read at Surah 2, Ayah 142
    repo.saveLastRead(
      surahId = 2,
      surahNameEnglish = "Al-Baqarah",
      surahNameArabic = "البقرة",
      ayahId = 142,
      readingMode = com.example.data.local.ReadingModes.READING_ARABIC
    )
    val arabicLastRead = repo.lastReadArabic.first()
    org.junit.Assert.assertNotNull(arabicLastRead)
    assertEquals(2, arabicLastRead?.surahId)
    assertEquals(142, arabicLastRead?.ayahId)
    assertEquals(com.example.data.local.ReadingModes.READING_ARABIC, arabicLastRead?.readingMode)

    // Save Translation Last Read at Surah 18, Ayah 27
    repo.saveLastRead(
      surahId = 18,
      surahNameEnglish = "Al-Kahf",
      surahNameArabic = "الكهف",
      ayahId = 27,
      readingMode = com.example.data.local.ReadingModes.READING_WITH_TRANSLATION
    )
    val transLastRead = repo.lastReadTranslation.first()
    org.junit.Assert.assertNotNull(transLastRead)
    assertEquals(18, transLastRead?.surahId)
    assertEquals(27, transLastRead?.ayahId)
    assertEquals(com.example.data.local.ReadingModes.READING_WITH_TRANSLATION, transLastRead?.readingMode)

    // Verify updating position
    repo.saveLastRead(
      surahId = 18,
      surahNameEnglish = "Al-Kahf",
      surahNameArabic = "الكهف",
      ayahId = 50,
      readingMode = com.example.data.local.ReadingModes.READING_WITH_TRANSLATION
    )
    val updatedTrans = repo.lastReadTranslation.first()
    org.junit.Assert.assertNotNull(updatedTrans)
    assertEquals(18, updatedTrans?.surahId)
    assertEquals(50, updatedTrans?.ayahId)

    // Ensure Arabic was untouched
    val untouchedArabic = repo.lastReadArabic.first()
    assertEquals(2, untouchedArabic?.surahId)
    assertEquals(142, untouchedArabic?.ayahId)
  }

  @Test
  fun `verify Last Read card uses high contrast foreground on primary across all four themes`() {
    val themes = listOf(
      com.example.data.preferences.AppTheme.DEFAULT,
      com.example.data.preferences.AppTheme.DARK_BLUE,
      com.example.data.preferences.AppTheme.EMERALD_DARK,
      com.example.data.preferences.AppTheme.BLUE
    )

    for (theme in themes) {
      val scheme = com.example.ui.theme.getAppColorScheme(theme)
      val bg = scheme.primary
      val fg = scheme.onPrimary

      // Verify foreground is clearly different and high contrast from card background
      org.junit.Assert.assertNotEquals(
        "Card background and foreground text must never be the same color for theme $theme",
        bg,
        fg
      )

      // Measure luminance or contrast ratio difference
      val bgLuminance = 0.2126f * bg.red + 0.7152f * bg.green + 0.0722f * bg.blue
      val fgLuminance = 0.2126f * fg.red + 0.7152f * fg.green + 0.0722f * fg.blue
      val contrastDelta = kotlin.math.abs(bgLuminance - fgLuminance)

      org.junit.Assert.assertTrue(
        "Contrast delta between Last Read card background and text must be high (>0.4) for theme $theme, was $contrastDelta",
        contrastDelta > 0.4f
      )

      // Specifically check each theme's expected colors
      when (theme) {
        com.example.data.preferences.AppTheme.DEFAULT -> {
          // Maroon background: text must be pure white (not blue)
          assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFFFF), fg)
        }
        com.example.data.preferences.AppTheme.DARK_BLUE -> {
          // Light blue primary: text is dark navy onPrimary (not hardcoded blue)
          assertEquals(androidx.compose.ui.graphics.Color(0xFF052B44), fg)
        }
        com.example.data.preferences.AppTheme.EMERALD_DARK -> {
          // Emerald primary: text is deep forest dark onPrimary (high contrast, not green on green)
          assertEquals(androidx.compose.ui.graphics.Color(0xFF043818), fg)
        }
        com.example.data.preferences.AppTheme.BLUE -> {
          // Sapphire blue primary: text is pure white (not blue on blue)
          assertEquals(androidx.compose.ui.graphics.Color(0xFFFFFFFF), fg)
        }
      }
    }
  }

  @Test
  fun `verify welcome error report dialog appears on first launch and persists dismissal`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.preferences.UserPreferencesRepository(context)

    // Initially, on first launch hasSeenWelcomeErrorReportDialog must be false
    val initialPrefs = repo.userPreferencesFlow.first()
    org.junit.Assert.assertFalse(initialPrefs.hasSeenWelcomeErrorReportDialog)

    // User dismisses dialog:
    repo.setHasSeenWelcomeErrorReportDialog(true)

    // After dismissal, hasSeenWelcomeErrorReportDialog must be true
    val updatedPrefs = repo.userPreferencesFlow.first()
    org.junit.Assert.assertTrue(updatedPrefs.hasSeenWelcomeErrorReportDialog)
  }

  @Test
  fun `verify launcher icon and round icon resources exist`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val iconId = context.resources.getIdentifier("ic_launcher", "mipmap", context.packageName)
    val roundIconId = context.resources.getIdentifier("ic_launcher_round", "mipmap", context.packageName)
    org.junit.Assert.assertTrue("ic_launcher mipmap resource must exist", iconId != 0)
    org.junit.Assert.assertTrue("ic_launcher_round mipmap resource must exist", roundIconId != 0)
  }

  @Test
  fun `verify streaming translation dataset has exactly 114 surahs and 6236 ayahs`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    val surahs = repo.getSurahs()
    assertEquals(114, surahs.size)
    var totalTranslatedAyahs = 0
    for (surah in surahs) {
      val withTrans = repo.getSurahWithTranslation(surah.id)
      org.junit.Assert.assertNotNull("Surah ${surah.id} translation must not be null", withTrans)
      assertEquals(
        "Surah ${surah.id} translated ayah count must match Arabic count",
        surah.totalVerses,
        withTrans!!.ayahs.size
      )
      totalTranslatedAyahs += withTrans.ayahs.size
    }
    assertEquals("Exactly 6236 translated Ayahs must be present", 6236, totalTranslatedAyahs)
    org.junit.Assert.assertNull(repo.getSurahById(0))
    org.junit.Assert.assertNull(repo.getSurahById(115))
  }

  @Test
  fun `verify repository caches parsed surahs and translation surahs`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    val firstSurahs = repo.getSurahs()
    val secondSurahs = repo.getSurahs()
    org.junit.Assert.assertSame("Repeated getSurahs() must return cached list", firstSurahs, secondSurahs)

    val firstFatihah = repo.getSurahWithTranslation(1)
    val secondFatihah = repo.getSurahWithTranslation(1)
    org.junit.Assert.assertSame("Repeated getSurahWithTranslation() must return cached instance", firstFatihah, secondFatihah)
  }

  @Test
  fun `verify in memory search index matches numbers transliterations and Arabic names`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    // Warm cache
    repo.getSurahs()

    val all = repo.searchSurahsInMemory("")
    assertEquals(114, all?.size)

    val byNumber = repo.searchSurahsInMemory("36")
    org.junit.Assert.assertTrue(byNumber?.any { it.id == 36 } == true)

    val byStripped = repo.searchSurahsInMemory("baqarah")
    org.junit.Assert.assertTrue(byStripped?.any { it.id == 2 } == true)

    val byHyphenless = repo.searchSurahsInMemory("yasin")
    org.junit.Assert.assertTrue(byHyphenless?.any { it.id == 36 } == true)

    val byArabic = repo.searchSurahsInMemory("الفاتحة")
    org.junit.Assert.assertTrue(byArabic?.any { it.id == 1 } == true)
  }

  @Test
  fun `verify TranslationTextFormatter strips inline footnote markers cleanly`() {
    val cleaned = com.example.data.model.TranslationTextFormatter.stripInlineMarkers(
      "شروع کرتا ہوں [1] اللہ تعالیٰ کے نام سے [12] جو مہربان ہے۔"
    )
    org.junit.Assert.assertFalse(cleaned.contains("[1]"))
    org.junit.Assert.assertFalse(cleaned.contains("[12]"))
    org.junit.Assert.assertTrue(cleaned.contains("اللہ تعالیٰ"))
  }

  @Test
  fun `verify toggleBookmark prevents duplicates and toggles cleanly`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = com.example.data.local.AppDatabase.getInstance(context)
    val repo = com.example.data.local.QuranRepository(
      context = context,
      bookmarkDao = database.bookmarkDao(),
      lastReadDao = database.lastReadDao()
    )

    val added = repo.toggleBookmark(
      surahId = 1,
      surahNameEnglish = "Al-Fatihah",
      surahNameArabic = "الفاتحة",
      ayahId = 1,
      ayahText = com.example.ui.theme.QuranFontHelper.BISMILLAH_INDOPAK
    )
    org.junit.Assert.assertTrue(added)

    val countAfterAdd = repo.bookmarks.first().count { it.surahId == 1 && it.ayahId == 1 }
    assertEquals(1, countAfterAdd)

    val removed = repo.toggleBookmark(
      surahId = 1,
      surahNameEnglish = "Al-Fatihah",
      surahNameArabic = "الفاتحة",
      ayahId = 1,
      ayahText = com.example.ui.theme.QuranFontHelper.BISMILLAH_INDOPAK
    )
    org.junit.Assert.assertFalse(removed)

    val countAfterRemove = repo.bookmarks.first().count { it.surahId == 1 && it.ayahId == 1 }
    assertEquals(0, countAfterRemove)
  }
}
