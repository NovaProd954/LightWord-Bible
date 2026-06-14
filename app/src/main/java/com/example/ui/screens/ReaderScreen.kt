package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(book: String, chapter: Int, viewModel: MainViewModel, onBack: () -> Unit) {
    val verses by viewModel.verses.collectAsState()
    val highlights by viewModel.highlights.collectAsState()
    val aiExplanation by viewModel.aiExplanation.collectAsState()
    val isExplanationLoading by viewModel.isExplanationLoading.collectAsState()
    val isAudioLoading by viewModel.isAudioLoading.collectAsState()

    var selectedVerse by remember { mutableStateOf<String?>(null) }
    var showExplanationDialog by remember { mutableStateOf(false) }

    LaunchedEffect(book, chapter) {
        viewModel.loadChapter(book, chapter)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$book $chapter", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAudioLoading) {
                        CircularProgressIndicator(modifier = Modifier.padding(16.dp).size(24.dp))
                    } else {
                        IconButton(onClick = { 
                            val fullText = verses.joinToString(" ") { it.text }
                            viewModel.playAudio(fullText) 
                        }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Read Chapter Audio")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .background(
                    color = com.example.ui.theme.ReaderBg,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
                )
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(24.dp)
            ) {
                items(verses) { verse ->
                    val isHighlighted = highlights.any { it.verseId == verse.id }
                    val isSelected = selectedVerse == verse.id

                    Text(
                        text = buildAnnotatedString {
                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)) {
                                append("${verse.verseNumber} ")
                            }
                            append(verse.text)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedVerse = if (isSelected) null else verse.id }
                            .background(
                                color = if (isHighlighted) Color(0x66FFD700) else if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                            )
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                    )

                    AnimatedVisibility(visible = isSelected) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.toggleHighlight(verse.id, highlights, "#FFD700") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                            ) {
                                Text(if (isHighlighted) "Remove Note" else "Note")
                            }
                            Button(
                                onClick = { 
                                    viewModel.explainPassage("${verse.book} ${verse.chapter}:${verse.verseNumber} - ${verse.text}")
                                    showExplanationDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = com.example.ui.theme.SecondaryPill,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Explain")
                            }
                        }
                    }
                }
            }

            if (showExplanationDialog) {
                AlertDialog(
                    onDismissRequest = { showExplanationDialog = false },
                    title = { Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Explanation")
                    } },
                    text = {
                        if (isExplanationLoading) {
                            CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                        } else {
                            Text(aiExplanation ?: "Error loading.", style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showExplanationDialog = false }) { Text("Close") }
                    }
                )
            }
        }
    }
}
