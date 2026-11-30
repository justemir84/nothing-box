package com.cinemax.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CineMaxTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0A0A)) {
                    CineMaxApp()
                }
            }
        }
    }
}

@Composable
fun CineMaxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFFB829DD),
        secondary = Color(0xFF00D4FF),
        background = Color(0xFF0A0A0A),
        surface = Color(0xFF1A1A1A)
    ), content = content)
}

@Composable
fun CineMaxApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") { HomeScreen(navController) }
        composable("saved") { SavedScreen(navController) }
        composable("search") { SearchScreen(navController) }
        composable("detail/{mediaType}/{tmdbId}") { backStack ->
            val type = backStack.arguments?.getString("mediaType") ?: "movie"
            val id = backStack.arguments?.getString("tmdbId") ?: ""
            DetailScreen(mediaType = type, tmdbId = id, navController = navController)
        }
        composable(
            route = "player?path={path}",
            arguments = listOf(navArgument("path") { type = NavType.StringType })
        ) { backStack ->
            val path = backStack.arguments?.getString("path") ?: ""
            PlayerScreen(vidlyPath = path, navController = navController)
        }
    }
}