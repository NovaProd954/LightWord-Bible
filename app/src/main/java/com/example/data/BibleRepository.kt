package com.example.data

import kotlinx.coroutines.flow.Flow

class BibleRepository(private val bibleDao: BibleDao) {

    fun getChapter(book: String, chapter: Int): Flow<List<Verse>> = bibleDao.getChapter(book, chapter)
    suspend fun getChapterCount(book: String, chapter: Int): Int = bibleDao.getChapterCount(book, chapter)
    suspend fun insertVerses(verses: List<Verse>) = bibleDao.insertVerses(verses)

    val allHighlights: Flow<List<Highlight>> = bibleDao.getAllHighlights()
    suspend fun toggleHighlight(verseId: String, isHighlighted: Boolean, colorHex: String) {
        if (isHighlighted) {
            bibleDao.removeHighlight(verseId)
        } else {
            bibleDao.insertHighlight(Highlight(verseId, colorHex))
        }
    }

    val readingPlans: Flow<List<ReadingPlan>> = bibleDao.getReadingPlans()
    suspend fun insertReadingPlans(plans: List<ReadingPlan>) = bibleDao.insertReadingPlans(plans)
    suspend fun markPlanCompleted(day: Int, isCompleted: Boolean) = bibleDao.updatePlanCompletion(day, isCompleted)

    val chatMessages: Flow<List<ChatMessage>> = bibleDao.getChatMessages()
    suspend fun insertChatMessage(message: ChatMessage) = bibleDao.insertChatMessage(message)
}
