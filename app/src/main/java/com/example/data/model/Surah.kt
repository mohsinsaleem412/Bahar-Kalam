package com.example.data.model

data class Ayah(
    val id: Int,
    val text: String,
    val juz: Int = 1
)

data class Surah(
    val id: Int,
    val name: String,
    val transliteration: String,
    val type: String, // "meccan" or "medinan"
    val totalVerses: Int,
    val verses: List<Ayah> = emptyList()
) {
    val formattedType: String
        get() = if (type.equals("meccan", ignoreCase = true)) "Meccan" else "Medinan"
}
