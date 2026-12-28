package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.example.data.preferences.ArabicFont
import com.example.data.preferences.QuranTextColor
import com.example.data.preferences.UrduFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object QuranFontHelper {
    // Exact IndoPak script text matching app/src/main/assets/quran/quran.json Surah 1, Ayah 1 and Ayah 2 codepoint-for-codepoint.
    const val BISMILLAH_INDOPAK =
        "\u0628\u0650\u0633\u06E1\u0645\u0650 \u0627\u0644\u0644\u0647\u0650 \u0627\u0644\u0631\u0651\u064E\u062D\u06E1\u0645\u0670\u0646\u0650 \u0627\u0644\u0631\u0651\u064E\u062D\u0650\u064A\u06E1\u0645\u0650"
    const val AL_FATIHAH_AYAH_2_INDOPAK =
        "\u0627\u064E\u0644\u06E1\u062D\u064E\u0645\u06E1\u062F\u064F \u0644\u0650\u0644\u0651\u0670\u0647\u0650 \u0631\u064E\u0628\u0651\u0650 \u0627\u0644\u06E1\u0639\u0670\u0644\u064E\u0645\u0650\u064A\u06E1\u0646\u064E\u06D9\u200F"

    private val arabicFontCache = ConcurrentHashMap<ArabicFont, FontFamily>()
    private val urduFontCache = ConcurrentHashMap<UrduFont, FontFamily>()

    fun getFontFamily(context: Context, font: ArabicFont = ArabicFont.PDMS_SALEEM): FontFamily {
        val mushafFont = ArabicFont.PDMS_SALEEM
        return arabicFontCache.getOrPut(mushafFont) {
            try {
                val typeface = Typeface.createFromAsset(context.applicationContext.assets, mushafFont.assetPath)
                FontFamily(typeface)
            } catch (e: Exception) {
                FontFamily.Default
            }
        }
    }

    fun getUrduFontFamily(context: Context, font: UrduFont): FontFamily {
        return urduFontCache.getOrPut(font) {
            try {
                val typeface = Typeface.createFromAsset(context.applicationContext.assets, font.assetPath)
                FontFamily(typeface)
            } catch (e: Exception) {
                FontFamily.Default
            }
        }
    }

    suspend fun preloadArabicFont(context: Context): FontFamily {
        arabicFontCache[ArabicFont.PDMS_SALEEM]?.let { return it }
        return withContext(Dispatchers.IO) {
            getFontFamily(context, ArabicFont.PDMS_SALEEM)
        }
    }

    suspend fun preloadUrduFont(context: Context, font: UrduFont): FontFamily {
        urduFontCache[font]?.let { return it }
        return withContext(Dispatchers.IO) {
            getUrduFontFamily(context, font)
        }
    }

    @Composable
    fun rememberArabicFont(): FontFamily {
        val context = LocalContext.current
        val cached = arabicFontCache[ArabicFont.PDMS_SALEEM]
        if (cached != null) return cached
        return produceState<FontFamily>(initialValue = FontFamily.Default, context) {
            value = withContext(Dispatchers.IO) {
                getFontFamily(context, ArabicFont.PDMS_SALEEM)
            }
        }.value
    }

    @Composable
    fun rememberUrduFont(font: UrduFont): FontFamily {
        val context = LocalContext.current
        val cached = urduFontCache[font]
        if (cached != null) return cached
        return produceState<FontFamily>(initialValue = FontFamily.Default, context, font) {
            value = withContext(Dispatchers.IO) {
                getUrduFontFamily(context, font)
            }
        }.value
    }

    fun getTextColor(textColor: QuranTextColor, isDark: Boolean): Color {
        return when (textColor) {
            QuranTextColor.DEFAULT -> if (isDark) QuranColorDefaultDark else QuranColorDefaultLight
            QuranTextColor.BLACK -> if (isDark) QuranColorBlackInDark else QuranColorBlack
            QuranTextColor.DARK_GREEN -> if (isDark) QuranColorDarkGreenInDark else QuranColorDarkGreen
            QuranTextColor.DARK_BROWN -> if (isDark) QuranColorDarkBrownInDark else QuranColorDarkBrown
        }
    }

    fun Int.toUrduDigits(): String {
        val urduDigits = charArrayOf(
            '\u06F0', '\u06F1', '\u06F2', '\u06F3', '\u06F4',
            '\u06F5', '\u06F6', '\u06F7', '\u06F8', '\u06F9'
        )
        return this.toString().map { char ->
            if (char in '0'..'9') urduDigits[char - '0'] else char
        }.joinToString("")
    }

    fun formatAyahMarker(ayahNumber: Int): String {
        return " ﴿${ayahNumber.toUrduDigits()}﴾ "
    }
}
