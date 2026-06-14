package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "verses")
data class Verse(
    @PrimaryKey
    val id: String, // e.g. "gen_1_1"
    val book: String,
    val chapter: Int,
    val verseNumber: Int,
    val text: String
)

@Entity(tableName = "highlights")
data class Highlight(
    @PrimaryKey val verseId: String,
    val colorHex: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_plans")
data class ReadingPlan(
    @PrimaryKey val day: Int,
    val reference: String,
    val isCompleted: Boolean = false
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val role: String, // "user" or "model" or "system"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)
