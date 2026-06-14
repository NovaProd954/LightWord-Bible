package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: MainViewModel, onNavigateToReader: (String, Int) -> Unit) {
    val plans by viewModel.plans.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scripture", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Daily Reading", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text("Continue your journey of faith today.", style = MaterialTheme.typography.bodyLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Normal, fontSize = 16.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Default), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                val votd = viewModel.verseOfTheDay.collectAsState().value
                if (votd != null) {
                    var showDevotional by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                    val context = androidx.compose.ui.platform.LocalContext.current
                    
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { showDevotional = true },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("VERSE OF THE DAY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("\"${votd.text}\"", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(8.dp))
                            Text("${votd.book} ${votd.chapter}:${votd.verseNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            
                            Spacer(Modifier.height(16.dp))
                            Row {
                                Button(onClick = { showDevotional = true }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                                    Text("Devotional")
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(onClick = {
                                    val sendIntent = android.content.Intent().apply {
                                        action = android.content.Intent.ACTION_SEND
                                        putExtra(android.content.Intent.EXTRA_TEXT, "${votd.text} - ${votd.book} ${votd.chapter}:${votd.verseNumber}")
                                        type = "text/plain"
                                    }
                                    val shareIntent = android.content.Intent.createChooser(sendIntent, null)
                                    context.startActivity(shareIntent)
                                }) {
                                    Text("Share")
                                }
                            }
                        }
                    }

                    if (showDevotional) {
                        val explanation by viewModel.aiExplanation.collectAsState()
                        val isLoading by viewModel.isExplanationLoading.collectAsState()
                        
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            viewModel.explainPassage("${votd.book} ${votd.chapter}:${votd.verseNumber} - ${votd.text}")
                        }

                        AlertDialog(
                            onDismissRequest = { showDevotional = false },
                            title = { Text("Daily Devotional") },
                            text = {
                                if (isLoading) {
                                    CircularProgressIndicator()
                                } else {
                                    Text(explanation ?: "")
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showDevotional = false }) { Text("Close") }
                            }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            items(plans) { plan ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DAY ${plan.day}", style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)))
                            Text(plan.reference, style = MaterialTheme.typography.titleLarge)
                        }
                        
                        IconButton(onClick = { viewModel.markPlanCompleted(plan.day, !plan.isCompleted) }) {
                            Icon(
                                imageVector = if (plan.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = "Toggle completion",
                                tint = if (plan.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        
                        Button(
                            onClick = { 
                                val parts = plan.reference.split(" ")
                                if (parts.size >= 2) {
                                    val book = parts[0]
                                    val chapter = parts[1].toIntOrNull() ?: 1
                                    onNavigateToReader(book, chapter)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = androidx.compose.foundation.shape.CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Read", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
            
            item {
                Text("Browse Books", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            val otBooks = listOf("Genesis", "Exodus", "Leviticus", "Numbers", "Deuteronomy", "Joshua", "Judges", "Ruth", "1 Samuel", "2 Samuel", "1 Kings", "2 Kings", "1 Chronicles", "2 Chronicles", "Ezra", "Nehemiah", "Esther", "Job", "Psalms", "Proverbs", "Ecclesiastes", "Song of Solomon", "Isaiah", "Jeremiah", "Lamentations", "Ezekiel", "Daniel", "Hosea", "Joel", "Amos", "Obadiah", "Jonah", "Micah", "Nahum", "Habakkuk", "Zephaniah", "Haggai", "Zechariah", "Malachi")
            val ntBooks = listOf("Matthew", "Mark", "Luke", "John", "Acts", "Romans", "1 Corinthians", "2 Corinthians", "Galatians", "Ephesians", "Philippians", "Colossians", "1 Thessalonians", "2 Thessalonians", "1 Timothy", "2 Timothy", "Titus", "Philemon", "Hebrews", "James", "1 Peter", "2 Peter", "1 John", "2 John", "3 John", "Jude", "Revelation")
            val allBooks = otBooks + ntBooks
            
            items(allBooks.chunked(3)) { rowBooks ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (book in rowBooks) {
                        Card(
                            modifier = Modifier.weight(1f).clickable { onNavigateToReader(book, 1) }.aspectRatio(1f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = book,
                                    modifier = Modifier.padding(8.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                    // Handle empty spaces for the last row
                    for (i in 0 until (3 - rowBooks.size)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
