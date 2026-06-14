package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleDao {
    @Query("SELECT * FROM verses WHERE book = :book AND chapter = :chapter ORDER BY verseNumber ASC")
    fun getChapter(book: String, chapter: Int): Flow<List<Verse>>

    @Query("SELECT COUNT(*) FROM verses WHERE book = :book AND chapter = :chapter")
    suspend fun getChapterCount(book: String, chapter: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerses(verses: List<Verse>)

    @Query("SELECT * FROM highlights")
    fun getAllHighlights(): Flow<List<Highlight>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: Highlight)

    @Query("DELETE FROM highlights WHERE verseId = :verseId")
    suspend fun removeHighlight(verseId: String)

    @Query("SELECT * FROM reading_plans ORDER BY day ASC")
    fun getReadingPlans(): Flow<List<ReadingPlan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingPlans(plans: List<ReadingPlan>)

    @Query("UPDATE reading_plans SET isCompleted = :completed WHERE day = :day")
    suspend fun updatePlanCompletion(day: Int, completed: Boolean)

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getChatMessages(): Flow<List<ChatMessage>>

    @Insert
    suspend fun insertChatMessage(message: ChatMessage)
}
