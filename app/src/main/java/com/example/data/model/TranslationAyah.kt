package com.example.data.model

object TranslationTextFormatter {
    private val FOOTNOTE_MARKER_REGEX = Regex("""\[(\d+)\]""")

    /**
     * Exact Maulana Muhammad Junagarhi Urdu translation for UI display.
     * Only hides footnote reference markers that are explicitly identified
     * by the source dataset in the separate [footnotes] field.
     * Preserves all authentic translation text, phrasing, and punctuation.
     */
    fun formatDisplayTranslation(translationText: String, footnotes: String?): String {
        if (footnotes.isNullOrBlank()) return translationText
        val markerNumbers = FOOTNOTE_MARKER_REGEX.findAll(footnotes)
            .mapTo(HashSet()) { it.groupValues[1] }
        if (markerNumbers.isEmpty()) return translationText
        var result = translationText
        for (num in markerNumbers) {
            result = result.replace("[$num]", "")
        }
        return result.trim()
    }

    /**
     * Strips any legacy inline footnote markers from stored bookmark preview text
     * using the shared precompiled regex.
     */
    fun stripInlineMarkers(text: String): String {
        if (!text.contains('[')) return text
        return FOOTNOTE_MARKER_REGEX.replace(text, "").trim()
    }
}

data class TranslationAyah(
    val surahId: Int,
    val ayahId: Int,
    val translationText: String,
    val footnotes: String? = null,
    val displayTranslation: String = TranslationTextFormatter.formatDisplayTranslation(translationText, footnotes)
)

data class AyahWithTranslation(
    val surahId: Int,
    val ayahId: Int,
    val arabicText: String,
    val translationText: String,
    val footnotes: String? = null,
    val juz: Int,
    val displayTranslation: String = TranslationTextFormatter.formatDisplayTranslation(translationText, footnotes)
)

data class SurahWithTranslation(
    val id: Int,
    val name: String,
    val transliteration: String,
    val type: String,
    val totalVerses: Int,
    val ayahs: List<AyahWithTranslation>
)
