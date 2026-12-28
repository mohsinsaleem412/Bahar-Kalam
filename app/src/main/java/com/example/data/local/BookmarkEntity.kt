package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val surahId: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val ayahId: Int,
    val ayahText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val readingMode: String = ReadingModes.READING_ARABIC,
    val translationText: String? = null
)
