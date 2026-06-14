package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.BibleDatabase
import com.example.data.BibleRepository
import androidx.compose.material.icons.filled.Search
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NavBg
import com.example.ui.theme.md_theme_light_onPrimaryContainer
import com.example.ui.theme.md_theme_light_secondaryContainer
import com.example.ui.theme.md_theme_light_onSurfaceVariant
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = BibleDatabase.getDatabase(applicationContext)
        val repository = BibleRepository(database.bibleDao())

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                    return MainViewModel(repository, applicationContext) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }

        setContent {
            MyApplicationTheme {
                val viewModel: MainViewModel = viewModel(factory = factory)
                val navController = rememberNavController()

                Scaffold(
                    bottomBar = {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route?.substringBefore("/")

                        NavigationBar(
                            containerColor = NavBg,
                        ) {
                            NavigationBarItem(
                                selected = currentRoute == "home",
                                onClick = {
                                    if (currentRoute != "home") {
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = true }
                                        }
                                    }
                                },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                label = { Text("Home") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = md_theme_light_onPrimaryContainer,
                                    selectedTextColor = md_theme_light_onPrimaryContainer,
                                    indicatorColor = md_theme_light_secondaryContainer,
                                    unselectedIconColor = md_theme_light_onSurfaceVariant,
                                    unselectedTextColor = md_theme_light_onSurfaceVariant
                                )
                            )
                            NavigationBarItem(
                                selected = currentRoute == "reader",
                                onClick = {
                                    if (currentRoute != "reader") {
                                        navController.navigate("reader/Genesis/1")
                                    }
                                },
                                icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Read") },
                                label = { Text("Read") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = md_theme_light_onPrimaryContainer,
                                    selectedTextColor = md_theme_light_onPrimaryContainer,
                                    indicatorColor = md_theme_light_secondaryContainer,
                                    unselectedIconColor = md_theme_light_onSurfaceVariant,
                                    unselectedTextColor = md_theme_light_onSurfaceVariant
                                )
                            )
                            NavigationBarItem(
                                selected = currentRoute == "chat",
                                onClick = {
                                    if (currentRoute != "chat") {
                                        navController.navigate("chat") {
                                            popUpTo("home")
                                        }
                                    }
                                },
                                icon = { Icon(Icons.Default.Chat, contentDescription = "Chat") },
                                label = { Text("Chat") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = md_theme_light_onPrimaryContainer,
                                    selectedTextColor = md_theme_light_onPrimaryContainer,
                                    indicatorColor = md_theme_light_secondaryContainer,
                                    unselectedIconColor = md_theme_light_onSurfaceVariant,
                                    unselectedTextColor = md_theme_light_onSurfaceVariant
                                )
                            )
                            NavigationBarItem(
                                selected = currentRoute == "search",
                                onClick = {
                                    if (currentRoute != "search") {
                                        navController.navigate("search") {
                                            popUpTo("home")
                                        }
                                    }
                                },
                                icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                                label = { Text("Search") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = md_theme_light_onPrimaryContainer,
                                    selectedTextColor = md_theme_light_onPrimaryContainer,
                                    indicatorColor = md_theme_light_secondaryContainer,
                                    unselectedIconColor = md_theme_light_onSurfaceVariant,
                                    unselectedTextColor = md_theme_light_onSurfaceVariant
                                )
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToReader = { book, chapter ->
                                    navController.navigate("reader/$book/$chapter")
                                }
                            )
                        }
                        composable(
                            "reader/{book}/{chapter}",
                            arguments = listOf(
                                navArgument("book") { type = NavType.StringType },
                                navArgument("chapter") { type = NavType.IntType }
                            )
                        ) { backStackEntry ->
                            val book = backStackEntry.arguments?.getString("book") ?: "Genesis"
                            val chapter = backStackEntry.arguments?.getInt("chapter") ?: 1
                            ReaderScreen(
                                book = book,
                                chapter = chapter,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("chat") {
                            ChatScreen(viewModel = viewModel)
                        }
                        composable("search") {
                            SearchScreen(
                                viewModel = viewModel,
                                onNavigateToReader = { book, chapter ->
                                    navController.navigate("reader/$book/$chapter")
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
