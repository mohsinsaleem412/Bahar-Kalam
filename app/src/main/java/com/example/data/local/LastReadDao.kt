package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LastReadDao {
    @Query("SELECT * FROM last_read WHERE id = 1 LIMIT 1")
    fun getLastRead(): Flow<LastReadEntity?>

    @Query("SELECT * FROM last_read WHERE id = 1 LIMIT 1")
    fun getLastReadArabic(): Flow<LastReadEntity?>

    @Query("SELECT * FROM last_read WHERE id = 2 LIMIT 1")
    fun getLastReadTranslation(): Flow<LastReadEntity?>

    @Query("SELECT * FROM last_read WHERE readingMode = :mode LIMIT 1")
    fun getLastReadByMode(mode: String): Flow<LastReadEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLastRead(lastRead: LastReadEntity)

    @Query("DELETE FROM last_read WHERE id = :id")
    suspend fun clearLastReadById(id: Int)

    @Query("DELETE FROM last_read")
    suspend fun clearLastRead()
}
