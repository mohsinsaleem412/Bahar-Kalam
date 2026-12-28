package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

enum class AppTheme(val displayName: String) {
    DEFAULT("Default (Red)"),
    DARK_BLUE("Dark Blue"),
    EMERALD_DARK("Emerald Dark"),
    BLUE("Blue")
}

enum class ArabicFont(val displayName: String, val assetPath: String) {
    PDMS_SALEEM("PDMS Saleem", "fonts/pdms_saleem.ttf")
}

enum class QuranTextColor(val displayName: String) {
    DEFAULT("Default"),
    BLACK("Black"),
    DARK_GREEN("Dark Green"),
    DARK_BROWN("Dark Brown")
}

enum class UrduFont(val displayName: String, val assetPath: String) {
    NOORI_NASTALEEQ("Noori Nastaliq", "fonts/noori_nastaleeq.ttf"),
    LATEEF("Lateef", "fonts/lateef.ttf"),
    HARMATTAN("Harmattan", "fonts/harmattan.ttf")
}

data class UserPreferences(
    val theme: AppTheme = AppTheme.DEFAULT,
    val font: ArabicFont = ArabicFont.PDMS_SALEEM,
    val fontSizeSp: Int = 28,
    val textColor: QuranTextColor = QuranTextColor.DEFAULT,
    val keepScreenOn: Boolean = true,
    val urduTranslationFontSizeSp: Int = 18,
    val urduTranslationFont: UrduFont = UrduFont.NOORI_NASTALEEQ,
    val hasSeenWelcomeErrorReportDialog: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val THEME = stringPreferencesKey("app_theme")
        val FONT = stringPreferencesKey("arabic_font")
        val FONT_SIZE = intPreferencesKey("font_size_sp")
        val TEXT_COLOR = stringPreferencesKey("text_color")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val URDU_TRANSLATION_FONT_SIZE = intPreferencesKey("urdu_translation_font_size_sp")
        val URDU_TRANSLATION_FONT = stringPreferencesKey("urdu_translation_font")
        val HAS_SEEN_WELCOME_ERROR_REPORT_DIALOG = booleanPreferencesKey("has_seen_welcome_error_report_dialog")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { preferences ->
        val themeName = preferences[PreferencesKeys.THEME] ?: AppTheme.DEFAULT.name
        val fontSize = preferences[PreferencesKeys.FONT_SIZE] ?: 28
        val textColorName = preferences[PreferencesKeys.TEXT_COLOR] ?: QuranTextColor.DEFAULT.name
        val keepScreenOn = preferences[PreferencesKeys.KEEP_SCREEN_ON] ?: true
        val urduFontSize = preferences[PreferencesKeys.URDU_TRANSLATION_FONT_SIZE] ?: 18
        val urduFontName = preferences[PreferencesKeys.URDU_TRANSLATION_FONT] ?: UrduFont.NOORI_NASTALEEQ.name

        val theme = when (themeName) {
            "DEFAULT", "MAROON" -> AppTheme.DEFAULT
            "DARK_BLUE" -> AppTheme.DARK_BLUE
            "EMERALD_DARK", "GREEN", "DARK", "AMOLED_DARK" -> AppTheme.EMERALD_DARK
            "BLUE" -> AppTheme.BLUE
            else -> runCatching { AppTheme.valueOf(themeName) }.getOrDefault(AppTheme.DEFAULT)
        }
        // Always enforce PDMS Saleem for IndoPak mushaf Arabic text rendering, overriding any legacy font value.
        val font = ArabicFont.PDMS_SALEEM
        val textColor = runCatching { QuranTextColor.valueOf(textColorName) }.getOrDefault(QuranTextColor.DEFAULT)
        val urduFont = when (urduFontName) {
            "NOORI_NASTALEEQ" -> UrduFont.NOORI_NASTALEEQ
            "LATEEF" -> UrduFont.LATEEF
            "HARMATTAN" -> UrduFont.HARMATTAN
            else -> runCatching { UrduFont.valueOf(urduFontName) }.getOrDefault(UrduFont.NOORI_NASTALEEQ)
        }

        val hasSeenWelcomeDialog = preferences[PreferencesKeys.HAS_SEEN_WELCOME_ERROR_REPORT_DIALOG] ?: false

        UserPreferences(
            theme = theme,
            font = font,
            fontSizeSp = fontSize,
            textColor = textColor,
            keepScreenOn = keepScreenOn,
            urduTranslationFontSizeSp = urduFontSize,
            urduTranslationFont = urduFont,
            hasSeenWelcomeErrorReportDialog = hasSeenWelcomeDialog
        )
    }

    suspend fun setHasSeenWelcomeErrorReportDialog(hasSeen: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAS_SEEN_WELCOME_ERROR_REPORT_DIALOG] = hasSeen
        }
    }

    suspend fun setTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME] = theme.name
        }
    }

    suspend fun setFont(font: ArabicFont) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FONT] = ArabicFont.PDMS_SALEEM.name
        }
    }

    suspend fun setFontSize(fontSizeSp: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FONT_SIZE] = fontSizeSp
        }
    }

    suspend fun setUrduTranslationFontSize(fontSizeSp: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.URDU_TRANSLATION_FONT_SIZE] = fontSizeSp
        }
    }

    suspend fun setUrduTranslationFont(font: UrduFont) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.URDU_TRANSLATION_FONT] = font.name
        }
    }

    suspend fun setTextColor(textColor: QuranTextColor) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.TEXT_COLOR] = textColor.name
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.KEEP_SCREEN_ON] = enabled
        }
    }
}
