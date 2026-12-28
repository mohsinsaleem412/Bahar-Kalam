package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object ReadingModes {
    const val READING_ARABIC = "READING_ARABIC"
    const val READING_WITH_TRANSLATION = "READING_WITH_TRANSLATION"
}

@Entity(tableName = "last_read")
data class LastReadEntity(
    @PrimaryKey
    val id: Int = 1, // 1 for READING_ARABIC, 2 for READING_WITH_TRANSLATION
    val surahId: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val ayahId: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val readingMode: String = ReadingModes.READING_ARABIC
)
