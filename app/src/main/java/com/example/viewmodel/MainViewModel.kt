package com.example.viewmodel

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.net.URLEncoder
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.*
import com.example.data.BibleRepository
import com.example.data.ChatMessage
import com.example.data.Highlight
import com.example.data.ReadingPlan
import com.example.data.Verse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainViewModel(private val repository: BibleRepository, private val appContext: Context) : ViewModel() {

    private val _currentBook = MutableStateFlow("Genesis")
    private val _currentChapter = MutableStateFlow(1)
    
    val verses: StateFlow<List<Verse>> = combine(_currentBook, _currentChapter) { book, chapter ->
        repository.getChapter(book, chapter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), kotlinx.coroutines.flow.emptyFlow())
     .let { nestedFlow ->
         val result = MutableStateFlow<List<Verse>>(emptyList())
         viewModelScope.launch {
             nestedFlow.collect { innerFlow -> innerFlow.collect { result.value = it } }
         }
         result
    }

    val highlights = repository.allHighlights.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val plans = repository.readingPlans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val chatMessages = repository.chatMessages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiExplanation = MutableStateFlow<String?>(null)
    val isExplanationLoading = MutableStateFlow(false)
    val isChatLoading = MutableStateFlow(false)
    val isAudioLoading = MutableStateFlow(false)
    
    val searchResults = MutableStateFlow<List<Verse>>(emptyList())
    val isSearching = MutableStateFlow(false)
    val verseOfTheDay = MutableStateFlow<Verse?>(null)

    private var mediaPlayer: MediaPlayer? = null

    init {
        prepopulateData()
    }

    private fun prepopulateData() {
        viewModelScope.launch {
            val planList = listOf(
                ReadingPlan(1, "Genesis 1"),
                ReadingPlan(2, "Genesis 2"),
                ReadingPlan(3, "John 1")
            )
            repository.insertReadingPlans(planList)
            
            // Hardcoded fallback verses removed so we use live data where possible.
            // But we can add a Verse of the Day here
            verseOfTheDay.value = Verse(
                "heb_4_12", "Hebrews", 4, 12, 
                "For the word of God is alive and active. Sharper than any double-edged sword, it penetrates even to dividing soul and spirit, joints and marrow; it judges the thoughts and attitudes of the heart."
            )
        }
    }

    fun loadChapter(book: String, chapter: Int) {
        _currentBook.value = book
        _currentChapter.value = chapter
        
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.getChapterCount(book, chapter)
            if (count == 0) {
                try {
                    val response = BibleApiRetrofitClient.service.getPassage("$book $chapter")
                    val newVerses = response.verses.map {
                        Verse(
                            id = "${it.book_id}_${it.chapter}_${it.verse}",
                            book = it.book_name,
                            chapter = it.chapter,
                            verseNumber = it.verse,
                            text = it.text.trim()
                        )
                    }
                    repository.insertVerses(newVerses)
                } catch(e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun toggleHighlight(verseId: String, currentHighlights: List<Highlight>, colorHex: String) {
        viewModelScope.launch {
            val isHighlighted = currentHighlights.any { it.verseId == verseId }
            repository.toggleHighlight(verseId, isHighlighted, colorHex)
        }
    }

    fun markPlanCompleted(day: Int, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.markPlanCompleted(day, isCompleted)
        }
    }

    // Audio TTS -> Read Passage
    fun playAudio(text: String) {
        val MAX_LENGTH = 200
        val safeText = if (text.length > MAX_LENGTH) text.substring(0, MAX_LENGTH) + "..." else text
        isAudioLoading.value = true
        try {
            val encodedText = URLEncoder.encode(safeText, "UTF-8")
            val url = "https://translate.googleapis.com/translate_tts?ie=UTF-8&q=$encodedText&tl=en&client=tw-ob"

            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                prepareAsync()
                setOnPreparedListener {
                    it.start()
                    isAudioLoading.value = false
                }
                setOnErrorListener { _, _, _ ->
                    isAudioLoading.value = false
                    true
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            isAudioLoading.value = false
        }
    }

    private suspend fun callOpenRouterApi(prompt: String, system: String? = null): String = withContext(Dispatchers.IO) {
        val token = BuildConfig.OPENROUTER_API_KEY
        if (token.isEmpty() || token == "MY_OPENROUTER_API_KEY") return@withContext "API Token missing."

        try {
            val messages = mutableListOf<com.example.api.OpenRouterMessage>()
            if (system != null) {
                messages.add(com.example.api.OpenRouterMessage("system", system))
            }
            messages.add(com.example.api.OpenRouterMessage("user", prompt))
            
            val request = com.example.api.OpenRouterRequest(
                model = "openai/gpt-oss-120b:free",
                messages = messages
            )
            val response = com.example.api.OpenRouterRetrofitClient.service.generateContent(request)
            response.choices.firstOrNull()?.message?.content ?: "No response from AI."
        } catch (e: Exception) {
            "Network error: ${e.message}"
        }
    }

    // Replace callGeminiApi with callHfApi in explainPassage
    fun explainPassage(passage: String) {
        isExplanationLoading.value = true
        aiExplanation.value = null
        viewModelScope.launch {
            val prompt = "Provide a deep theological explanation for this Bible passage:\n$passage\nExplanation:"
            val responseText = callOpenRouterApi(prompt)
            aiExplanation.value = responseText
            isExplanationLoading.value = false
        }
    }

    // Replace callGeminiApiChat in sendChatMessage
    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.insertChatMessage(ChatMessage(role = "user", text = text))
            isChatLoading.value = true

            // Generate a prompt from history
            val history = chatMessages.value.takeLast(5).joinToString("\n") { "${if (it.role == "user") "User:" else "Pastor:"} ${it.text}" }
            val aiResponse = callOpenRouterApi(text, "You are a knowledgeable pastor. Here is recent chat:\n$history")
            
            repository.insertChatMessage(ChatMessage(role = "model", text = aiResponse.trim()))
            isChatLoading.value = false
        }
    }

    // Update searchBible to use callHfApi
    fun searchBible(query: String) {
        if (query.isBlank()) return
        isSearching.value = true
        searchResults.value = emptyList()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = BibleApiRetrofitClient.service.getPassage(query)
                if (response.verses.isNotEmpty()) {
                    val resultVerses = response.verses.map {
                        Verse(id = "${it.book_id}_${it.chapter}_${it.verse}", book = it.book_name, chapter = it.chapter, verseNumber = it.verse, text = it.text.trim())
                    }
                    withContext(Dispatchers.Main) {
                        searchResults.value = resultVerses
                        isSearching.value = false
                    }
                    return@launch
                }
            } catch (e: Exception) {}

            try {
                val prompt = "Find 5 Bible verses about '${query}'. Return ONLY a comma-separated list of references (e.g. John 3:16, Romans 8:28):\nReferences:"
                val aiResponse = callOpenRouterApi(prompt)
                
                val references = aiResponse.split(",").map{it.trim()}.filter{it.isNotEmpty()}
                val fetchedVerses = mutableListOf<Verse>()
                
                for (ref in references.take(5)) {
                    try {
                        val response = BibleApiRetrofitClient.service.getPassage(ref)
                        fetchedVerses.addAll(response.verses.map {
                            Verse(id = "${it.book_id}_${it.chapter}_${it.verse}", book = it.book_name, chapter = it.chapter, verseNumber = it.verse, text = it.text.trim())
                        })
                    } catch(e: Exception) {}
                }
                
                withContext(Dispatchers.Main) { searchResults.value = fetchedVerses }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                withContext(Dispatchers.Main) { isSearching.value = false }
            }
        }
    }


    override fun onCleared() {
        super.onCleared()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
